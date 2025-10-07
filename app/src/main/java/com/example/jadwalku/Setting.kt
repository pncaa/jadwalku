package com.example.jadwalku

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import android.widget.Switch
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import com.example.jadwalku.data.entity.Jadwal
import com.example.jadwalku.data.AppDatabase
import java.util.*

class Setting : Fragment() {

    private lateinit var alarmManager: AlarmManager
    private lateinit var switchAlarm: Switch
    private lateinit var numberPicker: NumberPicker
    private lateinit var db: AppDatabase

    // 🔹 SharedPreferences untuk menyimpan state
    private val PREFS_NAME = "AlarmPrefs"
    private val KEY_SWITCH = "switch_enabled"
    private val KEY_OFFSET = "offset_minutes"

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(requireContext(), "Izin notifikasi diperlukan", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_setting, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        db = AppDatabase.getInstance(requireContext())

        switchAlarm = view.findViewById(R.id.switchReminder)
        numberPicker = view.findViewById(R.id.numberPicker)

        numberPicker.minValue = 0
        numberPicker.maxValue = 120

        // 🔹 Ambil state terakhir dari SharedPreferences
        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isSwitchOn = prefs.getBoolean(KEY_SWITCH, false)
        val savedOffset = prefs.getInt(KEY_OFFSET, 30)

        switchAlarm.isChecked = isSwitchOn
        numberPicker.value = savedOffset

        requestPermissions()

        // 🔹 Listener untuk switch
        switchAlarm.setOnCheckedChangeListener { _, isChecked ->
            val offset = numberPicker.value
            savePreferences(isChecked, offset)

            if (isChecked) {
                scheduleAllAlarmsForToday(offset)
                scheduleDailyRefresh(offset)
                Toast.makeText(requireContext(), "Siap siap bangun", Toast.LENGTH_SHORT).show()
            } else {
                cancelAllAlarmsForToday()
                cancelDailyRefresh()
                Toast.makeText(requireContext(), "Yah malah dimatiin!!!", Toast.LENGTH_SHORT).show()
            }
        }

        // 🔹 Listener untuk numberPicker
        numberPicker.setOnValueChangedListener { _, _, newVal ->
            savePreferences(switchAlarm.isChecked, newVal)
            if (switchAlarm.isChecked) {
                // update alarm jika sedang aktif
                cancelAllAlarmsForToday()
                scheduleAllAlarmsForToday(newVal)
            }
        }

        // Jika switch aktif, pastikan alarm diset ulang
        if (isSwitchOn) {
            scheduleAllAlarmsForToday(savedOffset)
            scheduleDailyRefresh(savedOffset)
        }
    }

    // 🔹 Simpan state ke SharedPreferences
    private fun savePreferences(isSwitchOn: Boolean, offset: Int) {
        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SWITCH, isSwitchOn)
            .putInt(KEY_OFFSET, offset)
            .apply()
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                val settingsIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                startActivity(settingsIntent)
            }
        }
    }

    // ✅ Menjadwalkan semua alarm hari ini
    private fun scheduleAllAlarmsForToday(offsetMinutes: Int) {
        val hariIni = getTodayName()
        val jadwalHariIni: List<Jadwal> = db.jadwalDao().getJadwalByHari(hariIni)

        if (jadwalHariIni.isEmpty()) {
            Toast.makeText(requireContext(), "Yey libur", Toast.LENGTH_SHORT).show()
            return
        }

        for (jadwal in jadwalHariIni) {
            jadwal.waktumulai?.let { dbMinutes ->
                scheduleAlarmBeforeDBTime(dbMinutes, offsetMinutes)
            }
        }

        Toast.makeText(requireContext(), "Semua sudah diatur!!!", Toast.LENGTH_SHORT).show()
    }

    private fun cancelAllAlarmsForToday() {
        val hariIni = getTodayName()
        val jadwalHariIni: List<Jadwal> = db.jadwalDao().getJadwalByHari(hariIni)

        for (jadwal in jadwalHariIni) {
            jadwal.waktumulai?.let { dbMinutes ->
                cancelAlarmForDB(dbMinutes)
            }
        }

        Toast.makeText(requireContext(), "Kamu sudah membatalkan semua alarm kids!!!", Toast.LENGTH_SHORT).show()
    }

    // ✅ Alarm sebelum jam DB
    private fun scheduleAlarmBeforeDBTime(dbMinutes: Long, offsetMinutes: Int) {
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

        val intent = Intent(requireContext(), AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_START_ALARM
            putExtra("ALARM_URI", android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI.toString())
            putExtra("DB_MINUTES", dbMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            dbMinutes.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerCal.timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarmForDB(dbMinutes: Long) {
        val intent = Intent(requireContext(), AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_START_ALARM
        }

        val pending = PendingIntent.getBroadcast(
            requireContext(),
            dbMinutes.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    // ✅ Tambahkan alarm pengulang harian jam 00:00
    private fun scheduleDailyRefresh(offsetMinutes: Int) {
        val intent = Intent(requireContext(), AlarmReceiver::class.java).apply {
            action = "REFRESH_ALARM"
            putExtra("OFFSET", offsetMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelDailyRefresh() {
        val intent = Intent(requireContext(), AlarmReceiver::class.java).apply {
            action = "REFRESH_ALARM"
        }

        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            9999,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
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
