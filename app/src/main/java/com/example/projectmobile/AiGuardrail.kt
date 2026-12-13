package com.example.projectmobile

import java.util.Locale

/**
 * Guardrail asisten: hanya membolehkan pertanyaan akademik/pendidikan.
 * Pertanyaan di luar akademik ditolak dan dituju lagi ke materi atau tugas kelas.
 */
object AiGuardrail {

    private val academicKeys = listOf(
        "akademik", "belajar", "kuis", "latihan", "soal", "tugas", "deadline", "tenggat",
        "jadwal", "nilai", "presensi", "absen", "hadir", "rangkum", "ringkasan", "rangkuman",
        "jelaskan", "penjelasan", "maksud", "sederhana", "paham", "materi", "pertemuan",
        "kelas", "pelajar", "dosen", "guru", "sekolah", "kuliah", "siswa", "mapel",
        "ide soal", "soal kuis", "statistik", "perkembangan", "instruksi", "saran", "berikutnya",
        "program", "coding", "kode", "error", "bug"
    )

    private val greetingKeys = listOf("halo", "hai", "hello", "selamat")

    fun isAllowed(prompt: String): Boolean {
        val p = prompt.lowercase(Locale.ROOT).trim()
        if (p.isEmpty()) return false
        return greetingKeys.any { p.contains(it) } || academicKeys.any { p.contains(it) }
    }

    fun rejectionMessage(): String =
        "Maaf, aku hanya asisten akademik, jadi pertanyaan di luar akademik tidak bisa dijawab. " +
            "Coba tanyakan tentang materi kelas, tugas, kuis, nilai, atau presensi."
}