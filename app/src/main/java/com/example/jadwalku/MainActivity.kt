package com.example.jadwalku

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.jadwalku.databinding.ActivityMainBinding
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var fab: FloatingActionButton

    // SharedPreferences key
    private val PREFS_NAME = "AlarmPrefs"
    private val KEY_SWITCH = "switch_enabled"
    private val KEY_OFFSET = "offset_minutes"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fab = findViewById(R.id.btn_insert)
        replaceFragment(Home()) // tampilkan fragment default

        // 🔐 Cek izin exact alarm (wajib di Android 12 ke atas)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                startActivity(intent)
            }
        }

        // 🔘 Aksi tombol tambah
        fab.setOnClickListener {
            startActivity(Intent(this, EditorActivity::class.java))
        }

        // 🌟 Navigasi bottom
        binding.BottomNavigation.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.home -> replaceFragment(Home())
                R.id.event -> replaceFragment(Second())
                R.id.setting -> replaceFragment(Setting())
            }
            true
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        val fragmentTransaction = supportFragmentManager.beginTransaction()
        fragmentTransaction.replace(R.id.frame_layout, fragment)
        fragmentTransaction.commit()
    }
}
