package com.dicoding.projectabsen

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class AbsenViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    var dataAbsenSebulan = mutableStateMapOf<String, Map<String, AbsenData>>()
        private set

    init {
        ambilDataBulanIni()
    }

    private fun ambilDataBulanIni() {
        val bulanIni = TimeUtils.getCurrentMonth()
        val tahunIni = TimeUtils.getCurrentYear()

        db.collection("rekap_absen")
            .whereEqualTo("bulan", bulanIni)
            .whereEqualTo("tahun", tahunIni)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    println("Gagal mengambil data: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    dataAbsenSebulan.clear()

                    for (document in snapshots) {
                        val tanggal = document.getString("tanggal_lengkap") ?: ""
                        val dataKaryawanRaw = document.get("data_karyawan") as? Map<String, Any> ?: emptyMap()

                        val mapKaryawanParsed = mutableMapOf<String, AbsenData>()

                        for ((nama, dataRaw) in dataKaryawanRaw) {
                            val dataMap = dataRaw as? Map<String, Any> ?: emptyMap()
                            mapKaryawanParsed[nama] = AbsenData(
                                status = dataMap["status"] as? String ?: "",
                                jamMasuk = dataMap["jamMasuk"] as? String ?: "",
                                jamKeluar = dataMap["jamKeluar"] as? String ?: "",
                                // Ini yang sebelumnya bikin error, sekarang dijamin kebaca
                                isLate = dataMap["isLate"] as? Boolean ?: false,
                                isPulangCepat = dataMap["isPulangCepat"] as? Boolean ?: false
                            )
                        }
                        dataAbsenSebulan[tanggal] = mapKaryawanParsed
                    }
                }
            }
    }

    // Tambahkan Context untuk memunculkan pesan sukses/gagal di layar HP
    fun simpanDataAbsen(context: Context, namaKaryawan: String, dataAbsen: AbsenData) {
        val tanggalHariIni = TimeUtils.getCurrentDate()
        val bulanIni = TimeUtils.getCurrentMonth()
        val tahunIni = TimeUtils.getCurrentYear()

        // Mapping manual yang anti-error untuk Firebase
        val mapAbsenKhusus = hashMapOf(
            "status" to dataAbsen.status,
            "jamMasuk" to dataAbsen.jamMasuk,
            "jamKeluar" to dataAbsen.jamKeluar,
            "isLate" to dataAbsen.isLate,
            "isPulangCepat" to dataAbsen.isPulangCepat
        )

        val dataMap = hashMapOf(
            "tanggal_lengkap" to tanggalHariIni,
            "bulan" to bulanIni,
            "tahun" to tahunIni,
            "data_karyawan" to hashMapOf(
                namaKaryawan.lowercase() to mapAbsenKhusus
            )
        )

        db.collection("rekap_absen").document(tanggalHariIni)
            .set(dataMap, SetOptions.merge())
            .addOnSuccessListener {
                Toast.makeText(context, "Berhasil absen untuk $namaKaryawan!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Gagal terhubung ke server!", Toast.LENGTH_LONG).show()
            }
    }

    fun refreshDataManual(context: Context) {
        ambilDataBulanIni() // Memanggil ulang data dari Firebase
        Toast.makeText(context, "Memperbarui data...", Toast.LENGTH_SHORT).show()
    }
}