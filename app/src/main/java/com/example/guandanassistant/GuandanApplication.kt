package com.example.guandanassistant

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.guandanassistant.database.AppDatabase
import com.example.guandanassistant.repository.CardRepository

class GuandanApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

    val cardRepository: CardRepository by lazy {
        CardRepository(database.cardDao())
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "掼蛋助手服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于后台摄像头采集和牌面识别"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "guandan_assistant_channel"
        lateinit var instance: GuandanApplication private set
    }
}