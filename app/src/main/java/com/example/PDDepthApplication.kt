package com.example

import android.app.Application
import com.example.data.depth.DepthSegmentationEngine
import com.example.data.preferences.DepthPreferencesRepository
import com.example.data.wallpaper.WallpaperRepository
import com.example.data.weather.WeatherRepository

class AppContainer(application: Application) {
    val preferencesRepository = DepthPreferencesRepository(application)
    val wallpaperRepository = WallpaperRepository(application, preferencesRepository)
    val onlineWallpaperRepository = com.example.data.wallpaper.OnlineWallpaperRepository(application)
    val depthSegmentationEngine = DepthSegmentationEngine(application, wallpaperRepository)
    val weatherRepository = WeatherRepository(application)
    val lockScreenCache = com.example.lockscreen.LockScreenSessionCache()
}

class PDDepthApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
