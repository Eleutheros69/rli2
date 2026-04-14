package com.example.a456

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class ReminderManager(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleReminder(event: CalendarEvent, eventTime: Calendar) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("event_title", event.title)
            putExtra("event_message", "${event.title} 于 ${event.startTime} 开始")
            putExtra("event_id", event.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 提前5分钟提醒
        val reminderTime = eventTime.timeInMillis - (5 * 60 * 1000)

        if (reminderTime > System.currentTimeMillis()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            }
        } else if (reminderTime <= System.currentTimeMillis() && eventTime.timeInMillis > System.currentTimeMillis()) {
            // 如果提醒时间已过但事件还没开始，立即提醒
            val immediateIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("event_title", event.title)
                putExtra("event_message", "${event.title} 即将开始")
                putExtra("event_id", event.id)
            }
            val immediatePendingIntent = PendingIntent.getBroadcast(
                context,
                event.id.hashCode() + 1,
                immediateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 1000, immediatePendingIntent)
        }
    }

    fun cancelReminder(eventId: String) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}