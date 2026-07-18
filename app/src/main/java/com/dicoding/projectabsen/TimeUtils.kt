package com.dicoding.projectabsen

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object TimeUtils {

    // Mendapatkan tanggal hari ini, contoh: "2026-07-19"
    fun getCurrentDate(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Calendar.getInstance().time)
    }

    // Mendapatkan bulan saat ini, contoh: "07"
    fun getCurrentMonth(): String {
        val formatter = SimpleDateFormat("MM", Locale.getDefault())
        return formatter.format(Calendar.getInstance().time)
    }

    // Mendapatkan tahun saat ini, contoh: "2026"
    fun getCurrentYear(): String {
        val formatter = SimpleDateFormat("yyyy", Locale.getDefault())
        return formatter.format(Calendar.getInstance().time)
    }

    // Mendapatkan jam saat ini, contoh: "09:15"
    fun getCurrentTime(): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        return formatter.format(Calendar.getInstance().time)
    }

    // Mengecek apakah jam saat ini melebihi 10:00 pagi
    fun isLate(currentTime: String): Boolean {
        return try {
            val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            val limitTime = formatter.parse("10:00") // Patokan Telat
            val checkTime = formatter.parse(currentTime)
            checkTime?.after(limitTime) == true
        } catch (e: Exception) {
            false
        }
    }

    // Fungsi baru untuk mendeteksi pulang cepat
    fun isPulangCepat(currentTime: String): Boolean {
        return try {
            val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            val limitTime = formatter.parse("17:30") // Patokan Pulang Cepat
            val checkTime = formatter.parse(currentTime)
            checkTime?.before(limitTime) == true // Jika di bawah 17:30, maka true
        } catch (e: Exception) {
            false
        }
    }
}