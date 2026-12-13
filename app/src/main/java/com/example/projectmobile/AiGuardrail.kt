package com.example.projectmobile

import java.util.Locale

/**
 * Guardrail asisten: hanya membolehkan pertanyaan akademik/pendidikan.
 * Pertanyaan di luar akademik ditolak dan diarahkan ke materi atau tugas kelas.
 *
 * Urutan penilaian: topik terlarang menang KECUALI ada kata akademik kuat,
 * supaya "jelaskan inflasi dan harga" tetap boleh tapi "harga laptop" ditolak.
 */
object AiGuardrail {

    private val greetingKeys = listOf(
        "halo", "hai", "hello", "hi ", "selamat pagi", "selamat siang",
        "selamat sore", "selamat malam", "assalamualaikum"
    )

    /** Kata akademik kuat: menang atas daftar topik terlarang. */
    private val strongAcademicKeys = listOf(
        "akademik", "materi", "pelajaran", "kelas", "pertemuan", "soal", "kuis", "ujian",
        "uts", "uas", "remedial", "tugas", "nilai", "presensi", "absen", "kehadiran",
        "rangkum", "ringkas", "ringkasan", "rangkuman", "jelaskan", "penjelasan", "definisi",
        "pengertian", "konsep", "teori", "rumus", "latihan", "belajar", "siswa", "pelajar",
        "dosen", "guru", "sekolah", "kuliah", "mapel", "mata kuliah", "praktikum", "skripsi",
        "jurnal", "referensi", "fisika", "kimia", "biologi", "matematika", "sejarah", "ekonomi",
        "geografi", "sosiologi", "bahasa inggris", "pemrograman", "kode", "coding", "algoritma",
        "database", "jaringan", "struktur data", "informatika", "ipa", "ips", "pkn",
        // Tambahan ranah akademik / pendidikan umum (universitas, politeknik, dll)
        "universitas", "politeknik", "kampus", "pendidikan", "mahasiswa", "mahasiswi",
        "fakultas", "jurusan", "semester", "sks", "beasiswa", "akreditasi", "sarjana",
        "diploma", "magister", "doktor", "profesor", "rektor", "dekan", "prodi",
        "kurikulum", "riset", "penelitian", "seminar", "skripsi", "tesis", "disertasi"
    )

    private val academicKeys = strongAcademicKeys + listOf(
        "ide soal", "soal kuis", "statistik", "perkembangan", "instruksi", "saran",
        "berikutnya", "program", "error", "bug", "debug", "tips", "cara belajar",
        "metode belajar", "manajemen waktu", "hafalan", "fokus", "apa itu", "maksud",
        "bedanya", "perbedaan", "mengapa", "kenapa", "bagaimana", "contoh", "sederhana",
        "paham", "memahami", "semangat", "motivasi", "malas", "capek", "stres",
        "siapa kamu", "siapa nama", "perkenalkan", "kenalan", "bisa apa", "bantuan",
        "cara pakai", "fitur", "aplikasi", "terima kasih", "makasih", "apa kabar"
    )

    /** Topik yang jelas di luar akademik. */
    private val blockedKeys = listOf(
        "judi", "slot", "togel", "taruhan", "betting", "kasino",
        "porno", "bokep", "sex", "seks", "vulgar",
        "politik", "presiden", "pemilu", "partai", "capres",
        "cuaca", "prakiraan cuaca",
        "resep", "masak", "masakan", "kuliner",
        "film", "lagu", "musik", "drakor", "anime", "gaming", "pubg",
        "jual beli", "harga", "diskon", "crypto", "bitcoin", "saham", "trading", "investasi",
        "gosip", "artis", "selebgram", "pacar", "gebetan", "jodoh",
        "pinjaman", "utang", "kartu kredit", "top up"
    )

    fun isAllowed(prompt: String): Boolean {
        val p = prompt.lowercase(Locale.ROOT).trim()
        if (p.isEmpty()) return false
        val blocked = blockedKeys.any { p.contains(it) }
        val strongAcademic = strongAcademicKeys.any { p.contains(it) }
        if (blocked && !strongAcademic) return false
        return isGreeting(p) || academicKeys.any { p.contains(it) }
    }

    fun isGreeting(prompt: String): Boolean {
        val p = prompt.lowercase(Locale.ROOT).trim()
        if (p.isEmpty()) return false
        if (greetingKeys.any { p.startsWith(it) }) return true
        return p.split(Regex("\\s+")).size <= 3 && greetingKeys.any { p.contains(it) }
    }

    /** Pertanyaan tentang jati diri asisten, bukan pertanyaan materi. */
    fun isIdentityPrompt(prompt: String): Boolean {
        val p = prompt.lowercase(Locale.ROOT).trim()
        return listOf(
            "siapa kamu", "kamu siapa", "siapa nama", "namamu", "nama kamu",
            "perkenalkan", "kenalan", "kamu itu apa", "apa itu temanstudiai",
            "kamu bisa apa", "bisa apa saja", "kemampuanmu", "fungsimu"
        ).any { p.contains(it) }
    }

    fun rejectionMessage(): String =
        "Maaf, aku hanya asisten akademik, jadi pertanyaan di luar akademik tidak bisa dijawab. " +
            "Coba tanyakan tentang materi kelas, tugas, kuis, nilai, atau presensi."
}
