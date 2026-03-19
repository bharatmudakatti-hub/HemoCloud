package com.hemocloud.app

import android.app.Application
import org.maplibre.android.MapLibre

class HemoCloudApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}
