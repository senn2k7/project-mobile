package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class FakeAktivitasPelajarRepository(
    private val kelasRepo: KelasRepository = FakePengajarKelasRepository(),
    private val materiRepo: MateriRepository = FakeMateriRepository(),
    private val tugasRepo: TugasRepository = FakeTugasRepository(kelasRepo),
    private val kuisRepo: KuisRepository = FakeKuisRepository(kelasRepo),
    private val pengumpulanRepo: PengumpulanRepository = FakePengumpulanRepository(),
    private val hasilKuisRepo: HasilKuisRepository = FakeHasilKuisRepository()
) : AktivitasPelajarRepository {

    override fun aktivitasPelajar(pelajarId: String): Flow<List<AktivitasPelajar>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }

        val currentTime = System.currentTimeMillis()

        return combine(
            kelasRepo.getKelasDiikuti("", pelajarId),
            tugasRepo.tugasUntukPelajar(pelajarId),
            pengumpulanRepo.getPengumpulanPelajar(pelajarId)
        ) { kelasList, tugasList, pengumpulanList ->
            val kelasMap = kelasList.associateBy { it.id }
            val pengumpulanMap = pengumpulanList.associateBy { it.tugasId }
            val resultList = mutableListOf<AktivitasPelajar>()

            // 1. Tugas dari repository reaktif
            for (tugas in tugasList) {
                val submission = pengumpulanMap[tugas.id]
                val namaMatkul = kelasMap[tugas.kelasId]?.namaMataKuliah ?: "Pemrograman Mobile"
                val isSudah = submission != null

                resultList.add(
                    AktivitasPelajar(
                        id = "act_tugas_${tugas.id}",
                        jenis = "TUGAS",
                        sumberId = tugas.id,
                        judul = tugas.judul,
                        mataKuliah = namaMatkul,
                        kelasId = tugas.kelasId,
                        pertemuanKe = tugas.pertemuanKe,
                        tenggat = tugas.tenggat,
                        sudahSelesai = isSudah,
                        waktuSelesai = submission?.waktuKumpul ?: 0L,
                        nilai = submission?.nilai
                    )
                )
            }

            // 2. Kuis - Variasi wajib Fake: kuis belum dikerjakan & kuis selesai berhasil
            resultList.add(
                AktivitasPelajar(
                    id = "act_kuis_k1",
                    jenis = "KUIS",
                    sumberId = "k1",
                    judul = "Kuis Sistem Cerdas",
                    mataKuliah = "Sistem Cerdas",
                    kelasId = "2",
                    pertemuanKe = 2,
                    tenggat = currentTime + 86400000L * 3,
                    sudahSelesai = false,
                    waktuSelesai = 0L,
                    nilai = null
                )
            )

            resultList.add(
                AktivitasPelajar(
                    id = "act_kuis_k2",
                    jenis = "KUIS",
                    sumberId = "k2",
                    judul = "Kuis Algoritma Pemrograman",
                    mataKuliah = "Pemrograman Mobile",
                    kelasId = "1",
                    pertemuanKe = 1,
                    tenggat = currentTime - 86400000L * 1,
                    sudahSelesai = true,
                    waktuSelesai = currentTime - 86400000L * 1,
                    nilai = 90,
                    nilaiMaks = 100,
                    benar = 9,
                    total = 10,
                    lulus = true
                )
            )

            // 3. Materi - Variasi wajib Fake: materi belum & materi sudah
            // TAFSIRAN Fake: Materi m1 diset sudah dipelajari, m2 diset belum dipelajari sebagai penentu deterministik dari id.
            resultList.add(
                AktivitasPelajar(
                    id = "act_materi_m1",
                    jenis = "MATERI",
                    sumberId = "m1",
                    judul = "Materi Pengenalan AI",
                    mataKuliah = "Sistem Cerdas",
                    kelasId = "2",
                    pertemuanKe = 1,
                    tenggat = 0L,
                    sudahSelesai = true,
                    waktuSelesai = currentTime - 86400000L * 1
                )
            )

            resultList.add(
                AktivitasPelajar(
                    id = "act_materi_m2",
                    jenis = "MATERI",
                    sumberId = "m2",
                    judul = "Materi Machine Learning Dasar",
                    mataKuliah = "Sistem Cerdas",
                    kelasId = "2",
                    pertemuanKe = 2,
                    tenggat = 0L,
                    sudahSelesai = false,
                    waktuSelesai = 0L
                )
            )

            resultList
        }
    }
}
