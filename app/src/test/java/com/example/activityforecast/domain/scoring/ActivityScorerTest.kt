package com.example.activityforecast.domain.scoring

import com.example.activityforecast.domain.model.ActivityType
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.SuitabilityTier
import com.example.activityforecast.domain.model.WeatherForecast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Unit tests for ActivityScorer verifying deterministic weather-to-activity scoring algorithms and ranking formulas.
class ActivityScorerTest {

    private val scorer = ActivityScorer()

    @Test
    fun `snowy freezing alpine conditions rank skiing first`() {
        // Arrange: Mountainous alpine city (Zermatt, 1608m) with freezing sub-zero weather and 14cm snowfall
        val alpineCity = City(
            id = 1L,
            name = "Zermatt",
            country = "Switzerland",
            latitude = 46.02,
            longitude = 7.74,
            elevation = 1608.0
        )
        val snowyDay = DailyWeather(
            date = "2026-12-08",
            weatherCode = 75,
            tempMaxC = -2.0,
            tempMinC = -9.0,
            precipitationSumMm = 12.0,
            precipitationProbabilityMax = 90,
            snowfallSumCm = 14.0,
            windSpeedMaxKmh = 15.0,
            windGustsMaxKmh = 25.0,
            sunshineDurationSeconds = 10_800.0,
            uvIndexMax = 2.0
        )

        // Act: ActivityScorer evaluates weather for alpine city
        val rankings = scorer.rankDay(alpineCity, snowyDay)

        // Assert: Skiing is ranked #1 with IDEAL suitability, while Surfing is ranked POOR
        assertEquals(ActivityType.SKIING, rankings.first().activityType)
        assertEquals(1, rankings.first().rank)
        assertEquals(SuitabilityTier.IDEAL, rankings.first().suitability)

        val surfing = rankings.first { it.activityType == ActivityType.SURFING }
        assertEquals(SuitabilityTier.POOR, surfing.suitability)
    }

    @Test
    fun `warm breezy coastal day scores surfing and outdoor sightseeing highly`() {
        // Arrange: Coastal ocean city (Honolulu, 8m elevation) with warm 26°C weather, steady 22km/h breezes, and sunshine
        val coastalCity = City(
            id = 2L,
            name = "Honolulu",
            country = "United States",
            latitude = 21.30,
            longitude = -157.85,
            elevation = 8.0
        )
        val warmBreezyDay = DailyWeather(
            date = "2026-12-08",
            weatherCode = 1,
            tempMaxC = 26.0,
            tempMinC = 20.0,
            precipitationSumMm = 0.0,
            precipitationProbabilityMax = 10,
            snowfallSumCm = 0.0,
            windSpeedMaxKmh = 22.0,
            windGustsMaxKmh = 30.0,
            sunshineDurationSeconds = 32_400.0,
            uvIndexMax = 8.0
        )

        // Act: ActivityScorer evaluates warm coastal day
        val rankings = scorer.rankDay(coastalCity, warmBreezyDay)
        val surfing = rankings.first { it.activityType == ActivityType.SURFING }
        val outdoor = rankings.first { it.activityType == ActivityType.OUTDOOR_SIGHTSEEING }
        val skiing = rankings.first { it.activityType == ActivityType.SKIING }

        // Assert: Surfing and Outdoor Sightseeing score >= 85 while Skiing scores <= 10
        assertTrue(surfing.score >= 85)
        assertTrue(outdoor.score >= 85)
        assertTrue(skiing.score <= 10)
    }

    @Test
    fun `mild sunny inland city ranks outdoor sightseeing first`() {
        // Arrange: Inland city (Madrid) with mild 21°C weather, dry skies, and sunshine
        val inlandCity = City(
            id = 3L,
            name = "Madrid",
            country = "Spain",
            latitude = 40.41,
            longitude = -3.70,
            elevation = 667.0
        )
        val sunnyMildDay = DailyWeather(
            date = "2026-12-08",
            weatherCode = 0,
            tempMaxC = 21.0,
            tempMinC = 11.0,
            precipitationSumMm = 0.0,
            precipitationProbabilityMax = 5,
            snowfallSumCm = 0.0,
            windSpeedMaxKmh = 10.0,
            windGustsMaxKmh = 16.0,
            sunshineDurationSeconds = 30_600.0,
            uvIndexMax = 6.0
        )

        // Act: ActivityScorer evaluates mild sunny inland weather
        val rankings = scorer.rankDay(inlandCity, sunnyMildDay)

        // Assert: Outdoor Sightseeing ranks #1 with IDEAL suitability, outscoring Indoor Sightseeing
        assertEquals(ActivityType.OUTDOOR_SIGHTSEEING, rankings.first().activityType)
        assertEquals(SuitabilityTier.IDEAL, rankings.first().suitability)
        assertTrue(rankings.first().score > rankings.first { it.activityType == ActivityType.INDOOR_SIGHTSEEING }.score)
    }

    @Test
    fun `heavy thunderstorm ranks indoor sightseeing first and penalizes surfing`() {
        // Arrange: Coastal city (Miami) experiencing severe thunderstorm, heavy rain, and gales
        val coastalCity = City(
            id = 4L,
            name = "Miami",
            country = "United States",
            latitude = 25.76,
            longitude = -80.19,
            elevation = 2.0
        )
        val stormyDay = DailyWeather(
            date = "2026-12-08",
            weatherCode = 95,
            tempMaxC = 24.0,
            tempMinC = 19.0,
            precipitationSumMm = 28.0,
            precipitationProbabilityMax = 95,
            snowfallSumCm = 0.0,
            windSpeedMaxKmh = 52.0,
            windGustsMaxKmh = 72.0,
            sunshineDurationSeconds = 1_800.0,
            uvIndexMax = 2.0
        )

        // Act: ActivityScorer evaluates stormy weather
        val rankings = scorer.rankDay(coastalCity, stormyDay)

        // Assert: Indoor Sightseeing ranks #1 with IDEAL suitability, while Surfing and Outdoor Sightseeing are heavily penalized
        assertEquals(ActivityType.INDOOR_SIGHTSEEING, rankings.first().activityType)
        assertEquals(SuitabilityTier.IDEAL, rankings.first().suitability)

        val surfing = rankings.first { it.activityType == ActivityType.SURFING }
        val outdoor = rankings.first { it.activityType == ActivityType.OUTDOOR_SIGHTSEEING }
        assertTrue(surfing.score < 35)
        assertTrue(outdoor.score < 35)
    }

    @Test
    fun `weekly recommendation selects best day and assigns valid ranks and bounds`() {
        // Arrange: 2-day forecast for Lisbon with one rainy day and one perfect sunny day
        val city = City(
            id = 5L,
            name = "Lisbon",
            country = "Portugal",
            latitude = 38.71,
            longitude = -9.13,
            elevation = 34.0
        )
        val rainyDay = DailyWeather(
            date = "2026-12-08",
            weatherCode = 65,
            tempMaxC = 14.0,
            tempMinC = 9.0,
            precipitationSumMm = 18.0,
            precipitationProbabilityMax = 90,
            snowfallSumCm = 0.0,
            windSpeedMaxKmh = 25.0,
            windGustsMaxKmh = 38.0,
            sunshineDurationSeconds = 3_600.0,
            uvIndexMax = 2.0
        )
        val perfectDay = DailyWeather(
            date = "2026-12-09",
            weatherCode = 0,
            tempMaxC = 22.0,
            tempMinC = 14.0,
            precipitationSumMm = 0.0,
            precipitationProbabilityMax = 0,
            snowfallSumCm = 0.0,
            windSpeedMaxKmh = 10.0,
            windGustsMaxKmh = 15.0,
            sunshineDurationSeconds = 32_400.0,
            uvIndexMax = 6.0
        )

        val forecast = WeatherForecast(
            city = city,
            days = listOf(rainyDay, perfectDay),
            fetchedAtEpochMillis = 1_000L,
            dataSource = DataSource.NETWORK
        )

        // Act: ActivityScorer builds 7-day overall recommendation
        val result = scorer.buildRecommendation(forecast)

        // Assert: 4 activities are ranked from 1 to 4 with scores bounded between 0 and 100
        assertEquals(4, result.overallRankings.size)
        assertEquals(listOf(1, 2, 3, 4), result.overallRankings.map { it.rank })
        assertTrue(result.overallRankings.all { it.score in 0..100 })

        // Assert: Best day dates are correctly identified for Outdoor (sunny day) and Indoor (rainy day)
        val outdoorOverall = result.overallRankings.first { it.activityType == ActivityType.OUTDOOR_SIGHTSEEING }
        val indoorOverall = result.overallRankings.first { it.activityType == ActivityType.INDOOR_SIGHTSEEING }
        assertEquals("2026-12-09", outdoorOverall.bestDayDate)
        assertEquals("2026-12-08", indoorOverall.bestDayDate)
    }
}
