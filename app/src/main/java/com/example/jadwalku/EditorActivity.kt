package com.example.jadwalku

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.jadwalku.data.AppDatabase
import com.example.jadwalku.data.entity.Jadwal

class EditorActivity : AppCompatActivity() {

    private lateinit var namaMatkul: EditText
    private lateinit var hariDropdown: AutoCompleteTextView
    private lateinit var ruangan: EditText
    private lateinit var waktuMulai: TimePicker
    private lateinit var waktuSelesai: TimePicker
    private lateinit var btnSave: Button
    private lateinit var btnBack: ImageButton
    private lateinit var database: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        // 🔹 Inisialisasi view
        namaMatkul = findViewById(R.id.inp_nama_jadwal)
        hariDropdown = findViewById(R.id.inp_hari)
        ruangan = findViewById(R.id.inp_ruangan)
        waktuMulai = findViewById(R.id.inp_waktu_mulai)
        waktuSelesai = findViewById(R.id.inp_waktu_selesai)
        btnSave = findViewById(R.id.btn_save)
        btnBack = findViewById(R.id.btn_back)

        // 🔹 Set 24 jam
        waktuMulai.setIs24HourView(true)
        waktuSelesai.setIs24HourView(true)

        // 🔹 Database
        database = AppDatabase.getInstance(applicationContext)

        // 🔹 Dropdown hari
        val hariList = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        val adapterHari = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, hariList)
        hariDropdown.setAdapter(adapterHari)

        // 🔹 Tombol kembali
        btnBack.setOnClickListener { finish() }

        // 🔹 Tombol simpan
        btnSave.setOnClickListener {
            val nama = namaMatkul.text.toString()
            val hari = hariDropdown.text.toString()
            val ruang = ruangan.text.toString()
            val mulai = (waktuMulai.hour * 60 + waktuMulai.minute).toLong()
            val selesai = (waktuSelesai.hour * 60 + waktuSelesai.minute).toLong()

            // 🔹 Validasi input
            if (nama.isNotEmpty() && hari.isNotEmpty() && ruang.isNotEmpty()) {
                if (selesai > mulai) {
                    // 🔹 Buat objek jadwal
                    val jadwal = Jadwal(
                        id = null,
                        namajadwal = nama,
                        hari = hari,
                        ruangan = ruang,
                        waktumulai  = mulai,
                        waktuselesai = selesai
                    )

                    // 🔹 Masukkan ke database
                    database.jadwalDao().insertAll(jadwal)

                    Toast.makeText(this, "Jadwal berhasil disimpan ", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Perhatikan lagi waktunya kids!!!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Datamu kosong kids!!!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
