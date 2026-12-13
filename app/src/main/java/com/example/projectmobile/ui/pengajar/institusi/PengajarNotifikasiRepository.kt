package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

enum class TipeNotifikasiPengajar {
    TUGAS_BARU,
    PENGINGAT_DEADLINE,
    TUGAS_DIKUMPULKAN,
    NILAI_DIBUTUHKAN,
    PENGUMUMAN_KELAS,
    MATERI_BARU
}

data class NotifikasiPengajar(
    val id: String = "",
    val judul: String = "",
    val isi: String = "",
    val tipe: TipeNotifikasiPengajar = TipeNotifikasiPengajar.PENGUMUMAN_KELAS,
    val sudahDibaca: Boolean = false,
    val createdAt: Long = 0L,
    val sumberId: String = "",
    val kelasId: String = ""
)

interface PengajarNotifikasiRepository {
    fun getUnreadCount(): Flow<Int>
    fun getNotifikasi(pengajarId: String): Flow<List<NotifikasiPengajar>>
    suspend fun tandaiDibaca(id: String): Result<Unit>
    suspend fun tandaiSemuaDibaca(pengajarId: String): Result<Unit>
}

class EmptyPengajarNotifikasiRepository : PengajarNotifikasiRepository {
    override fun getUnreadCount(): Flow<Int> = flowOf(0)
    override fun getNotifikasi(pengajarId: String): Flow<List<NotifikasiPengajar>> = flowOf(emptyList())
    override suspend fun tandaiDibaca(id: String): Result<Unit> = Result.failure(Exception("Not connected"))
    override suspend fun tandaiSemuaDibaca(pengajarId: String): Result<Unit> = Result.failure(Exception("Not connected"))
}
