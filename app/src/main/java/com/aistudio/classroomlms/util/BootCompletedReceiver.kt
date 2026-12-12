package com.aistudio.classroomlms.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aistudio.classroomlms.LmsApplication
import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.entity.LessonPlanEntity
import java.util.concurrent.Executors

/**
 * BroadcastReceiver to handle device boot completed and reschedule reminders
 */
class BootCompletedReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            SafeLogger.d(TAG, "Device boot completed, rescheduling reminders")

            val pendingResult = goAsync()
            val executor = Executors.newSingleThreadExecutor()
            executor.execute {
                try {
                    val appContext = context.applicationContext as LmsApplication
                    val db = AppDatabase.getInstance(appContext)
                    val plannerDao = db.plannerDao()

                    // Get all lesson plans with enabled reminders
                    val plansWithReminders: List<LessonPlanEntity> = plannerDao.getLessonPlansWithReminders()

                    for (plan in plansWithReminders) {
                        if (plan.reminderEnabled && plan.reminderTime > 0) {
                            // Check if the reminder time is still in the future
                            if (plan.reminderTime > System.currentTimeMillis()) {
                                scheduleReminderNotification(
                                    appContext,
                                    plan.id ?: 0,
                                    plan.unitTitle,
                                    plan.reminderTime,
                                    plan.classroomId
                                )
                                SafeLogger.d(TAG, "Rescheduled reminder for lesson plan ${plan.id}")
                            } else {
                                SafeLogger.d(TAG, "Skipped reminder for lesson plan ${plan.id} - time has passed")
                            }
                        }
                    }
                } catch (e: Exception) {
                    SafeLogger.e(TAG, "Error rescheduling reminders on boot", e)
                } finally {
                    executor.shutdown()
                    pendingResult.finish()
                }
            }
        }
    }

    private fun scheduleReminderNotification(
        context: Context,
        lessonPlanId: Long,
        title: String,
        reminderTime: Long,
        classroomId: Long
    ) {
        // Calculate trigger time
        val triggerTime = reminderTime
        
        // Only schedule if the reminder time is in the future
        if (triggerTime > System.currentTimeMillis()) {
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                action = "ACTION_SHOW_REMINDER"
                putExtra("lesson_plan_id", lessonPlanId)
                putExtra("title", "Lesson Plan Reminder: $title")
                putExtra("message", "Your lesson plan '$title' is due now")
                putExtra("classroom_id", classroomId)
                putExtra("notification_type", "lesson_reminder")
            }
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                lessonPlanId.toInt(), // Use lessonPlanId as request code for uniqueness
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (canScheduleExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
            
            SafeLogger.d(TAG, "Scheduled reminder for lesson plan $lessonPlanId at $triggerTime")
        }
    }
}