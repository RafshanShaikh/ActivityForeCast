package com.example.activityforecast.presentation.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.ActivityRecommendation
import com.example.activityforecast.ui.theme.LocalExtendedColors

// Displays a ranked activity recommendation card with rank badge, semantic icon, animated score bar, and weather rationale.
@Composable
fun ActivityRankingCard(
    recommendation: ActivityRecommendation,
    showBestDayChip: Boolean,
    modifier: Modifier = Modifier
) {
    val activityColor = WeatherVisuals.accentColorFor(recommendation.activityType)
    val activityLabel = stringResource(WeatherVisuals.labelResFor(recommendation.activityType))
    val tierColor = WeatherVisuals.tierColorFor(recommendation.suitability)
    val suitabilityLabel = stringResource(WeatherVisuals.labelResFor(recommendation.suitability))
    val extendedColors = LocalExtendedColors.current
    val isTopPick = recommendation.rank == 1

    // Animated score progress value transitioning smoothly from 0 to target score fraction
    val animatedProgress by animateFloatAsState(
        targetValue = (recommendation.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "activityScoreProgress"
    )

    // Activity recommendation card surface container
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isTopPick) 1.5.dp else 1.dp,
            color = if (isTopPick) {
                activityColor.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        tonalElevation = if (isTopPick) 3.dp else 1.dp
    ) {
        // Main content column container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row layout container
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Activity circular icon badge container
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(activityColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Activity type vector icon
                    Icon(
                        imageVector = WeatherVisuals.iconFor(recommendation.activityType),
                        contentDescription = activityLabel,
                        tint = activityColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Activity title and rank details column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Rank badge and activity title row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Numeric rank badge chip
                        RankBadge(
                            rank = recommendation.rank,
                            highlightColor = if (isTopPick) {
                                extendedColors.rankGold
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        // Activity name title text
                        Text(
                            text = activityLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Suitability tier chip
                    SuitabilityChip(
                        label = suitabilityLabel,
                        color = tierColor
                    )
                }

                // Score value display column
                Column(horizontalAlignment = Alignment.End) {
                    // Numerical activity score text out of 100
                    Text(
                        text = "${recommendation.score}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = tierColor
                    )
                    // Score scale text label
                    Text(
                        text = stringResource(R.string.activity_score_out_of),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Animated progress bar illustrating score strength
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = tierColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // Weather suitability rationale description text
            Text(
                text = recommendation.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showBestDayChip && !recommendation.bestDayDate.isNullOrBlank()) {
                // Best matching day chip surface
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ) {
                    // Best day info row container
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Calendar event available icon
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = stringResource(R.string.activity_best_day_content_description),
                            tint = activityColor,
                            modifier = Modifier.size(15.dp)
                        )
                        // Best day date text label
                        Text(
                            text = stringResource(
                                R.string.activity_best_day_label,
                                DateFormatter.formatFullDay(recommendation.bestDayDate)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

// Numerical rank badge chip displaying position rank (#1, #2, #3, #4).
@Composable
private fun RankBadge(rank: Int, highlightColor: androidx.compose.ui.graphics.Color) {
    // Rank badge background surface
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = highlightColor.copy(alpha = 0.16f)
    ) {
        // Rank position text label
        Text(
            text = stringResource(R.string.activity_rank_badge, rank),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = highlightColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

// Suitability tier chip displaying IDEAL, GOOD, FAIR, or POOR tiers.
@Composable
private fun SuitabilityChip(label: String, color: androidx.compose.ui.graphics.Color) {
    // Suitability chip background surface
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        // Suitability tier label text
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
