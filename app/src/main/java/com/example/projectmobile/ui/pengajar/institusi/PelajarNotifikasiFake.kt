package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

class FakePelajarNotifikasiRepository : PelajarNotifikasiRepository {

    private val notifikasiList = mutableListOf(
        NotifikasiPelajar(
            id = "notif_tugas_baru",
            judul = "Tugas Baru",
            isi = "Dosen memberikan tugas baru pada mata kuliah Pemrograman Mobile.",
            tipe = TipeNotifikasiPelajar.TUGAS_BARU,
            sudahDibaca = false,
            createdAt = System.currentTimeMillis() - 30 * 60 * 1000L,
            sumberId = "t1"
        ),
        NotifikasiPelajar(
            id = "notif_pengingat_deadline",
            judul = "Pengingat Deadline",
            isi = "Tugas UI Login Android harus dikumpulkan hari ini.",
            tipe = TipeNotifikasiPelajar.PENGINGAT_DEADLINE,
            sudahDibaca = false,
            createdAt = System.currentTimeMillis() - 55 * 60 * 1000L,
            sumberId = "t1"
        ),
        NotifikasiPelajar(
            id = "notif_nilai_keluar",
            judul = "Nilai Keluar",
            isi = "Nilai tugas Basis Data sudah diterbitkan.",
            tipe = TipeNotifikasiPelajar.NILAI_KELUAR,
            sudahDibaca = false,
            createdAt = System.currentTimeMillis() - 115 * 60 * 1000L,
            sumberId = "t3"
        ),
        NotifikasiPelajar(
            id = "notif_kuis_baru",
            judul = "Kuis Baru",
            isi = "Terdapat kuis baru pada mata kuliah Sistem Cerdas.",
            tipe = TipeNotifikasiPelajar.KUIS_BARU,
            sudahDibaca = true,
            createdAt = System.currentTimeMillis() - 170 * 60 * 1000L,
            sumberId = "k1"
        ),
        NotifikasiPelajar(
            id = "notif_pengumuman",
            judul = "Pengumuman Kelas",
            isi = "Dosen memberikan pengumuman baru.",
            tipe = TipeNotifikasiPelajar.PENGUMUMAN_KELAS,
            sudahDibaca = false,
            createdAt = System.currentTimeMillis() - 24 * 60 * 60 * 1000L - 60 * 60 * 1000L,
            sumberId = "1"
        ),
        NotifikasiPelajar(
            id = "notif_materi_baru",
            judul = "Materi Baru",
            isi = "Materi pembelajaran baru telah ditambahkan.",
            tipe = TipeNotifikasiPelajar.MATERI_BARU,
            sudahDibaca = true,
            createdAt = System.currentTimeMillis() - 24 * 60 * 60 * 1000L - 3 * 60 * 60 * 1000L,
            sumberId = "m1"
        )
    )

    private val state = MutableStateFlow<List<NotifikasiPelajar>>(notifikasiList.toList())

    override fun getNotifikasi(pelajarId: String): Flow<List<NotifikasiPelajar>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        return state
    }

    override suspend fun tandaiDibaca(id: String): Result<Unit> {
        val index = notifikasiList.indexOfFirst { it.id == id }
        if (index < 0) {
            return Result.failure(Exception("Notifikasi tidak ditemukan"))
        }
        notifikasiList[index] = notifikasiList[index].copy(sudahDibaca = true)
        state.value = notifikasiList.toList()
        return Result.success(Unit)
    }

    override suspend fun tandaiSemuaDibaca(pelajarId: String): Result<Unit> {
        if (pelajarId.isBlank()) {
            return Result.failure(Exception("Pelajar tidak ditemukan"))
        }
        for (i in notifikasiList.indices) {
            notifikasiList[i] = notifikasiList[i].copy(sudahDibaca = true)
        }
        state.value = notifikasiList.toList()
        return Result.success(Unit)
    }
}
