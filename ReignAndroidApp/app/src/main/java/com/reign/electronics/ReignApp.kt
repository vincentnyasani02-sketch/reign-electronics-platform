package com.reign.electronics

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ReignApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
