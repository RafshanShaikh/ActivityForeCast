package com.example.activityforecast

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

// Application entry point that initializes the Hilt dependency injection graph.
// Registered in AndroidManifest.xml so all activities and ViewModels can inject dependencies.
@HiltAndroidApp
class ActivityForecastApp : Application()
