package com.scalarun.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import java.io.File
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.yandex.mapkit.MapKitFactory
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ScalaRunApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        
        // Initialize MapKit
        MapKitFactory.setApiKey(BuildConfig.MAPKIT_API_KEY)
        MapKitFactory.initialize(this)

        ensureNoMediaInAppExternalDirs()
        
        // Create notification channels
        createNotificationChannels()
    }

    private fun ensureNoMediaInAppExternalDirs() {
        val dirs = listOfNotNull(
            externalCacheDir,
            getExternalFilesDir(null),
            getExternalFilesDir("images"),
            getExternalFilesDir("pictures"),
            getExternalFilesDir("avatars")
        )

        dirs.forEach { dir ->
            val noMediaFile = File(dir, ".nomedia")
            if (!noMediaFile.exists()) {
                runCatching { noMediaFile.createNewFile() }
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)
            
            // Tracking channel
            val trackingChannel = NotificationChannel(
                TRACKING_CHANNEL_ID,
                getString(R.string.notification_channel_tracking),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Уведомления о текущей пробежке"
                setShowBadge(false)
            }
            
            // Sync channel
            val syncChannel = NotificationChannel(
                SYNC_CHANNEL_ID,
                getString(R.string.notification_channel_sync),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о синхронизации данных"
            }
            
            notificationManager.createNotificationChannels(
                listOf(trackingChannel, syncChannel)
            )
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    companion object {
        const val TRACKING_CHANNEL_ID = "tracking_channel"
        const val SYNC_CHANNEL_ID = "sync_channel"
    }
}
