package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

enum class TipeNotifikasiPelajar {
    TUGAS_BARU,
    PENGINGAT_DEADLINE,
    NILAI_KELUAR,
    KUIS_BARU,
    PENGUMUMAN_KELAS,
    MATERI_BARU
}

data class NotifikasiPelajar(
    val id: String = "",
    val judul: String = "",
    val isi: String = "",
    val tipe: TipeNotifikasiPelajar = TipeNotifikasiPelajar.PENGUMUMAN_KELAS,
    val sudahDibaca: Boolean = false,
    val createdAt: Long = 0L,
    val sumberId: String = ""
)

interface PelajarNotifikasiRepository {
    fun getNotifikasi(pelajarId: String): Flow<List<NotifikasiPelajar>>
    suspend fun tandaiDibaca(id: String): Result<Unit>
    suspend fun tandaiSemuaDibaca(pelajarId: String): Result<Unit>
}

class EmptyPelajarNotifikasiRepository : PelajarNotifikasiRepository {
    override fun getNotifikasi(pelajarId: String): Flow<List<NotifikasiPelajar>> = flowOf(emptyList())

    override suspend fun tandaiDibaca(id: String): Result<Unit> =
        Result.failure(Exception("Belum terhubung ke database"))

    override suspend fun tandaiSemuaDibaca(pelajarId: String): Result<Unit> =
        Result.failure(Exception("Belum terhubung ke database"))
}
