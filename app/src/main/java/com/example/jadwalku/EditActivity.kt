package com.example.jadwalku.ui

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.jadwalku.R
import com.example.jadwalku.data.AppDatabase
import com.example.jadwalku.data.entity.Jadwal

class EditActivity : AppCompatActivity() {

    private lateinit var edtNama: EditText
    private lateinit var edtHari: AutoCompleteTextView
    private lateinit var edtRuangan: EditText
    private lateinit var edtMulai: TimePicker
    private lateinit var edtSelesai: TimePicker
    private lateinit var btnSimpan: Button
    private lateinit var btnBack: ImageButton
    private lateinit var database: AppDatabase

    private var jadwalId: Int? = null

    private val hariList = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)

        // Inisialisasi views
        edtNama = findViewById(R.id.edtNama)
        edtHari = findViewById(R.id.edtHari)
        edtRuangan = findViewById(R.id.edtRuangan)
        edtMulai = findViewById(R.id.edtMulai)
        edtSelesai = findViewById(R.id.edtSelesai)
        btnSimpan = findViewById(R.id.btnSimpan)
        btnBack = findViewById(R.id.btn_back)

        edtMulai.setIs24HourView(true)
        edtSelesai.setIs24HourView(true)

        database = AppDatabase.getInstance(applicationContext)

        // Isi dropdown hari
        val adapterHari = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, hariList)
        edtHari.setAdapter(adapterHari)

        // Ambil ID dari intent
        jadwalId = intent.getIntExtra("id", -1)

        // Load data lama
        val jadwal = database.jadwalDao().getAll().find { it.id == jadwalId }
        jadwal?.let {
            edtNama.setText(it.namajadwal)
            edtHari.setText(it.hari, false)
            edtRuangan.setText(it.ruangan)
            edtMulai.hour = (it.waktumulai?.div(60))?.toInt() ?: 0
            edtMulai.minute = (it.waktumulai?.rem(60))?.toInt() ?: 0
            edtSelesai.hour = (it.waktuselesai?.div(60))?.toInt() ?: 0
            edtSelesai.minute = (it.waktuselesai?.rem(60))?.toInt() ?: 0
        }

        // Tombol Simpan
        btnSimpan.setOnClickListener {
            if (edtNama.text.isNotEmpty() && edtHari.text.isNotEmpty() && edtRuangan.text.isNotEmpty()) {
                val mulai = edtMulai.hour * 60 + edtMulai.minute
                val selesai = edtSelesai.hour * 60 + edtSelesai.minute
                if (mulai < selesai) {
                    val updated = Jadwal(
                        id = jadwalId,
                        namajadwal = edtNama.text.toString(),
                        hari = edtHari.text.toString(),
                        ruangan = edtRuangan.text.toString(),
                        waktumulai = mulai.toLong(),
                        waktuselesai = selesai.toLong()
                    )
                    database.jadwalDao().update(updated)
                    finish()
                } else {
                    Toast.makeText(this, "Perhatikan lagi waktunya kids!!!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Datamu kosong kids!!!", Toast.LENGTH_SHORT).show()
            }
        }

        // Tombol Back
        btnBack.setOnClickListener {
            finish() // menutup activity dan kembali ke activity sebelumnya
        }
    }
}
