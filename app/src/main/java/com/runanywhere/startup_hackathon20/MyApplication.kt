package com.runanywhere.startup_hackathon20

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.data.models.SDKEnvironment
import com.runanywhere.sdk.public.extensions.addModelFromURL
import com.runanywhere.sdk.llm.llamacpp.LlamaCppServiceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1) Notification channel for daily reminders
        createNotificationChannel()

        // 2) Initialize RunAnywhere SDK asynchronously
        GlobalScope.launch(Dispatchers.IO) {
            initializeSDK()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "daily_tasks_channel",              // channel id
                "Daily Task Reminders",             // channel name
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders about your tasks"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private suspend fun initializeSDK() {
        try {
            RunAnywhere.initialize(
                context = this@MyApplication,
                apiKey = "dev",
                environment = SDKEnvironment.DEVELOPMENT
            )

            LlamaCppServiceProvider.register()
            registerModels()
            RunAnywhere.scanForDownloadedModels()

            Log.i("MyApp", "SDK initialized successfully")
        } catch (e: Exception) {
            Log.e("MyApp", "SDK initialization failed: ${e.message}")
        }
    }

    private suspend fun registerModels() {
        addModelFromURL(
            url = "https://huggingface.co/Triangle104/Qwen2.5-0.5B-Instruct-Q6_K-GGUF/resolve/main/qwen2.5-0.5b-instruct-q6_k.gguf",
            name = "Qwen 2.5 0.5B Instruct Q6_K",
            type = "LLM"
        )
    }
}
