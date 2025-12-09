package com.runanywhere.startup_hackathon20

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalDate

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        return try {
            val db = TaskDatabase.getInstance(applicationContext)
            val dao = db.taskDao()

            val today = LocalDate.now()

            // Count REAL tasks, not just dates
            val allTasks = dao.getAllTasksSync()   // make sure this DAO method exists

            var todayCount = 0
            var overdueCount = 0

            allTasks.forEach { entity ->
                val iso = entity.dueDate
                if (!iso.isNullOrBlank()) {
                    try {
                        val d = LocalDate.parse(iso)
                        when {
                            d.isEqual(today) -> todayCount++
                            d.isBefore(today) -> overdueCount++
                        }
                    } catch (_: Exception) { }
                }
            }

            if (todayCount == 0 && overdueCount == 0) {
                return Result.success()
            }

            val title = "Task Master – Daily Reminder"
            val message = buildString {
                if (todayCount > 0) append("You have $todayCount task(s) today. ")
                if (overdueCount > 0) append("$overdueCount task(s) are overdue.")
            }

            showNotification(title, message)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(title: String, message: String) {
        val builder = NotificationCompat.Builder(applicationContext, "daily_tasks_channel")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        val manager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1001, builder.build())
    }
}
