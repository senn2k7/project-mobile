package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.PertemuanJadwal

sealed class PengajarUiState<out T> {
    object Loading : PengajarUiState<Nothing>()
    data class Success<out T>(val data: T) : PengajarUiState<Nothing>()
    object Empty : PengajarUiState<Nothing>()
    data class CustomEmpty(val message: String) : PengajarUiState<Nothing>()
    data class Error(val message: String) : PengajarUiState<Nothing>()
}

data class PengajarProfilGuru(
    val uid: String = "",
    val nama: String = "",
    val gelar: String = "",
    val fotoUrl: String = "",
    val institusiId: String = ""
)

data class ProfilPelajar(
    val uid: String = "",
    val nama: String = "",
    val nim: String = "",
    val email: String = "",
    val programStudi: String = "",
    val institusi: String = "",
    val fotoUrl: String = ""
)

data class PengajarKelas(
    val id: String = "",
    val namaMataKuliah: String = "",
    val namaKelas: String = "",
    val kodeKelas: String = "",
    val jenisInstitusi: String = "",
    val semester: String = "",
    val ikon: String = "ic_book",
    val warna: String = "#1D5EFF",
    val jumlahPelajar: Int = 0,
    val guruId: String = "",
    val arsip: Boolean = false,
    /** Jenjang pendidikan (D1, D2, D3, D4, S1, S2, S3). */ val jenjang: String = "",
    /** Nama ruang kelas. */
    val ruang: String = "",
    /** Prodi atau fakultas (kelas institusi). */
    val prodi: String = "",
    /** Epoch millis jadwal mulai. */ val jadwalMulai: Long = 0L,
    /** Epoch millis jadwal selesai. */ val jadwalSelesai: Long = 0L
)

data class Kelas(
    val id: String = "",
    val namaMataKuliah: String = "",
    val namaKelas: String = "",
    val kodeKelas: String = "",
    val jenisInstitusi: String = "",
    val semester: String = "",
    val ikon: String = "ic_book",
    val warna: String = "#1D5EFF",
    val jumlahPelajar: Int = 0,
    val guruId: String = "",
    val arsip: Boolean = false,
    val deskripsi: String = "",
    val dosenPengampu: String = "",
    val dosenFotoUrl: String = "",
    val tanggalPertemuan: Long = 0L,
    val pertemuanKe: Int = 0,
    /** "SMA", "SMP", "SD", "TK", "Lainnya". */
    val jenjang: String = "",
    /** Nama ruang kelas. */
    val ruang: String = "",
    /** Prodi atau fakultas (kelas institusi). */
    val prodi: String = "",
    /** Jumlah pertemuan kelas institusi (0 untuk mandiri). */
    val jumlahPertemuan: Int = 0,
    /** Daftar nomor pertemuan otomatis, contoh ["P1".."P15"]. */
    val pertemuan: List<String> = emptyList(),
    /** Daftar pertemuan jadwal institusi. */
    val pertemuanJadwal: List<PertemuanJadwal> = emptyList(),
    /** Epoch millis mulai & selesai jadwal (0 untuk mandiri). */
    val jadwalMulai: Long = 0,
    val jadwalSelesai: Long = 0
)

data class Materi(
    val id: String = "",
    val kelasId: String = "",
    val pertemuanKe: Int = 1,
    val judul: String = "",
    val deskripsi: String = "",
    val namaFile: String = "",
    val tipeFile: String = "",
    val ukuranByte: Long = 0L,
    val url: String = "",
    val createdAt: Long = 0L
)

data class Tugas(
    val id: String = "",
    val kelasId: String = "",
    val judul: String = "",
    val deskripsi: String = "",
    val pertemuanKe: Int = 1,
    val ikon: String = "ic_assignment_check",
    val tenggat: Long = 0L,
    val totalPelajar: Int = 0,
    val jumlahMengumpulkan: Int = 0,
    val status: String = "dipublikasikan", // "draf" atau "dipublikasikan"
    val createdAt: Long = 0L
)

data class LampiranTugas(
    val id: String = "",
    val tugasId: String = "",
    val nama: String = "",
    val tipeFile: String = "",
    val ukuranByte: Long = 0L,
    val url: String = ""
)

data class Kuis(
    val id: String = "",
    val kelasId: String = "",
    val pertemuanKe: Int = 1,
    val judul: String = "",
    val instruksi: String = "",
    val durasiMenit: Int = 20,
    val nilaiMinimal: Int = 0,
    val jumlahSoal: Int = 5,
    val namaFileSoal: String = "",
    val tipeFileSoal: String = "",
    val ukuranByteFileSoal: Long = 0L,
    val urlFileSoal: String = "",
    val status: String = "dipublikasikan", // "draf" atau "dipublikasikan"
    val createdAt: Long = 0L,
    val publishedAt: Long = 0L,
    val tenggat: Long = 0L,
    val jadwalMulai: Long = 0L,
    val jadwalSelesai: Long = 0L,
    val soal: List<Soal> = emptyList()
)

data class OpsiSoal(
    val kode: String = "",
    val teks: String = ""
)

data class Soal(
    val id: String = "",
    val kuisId: String = "",
    val nomor: Int = 1,
    val pertanyaan: String = "",
    val opsi: List<OpsiSoal> = emptyList(),
    val kunciJawaban: String = "A",
    val tipe: String = "pg", // "pg" pilihan ganda, "isian" isian singkat
    val jawabanIsian: String = ""
)

data class JawabanSoal(
    val soalId: String = "",
    val kodeDipilih: String = "",
    val benar: Boolean = false
)

enum class StatusPengerjaanKuis {
    BELUM_DIKERJAKAN, SEDANG_DIKERJAKAN, SUDAH_DIKERJAKAN
}

fun statusPengerjaanKuis(jawabanSelesai: Boolean, progresJawaban: List<JawabanSoal>): StatusPengerjaanKuis =
    when {
        jawabanSelesai -> StatusPengerjaanKuis.SUDAH_DIKERJAKAN
        progresJawaban.any { it.kodeDipilih.isNotBlank() } -> StatusPengerjaanKuis.SEDANG_DIKERJAKAN
        else -> StatusPengerjaanKuis.BELUM_DIKERJAKAN
    }

data class HasilKuis(
    val id: String = "",
    val kuisId: String = "",
    val kelasId: String = "",
    val pelajarId: String = "",
    val namaPelajar: String = "",
    val nim: String = "",
    val fotoUrl: String = "",
    val nilai: Int? = null, // null jika belum selesai
    val nilaiMaks: Int = 100,
    val status: String = "selesai", // "selesai" atau "belum_selesai"
    val durasiPengerjaanMenit: Int = 0,
    val waktuMulai: Long = 0L,
    val waktuSelesai: Long = 0L,
    val jawaban: List<JawabanSoal> = emptyList(),
    val lulus: Boolean = false
)

data class PelajarKelas(
    val uid: String = "",
    val nama: String = "",
    val nim: String = "",
    val fotoUrl: String = ""
)

data class Pengumpulan(
    val id: String = "",
    val tugasId: String = "",
    val pelajarId: String = "",
    val namaPelajar: String = "",
    val fotoUrl: String = "",
    val waktuKumpul: Long = 0L,
    val namaFile: String = "",
    val tipeFile: String = "",
    val ukuranByte: Long = 0L,
    val url: String = "",
    val jawabanText: String = "",
    val nilai: Int? = null,
    val catatanPengajar: String = ""
)

data class DaftarPengumpulan(
    val sudahMengumpulkan: List<Pengumpulan> = emptyList(),
    val belumMengumpulkan: List<PelajarKelas> = emptyList(),
    val totalSudah: Int = 0,
    val totalBelum: Int = 0
)

data class FileLampiranInput(
    val uriString: String = "",
    val nama: String = "",
    val tipeFile: String = "",
    val ukuranByte: Long = 0L,
    val filePath: String = ""
)

data class FileUpload(
    val fileName: String = "",
    val filePath: String = "",
    val mimeType: String = "",
    val fileSize: Long = 0L
)

data class InputMateri(
    val kelasId: String = "",
    val pertemuanKe: Int = 1,
    val judul: String = "",
    val deskripsi: String = "",
    val file: FileLampiranInput? = null,
    val uploads: List<FileUpload> = emptyList()
)

data class InputTugas(
    val kelasId: String = "",
    val judul: String = "",
    val deskripsi: String = "",
    val pertemuanKe: Int = 1,
    val tenggat: Long = 0L,
    val lampiranList: List<FileLampiranInput> = emptyList(),
    val uploads: List<FileUpload> = emptyList()
)

data class InputKuis(
    val kelasId: String = "",
    val pertemuanKe: Int = 1,
    val judul: String = "",
    val instruksi: String = "",
    val durasiMenit: Int = 20,
    val nilaiMinimal: Int = 0,
    val jumlahSoal: Int = 0,
    val fileSoal: FileLampiranInput? = null,
    val status: String = "dipublikasikan",
    val jadwalMulai: Long = 0L,
    val jadwalSelesai: Long = 0L,
    val soal: List<Soal> = emptyList()
)

data class PesanDiskusi(
    val id: String = "",
    val kelasId: String = "",
    val pengirimId: String = "",
    val namaPengirim: String = "",
    val teks: String = "",
    val waktu: Long = System.currentTimeMillis(),
    val isKode: Boolean = false
)

data class PesanChatAi(
    val id: String = "",
    val teks: String = "",
    val isDariUser: Boolean = false,
    val waktu: Long = System.currentTimeMillis()
)

data class PengajarStatistikBeranda(
    val kelasDiampu: Int = 0,
    val tugasAktif: Int = 0,
    val perluDinilai: Int = 0,
    val totalPelajar: Int = 0
)
