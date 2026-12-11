package com.example.projectmobile.ui.pengajar.institusi

data class AktivitasPelajar(
    val id: String = "",
    val jenis: String = "", // "TUGAS", "KUIS", "MATERI"
    val sumberId: String = "",
    val judul: String = "",
    val mataKuliah: String = "",
    val kelasId: String = "",
    val pertemuanKe: Int = 1,
    val tenggat: Long = 0L,
    val sudahSelesai: Boolean = false,
    val waktuSelesai: Long = 0L,
    val nilai: Int? = null,
    val nilaiMaks: Int = 100,
    val benar: Int = 0,
    val total: Int = 0,
    val lulus: Boolean = false
)
