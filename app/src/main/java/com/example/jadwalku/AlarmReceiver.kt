package com.example.jadwalku

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.jadwalku.data.AppDatabase
import java.util.*

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private var mediaPlayer: MediaPlayer? = null
        const val ACTION_START_ALARM = "com.example.jadwalkuliahapp.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.jadwalkuliahapp.ACTION_STOP_ALARM"
        const val ACTION_REFRESH_ALARM = "REFRESH_ALARM"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START_ALARM -> {
                Log.d("AlarmReceiver", "ACTION_START_ALARM diterima")
                startAlarm(context, intent)
            }
            ACTION_STOP_ALARM -> {
                Log.d("AlarmReceiver", "ACTION_STOP_ALARM diterima")
                stopAlarm(context)
            }
            ACTION_REFRESH_ALARM -> {
                Log.d("AlarmReceiver", "ACTION_REFRESH_ALARM diterima")
                val offset = intent.getIntExtra("OFFSET", 30)
                refreshAlarms(context, offset)
            }
        }
    }

    private fun startAlarm(context: Context, intent: Intent) {
        Toast.makeText(context, "⏰ Alarm Berbunyi!", Toast.LENGTH_LONG).show()

        val uriString = intent.getStringExtra("ALARM_URI")
        val alarmUri = if (uriString != null) Uri.parse(uriString)
        else android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI



        mediaPlayer = MediaPlayer.create(context, alarmUri)
        mediaPlayer?.isLooping = true
        mediaPlayer?.start()

        // Update widget agar menampilkan mata kuliah selanjutnya
        ScedulyWidget.updateWidget(context)

        showNotification(context)
    }

    private fun stopAlarm(context: Context) {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null

        val notificationManager = NotificationManagerCompat.from(context)
        notificationManager.cancel(1)

        Toast.makeText(context, "🔕 Alarm dimatikan", Toast.LENGTH_SHORT).show()
    }

    private fun showNotification(context: Context) {
        val channelId = "alarm_channel"
        val channelName = "Alarm Notification"

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = "Notifikasi saat alarm berbunyi"
            notificationManager.createNotificationChannel(channel)
        }

        val mainIntent = Intent(context, MainActivity::class.java)
        val mainPendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("⏰ Alarm Menyala!")
            .setContentText("Waktunya beraktivitas 🚀")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainPendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Matikan", stopPendingIntent)
            .setOngoing(true)
            .build()

        NotificationManagerCompat.from(context).notify(1, notification)
    }

    // 🔄 Fungsi untuk refresh alarm harian
    private fun refreshAlarms(context: Context, offsetMinutes: Int) {
        Toast.makeText(context, "🔄 Menyegarkan alarm hari ini...", Toast.LENGTH_SHORT).show()
        val db = AppDatabase.getInstance(context)
        val hariIni = getTodayName()

        val jadwalHariIni = db.jadwalDao().getJadwalByHari(hariIni)
        if (jadwalHariIni.isEmpty()) {
            Toast.makeText(context, "📅 Tidak ada jadwal hari ini", Toast.LENGTH_SHORT).show()
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager

        for (jadwal in jadwalHariIni) {
            jadwal.waktumulai?.let { dbMinutes ->
                val scheduledHour = (dbMinutes / 60).toInt()
                val scheduledMinute = (dbMinutes % 60).toInt()

                val scheduledCal = Calendar.getInstance().apply {
                    timeInMillis = System.currentTimeMillis()
                    set(Calendar.HOUR_OF_DAY, scheduledHour)
                    set(Calendar.MINUTE, scheduledMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val triggerCal = scheduledCal.clone() as Calendar
                triggerCal.add(Calendar.MINUTE, -offsetMinutes)

                if (triggerCal.timeInMillis <= System.currentTimeMillis()) {
                    triggerCal.add(Calendar.DAY_OF_MONTH, 1)
                }

                val newIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_START_ALARM
                    putExtra("ALARM_URI", android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI.toString())
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    dbMinutes.toInt(),
                    newIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        try {
                            alarmManager.setExactAndAllowWhileIdle(
                                android.app.AlarmManager.RTC_WAKEUP,
                                triggerCal.timeInMillis,
                                pendingIntent
                            )
                        } catch (e: SecurityException) {
                            Log.e("AlarmReceiver", "Tidak punya izin SCHEDULE_EXACT_ALARM", e)
                        }
                    } else {
                        Log.w("AlarmReceiver", "Aplikasi belum diizinkan menjadwalkan alarm presisi")
                        // Bisa arahkan user ke pengaturan izin jika perlu
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        android.app.AlarmManager.RTC_WAKEUP,
                        triggerCal.timeInMillis,
                        pendingIntent
                    )
                }

                Log.d("AlarmReceiver", "Alarm baru diset: ${triggerCal.time}")
            }
        }

        Toast.makeText(context, "✅ Alarm hari ini diperbarui!", Toast.LENGTH_SHORT).show()
    }

    private fun getTodayName(): String {
        val hariIndex = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (hariIndex) {
            Calendar.MONDAY -> "Senin"
            Calendar.TUESDAY -> "Selasa"
            Calendar.WEDNESDAY -> "Rabu"
            Calendar.THURSDAY -> "Kamis"
            Calendar.FRIDAY -> "Jumat"
            Calendar.SATURDAY -> "Sabtu"
            else -> "Minggu"
        }
    }
}
