package com.example.jadwalku

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.jadwalku.data.AppDatabase
import com.example.jadwalku.data.entity.Jadwal
import java.text.SimpleDateFormat
import java.util.*

class ScedulyWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.jadwalku.ACTION_REFRESH_WIDGET"

        private fun getTodayName(): String {
            return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Senin"
                Calendar.TUESDAY -> "Selasa"
                Calendar.WEDNESDAY -> "Rabu"
                Calendar.THURSDAY -> "Kamis"
                Calendar.FRIDAY -> "Jumat"
                Calendar.SATURDAY -> "Sabtu"
                else -> "Minggu"
            }
        }

        private fun formatJam(totalMenit: Long?): String {
            if (totalMenit == null) return "--:--"
            val jam = totalMenit / 60
            val menit = totalMenit % 60
            return String.format("%02d:%02d", jam, menit)
        }

        fun updateWidget(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, ScedulyWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)

            val views = RemoteViews(context.packageName, R.layout.sceduly_widget)

            // 🔹 Update jam & tanggal realtime
            val calendar = Calendar.getInstance()
            val timeFormat = SimpleDateFormat("HH:mm", Locale("id"))
            val dateFormat = SimpleDateFormat("EEEE, dd MMM yyyy", Locale("id"))
            views.setTextViewText(R.id.tv_widget_time, timeFormat.format(calendar.time))
            views.setTextViewText(R.id.tv_widget_date, dateFormat.format(calendar.time))

            // 🔹 Ambil jadwal hari ini
            val db = AppDatabase.getInstance(context)
            val todayName = getTodayName()
            val allJadwal: List<Jadwal> = db.jadwalDao().getJadwalByHari(todayName)

            val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
            Log.d("WidgetDebug", "Sekarang: $nowMinutes menit | Jadwal hari ini: $allJadwal")

            // 🔹 Ambil jadwal berikutnya
            val nextJadwal = allJadwal
                .filter { it.waktumulai != null && it.waktumulai!! > nowMinutes }
                .minByOrNull { it.waktumulai!! - nowMinutes }

            if (nextJadwal != null) {
                views.setTextViewText(R.id.namajadwal, nextJadwal.namajadwal ?: "-")
                views.setTextViewText(R.id.ruangan, nextJadwal.ruangan ?: "-")
                views.setTextViewText(
                    R.id.jam,
                    "${formatJam(nextJadwal.waktumulai)} - ${formatJam(nextJadwal.waktuselesai)}"
                )
            } else {
                views.setTextViewText(R.id.namajadwal, "--")
                views.setTextViewText(R.id.ruangan, "-")
                views.setTextViewText(R.id.jam, "--:--")
            }

            // 🔹 Tombol refresh
            val refreshIntent = Intent(context, ScedulyWidget::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 123, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh_widget, pendingIntent)

            // 🔹 Update semua widget
            appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidget(context)
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET -> updateWidget(context)
        }
    }

    override fun onEnabled(context: Context) {
        // 🔹 Update tiap menit untuk realtime
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScedulyWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setRepeating(
            AlarmManager.RTC,
            System.currentTimeMillis(),
            60_000,
            pendingIntent
        )
    }

    override fun onDisabled(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScedulyWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
