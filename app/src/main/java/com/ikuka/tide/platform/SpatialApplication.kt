package com.ikuka.tide.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.ikuka.tide.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
