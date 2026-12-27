package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferences
import com.example.data.network.DownloadEngine
import com.example.data.network.VideoExtractor
import com.example.data.repository.MediaRepository

class AppContainer(application: Application) {
    private val database = AppDatabase.getInstance(application)
    private val userPreferences = UserPreferences(application)
    private val videoExtractor = VideoExtractor()
    private val downloadEngine = DownloadEngine(application, videoExtractor.httpClient)

    val mediaRepository = MediaRepository(
        extractor = videoExtractor,
        downloadEngine = downloadEngine,
        downloadDao = database.downloadDao(),
        userPreferences = userPreferences
    )
}

class ClipPulseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
