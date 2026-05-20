package com.networkanalyzer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.sentry.Sentry

@HiltAndroidApp
class NetworkAnalyzerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Sentry.configureScope { scope ->
            scope.setTag("build.type", if (BuildConfig.DEBUG) "debug" else "release")
            scope.setTag("app.version", BuildConfig.VERSION_NAME)
        }
    }
}
