package com.example.a456

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("event_title") ?: "日程提醒"
        val message = intent.getStringExtra("event_message") ?: "您有新的日程安排"

        // 显示通知
        val notificationHelper = NotificationHelper(context)
        notificationHelper.showReminder(title, message)

        // 播放声音
        playAlarmSound(context)

        // 震动
        vibrateDevice(context)
    }

    private fun playAlarmSound(context: Context) {
        try {
            // 使用系统默认闹钟声音
            val mediaPlayer = MediaPlayer.create(context, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI)
            mediaPlayer?.apply {
                setVolume(1.0f, 1.0f)
                start()
                setOnCompletionListener {
                    release()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun vibrateDevice(context: Context) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 300, 500), -1))
        } else {
            vibrator.vibrate(longArrayOf(0, 500, 300, 500), -1)
        }
    }
}