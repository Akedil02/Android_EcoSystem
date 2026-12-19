package com.example.ecosystem.presentation.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

fun FirebaseAnalytics.logScreenView(screenName: String) {
    logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
        putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
    })
}

fun FirebaseAnalytics.logTripCreated(routeLength: Int) {
    logEvent("trip_created", Bundle().apply {
        putString("length", if (routeLength > 40) "long" else "short")
    })
}

fun FirebaseAnalytics.logTripCompletion(isDone: Boolean) {
    logEvent("trip_completion_changed", Bundle().apply {
        putLong("done", if (isDone) 1 else 0)
    })
}
