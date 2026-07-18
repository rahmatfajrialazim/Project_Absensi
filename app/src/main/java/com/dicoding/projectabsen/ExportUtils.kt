package com.dicoding.projectabsen

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import org.apache.poi.xwpf.usermodel.ParagraphAlignment
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.xwpf.usermodel.XWPFTableCell
import java.io.OutputStream

object ExportUtils {

    fun exportToWord(
        context: Context,
        dataBulanIni: Map<String, Map<String, AbsenData>>,
        daftarKaryawan: List<String>
    ) {
        try {
            // 1. Membaca file template_absen.docx asli dari folder assets Tuan Muda
            val inputStream = context.assets.open("template_absen.docx")
            val document = XWPFDocument(inputStream)

            val tahunIniString = TimeUtils.getCurrentYear()
            val bulanIniString = TimeUtils.getCurrentMonth()

            // 2. MENGISI TABEL PERTAMA (DAFTAR HADIR HARIAN)
            // Di Apache POI, tables[0] adalah tabel pertama yang ada di dokumen
            if (document.tables.isNotEmpty()) {
                val tableHarian = document.tables[0]

                for (tanggal in 1..31) {
                    // Karena baris 0 adalah Header (Tanggal | Ican | Inka...), baris 1 adalah tanggal 1
                    val row = tableHarian.getRow(tanggal) ?: continue
                    val hariString = tanggal.toString().padStart(2, '0')
                    val dateKey = "$tahunIniString-$bulanIniString-$hariString"
                    val dataHariItu = dataBulanIni[dateKey]

                    for (i in daftarKaryawan.indices) {
                        val nama = daftarKaryawan[i]
                        // Kolom 0 adalah angka tanggal, jadi nama karyawan dimulai dari kolom 1
                        val cell = row.getCell(i + 1)
                        val data = dataHariItu?.get(nama.lowercase())

                        if (data != null && data.status.isNotEmpty()) {
                            // Fungsi khusus untuk menulis ke sel tanpa merusak format template
                            tulisKeSelTemplate(cell, data)
                        }
                    }
                }
            }

            // 3. MENGISI TABEL KEDUA (REKAPITULASI BULANAN)
            // tables[1] adalah tabel rekap di halaman kedua
            if (document.tables.size > 1) {
                val tableRekap = document.tables[1]

                for (i in daftarKaryawan.indices) {
                    val nama = daftarKaryawan[i]
                    // Baris 0 adalah Header, baris 1 adalah Ican, baris 2 Inka, dst.
                    val row = tableRekap.getRow(i + 1) ?: continue

                    var totalH = 0
                    var totalS = 0
                    var totalI = 0
                    var totalA = 0

                    for (tanggal in 1..31) {
                        val hariString = tanggal.toString().padStart(2, '0')
                        val dateKey = "$tahunIniString-$bulanIniString-$hariString"
                        val data = dataBulanIni[dateKey]?.get(nama.lowercase())

                        when (data?.status) {
                            "Hadir" -> totalH++
                            "Sakit" -> totalS++
                            "Izin" -> totalI++
                            "Alpa/TK" -> totalA++
                        }
                    }

                    // Tulis hasil rekap ke kolom (1=H, 2=S, 3=I, 4=A).
                    // Kolom 5 (Keterangan) dibiarkan kosong sesuai template.
                    tulisTeksBiasa(row.getCell(1), if (totalH > 0) totalH.toString() else "")
                    tulisTeksBiasa(row.getCell(2), if (totalS > 0) totalS.toString() else "")
                    tulisTeksBiasa(row.getCell(3), if (totalI > 0) totalI.toString() else "")
                    tulisTeksBiasa(row.getCell(4), if (totalA > 0) totalA.toString() else "")
                }
            }

            // 4. SIMPAN SEBAGAI FILE BARU KE PENYIMPANAN HP
            val fileName = "Rekap_Absen_$bulanIniString.docx"
            val outputStream: OutputStream?

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/RekapAbsen")
                }
                val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                outputStream = uri?.let { resolver.openOutputStream(it) }
            } else {
                val targetFile = java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), fileName)
                outputStream = java.io.FileOutputStream(targetFile)
            }

            outputStream?.use { document.write(it) }
            document.close()
            inputStream.close() // Jangan lupa tutup stream template asli

            Toast.makeText(context, "Selesai! Cek folder Documents/RekapAbsen", Toast.LENGTH_LONG).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Gagal export: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // --- FUNGSI BANTUAN UNTUK FORMATTING ---

    private fun tulisKeSelTemplate(cell: XWPFTableCell, data: AbsenData) {
        // Hapus teks bawaan yang mungkin ada di dalam cell (biar rapi)
        val p = if (cell.paragraphs.isNotEmpty()) cell.paragraphs[0] else cell.addParagraph()
        for (i in p.runs.size - 1 downTo 0) { p.removeRun(i) }

        p.alignment = ParagraphAlignment.CENTER

        if (data.status != "Hadir") {
            val r = p.createRun()
            r.setText(data.status)
        } else {
            val rMasuk = p.createRun()
            if (data.isLate) rMasuk.color = "FF0000" // Merah kalau telat
            rMasuk.setText(data.jamMasuk.replace(":", "."))

            val rDash = p.createRun()
            rDash.setText("-")

            if (data.jamKeluar.isNotEmpty()) {
                val rKeluar = p.createRun()
                if (data.isPulangCepat) rKeluar.color = "FF0000" // Merah kalau pulang cepat
                rKeluar.setText(data.jamKeluar.replace(":", "."))
            }
        }
    }

    private fun tulisTeksBiasa(cell: XWPFTableCell, text: String) {
        val p = if (cell.paragraphs.isNotEmpty()) cell.paragraphs[0] else cell.addParagraph()
        for (i in p.runs.size - 1 downTo 0) { p.removeRun(i) }
        p.alignment = ParagraphAlignment.CENTER
        val r = p.createRun()
        r.setText(text)
    }
}