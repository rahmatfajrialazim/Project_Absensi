package com.dicoding.projectabsen

data class AbsenData(
    val status: String = "",
    val jamMasuk: String = "",
    val jamKeluar: String = "",
    val isLate: Boolean = false,
    val isPulangCepat: Boolean = false
)