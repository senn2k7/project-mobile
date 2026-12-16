package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.AiGuardrail
import com.example.projectmobile.PertemuanJadwal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Locale

class FakePengajarProfilRepository : PengajarProfilRepository {
    override fun getProfil(): Flow<PengajarProfilGuru?> = flowOf(
        PengajarProfilGuru(
            uid = "teacher_budi",
            nama = "Pak Budi",
            gelar = "S.T., M.T.",
            fotoUrl = "",
            institusiId = "inst_01"
        )
    )
}

class FakeProfilPelajarRepository : ProfilPelajarRepository {
    private val profil = ProfilPelajar(
        uid = "pelajar_me",
        nama = "Andi Pratama",
        nim = "10522001",
        fotoUrl = ""
    )
    override fun getProfilPelajar(): Flow<ProfilPelajar?> = flowOf(profil)
    override suspend fun updateProfil(input: InputProfilPelajar): Result<Unit> = Result.success(Unit)
}

class FakePengajarKelasRepository : PengajarKelasRepository {
    private val currentTime = System.currentTimeMillis()
    private val allKelasFlow = MutableStateFlow(listOf(
        Kelas(
            id = "1",
            namaMataKuliah = "Pemrograman Mobile",
            namaKelas = "Kelas A",
            kodeKelas = "PM2025-A",
            jenisInstitusi = "Universitas",
            semester = "Semester 1",
            ikon = "ic_code",
            warna = "#1D5EFF",
            jumlahPelajar = 28,
            guruId = "teacher_budi",
            deskripsi = "Mata kuliah pengembangan aplikasi Android modern menggunakan Kotlin dan Jetpack.",
            dosenPengampu = "Dr. Budi Santoso",
            tanggalPertemuan = Calendar.getInstance().apply { timeInMillis = currentTime; add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0) }.timeInMillis,
            pertemuanKe = 1
        ),
        Kelas(
            id = "2",
            namaMataKuliah = "Sistem Cerdas",
            namaKelas = "Kelas B",
            kodeKelas = "SC2025-B",
            jenisInstitusi = "Universitas",
            semester = "Semester 1",
            ikon = "ic_database",
            warna = "#1D5EFF",
            jumlahPelajar = 32,
            guruId = "teacher_budi",
            deskripsi = "Studi tentang kecerdasan buatan, machine learning, dan sistem pakar.",
            dosenPengampu = "Dr. Rina Wati",
            tanggalPertemuan = Calendar.getInstance().apply { timeInMillis = currentTime; add(Calendar.DAY_OF_YEAR, 2); set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0) }.timeInMillis,
            pertemuanKe = 2
        ),
        Kelas(
            id = "3",
            namaMataKuliah = "Basis Data",
            namaKelas = "Kelas C",
            kodeKelas = "BD2025-C",
            jenisInstitusi = "Universitas",
            semester = "Semester 1",
            ikon = "ic_database",
            warna = "#1FAF6E",
            jumlahPelajar = 26,
            guruId = "teacher_budi",
            deskripsi = "Perancangan database relasional, normalisasi, dan SQL tingkat lanjut.",
            dosenPengampu = "Dr. Ahmad Fauzi",
            tanggalPertemuan = Calendar.getInstance().apply { timeInMillis = currentTime; add(Calendar.DAY_OF_YEAR, 3); set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0) }.timeInMillis,
            pertemuanKe = 1
        )
    ))
    private val allKelas: List<Kelas> get() = allKelasFlow.value

    override fun getKelasList(searchQuery: String, filterInstitusi: Boolean, semester: String, guruId: String): Flow<List<PengajarKelas>> {
        var filtered: List<PengajarKelas> = allKelas.map { it ->
            PengajarKelas(
                id = it.id,
                namaMataKuliah = it.namaMataKuliah,
                namaKelas = it.namaKelas,
                kodeKelas = it.kodeKelas,
                jenisInstitusi = it.jenisInstitusi,
                semester = it.semester,
                ikon = it.ikon,
                warna = it.warna,
                jumlahPelajar = it.jumlahPelajar,
                guruId = it.guruId,
                arsip = it.arsip
            )
        }
        if (guruId.isNotBlank()) {
            filtered = filtered.filter { it.guruId == guruId }
        }
        if (filterInstitusi) {
            filtered = filtered.filter { it.jenisInstitusi.isNotBlank() }
        }
        if (semester.isNotBlank() && semester != "Semester ▾") {
            filtered = filtered.filter { it.semester.equals(semester, ignoreCase = true) }
        }
        if (searchQuery.isNotBlank()) {
            filtered = filtered.filter {
                it.namaMataKuliah.contains(searchQuery, ignoreCase = true) ||
                        it.namaKelas.contains(searchQuery, ignoreCase = true) ||
                        it.kodeKelas.contains(searchQuery, ignoreCase = true)
            }
        }
        return flowOf(filtered)
    }

    override fun getKelasDiikuti(searchQuery: String, pelajarId: String): Flow<List<PengajarKelas>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        var filtered = allKelas.map { it ->
            PengajarKelas(
                id = it.id,
                namaMataKuliah = it.namaMataKuliah,
                namaKelas = it.namaKelas,
                kodeKelas = it.kodeKelas,
                jenisInstitusi = it.jenisInstitusi,
                semester = it.semester,
                ikon = it.ikon,
                warna = it.warna,
                jumlahPelajar = it.jumlahPelajar,
                guruId = it.guruId,
                arsip = it.arsip
            )
        }
        if (searchQuery.isNotBlank()) {
            filtered = filtered.filter {
                it.namaMataKuliah.contains(searchQuery, ignoreCase = true) ||
                        it.namaKelas.contains(searchQuery, ignoreCase = true) ||
                        it.kodeKelas.contains(searchQuery, ignoreCase = true)
            }
        }
        return flowOf(filtered)
    }

    override fun kelasById(id: String): Flow<Kelas?> {
        return allKelasFlow.map { list -> list.find { it.id == id } }
    }

    override suspend fun tambahPertemuan(kelasId: String, mulaiMillis: Long, selesaiMillis: Long): Result<Int> {
        val current = allKelasFlow.value
        val idx = current.indexOfFirst { it.id == kelasId }
        if (idx == -1) return Result.failure(Exception("Kelas tidak ditemukan"))
        if (selesaiMillis <= mulaiMillis) return Result.failure(Exception("Selesai harus setelah mulai"))
        val kelas = current[idx]
        val nextKe = (kelas.pertemuanJadwal.maxOfOrNull { it.ke } ?: 0) + 1
        val updated = current.toMutableList()
        updated[idx] = kelas.copy(
            pertemuanJadwal = kelas.pertemuanJadwal + PertemuanJadwal(nextKe, mulaiMillis, selesaiMillis),
            jumlahPertemuan = kelas.pertemuanJadwal.size + 1
        )
        allKelasFlow.value = updated
        return Result.success(nextKe)
    }

    override suspend fun updatePertemuan(kelasId: String, ke: Int, topik: String?, lampiranNama: String?, lampiranUrl: String?, sudahPresensi: Boolean?): Result<Unit> {
        val current = allKelasFlow.value
        val idx = current.indexOfFirst { it.id == kelasId }
        if (idx == -1) return Result.failure(Exception("Kelas tidak ditemukan"))
        val kelas = current[idx]
        val updatedPertemuan = kelas.pertemuanJadwal.map {
            if (it.ke != ke) it else it.copy(
                topik = topik ?: it.topik,
                lampiranNama = lampiranNama ?: it.lampiranNama,
                lampiranUrl = lampiranUrl ?: it.lampiranUrl,
                sudahPresensi = sudahPresensi ?: it.sudahPresensi
            )
        }
        val updated = current.toMutableList()
        updated[idx] = kelas.copy(pertemuanJadwal = updatedPertemuan)
        allKelasFlow.value = updated
        return Result.success(Unit)
    }
}

class FakeMateriRepository : MateriRepository {
    private val materiList = listOf(
        Materi(
            id = "m1",
            kelasId = "1",
            pertemuanKe = 1,
            judul = "Pengenalan Android Studio",
            deskripsi = "Materi dasar.",
            namaFile = "Modul 1.pdf",
            tipeFile = "application/pdf",
            ukuranByte = 1800000L,
            url = "",
            createdAt = System.currentTimeMillis() - 86400000L * 1
        ),
        Materi(
            id = "m2",
            kelasId = "2",
            pertemuanKe = 2,
            judul = "Machine Learning Dasar",
            deskripsi = "Materi lanjutan.",
            namaFile = "Modul 2.pdf",
            tipeFile = "application/pdf",
            ukuranByte = 1800000L,
            url = "",
            createdAt = System.currentTimeMillis() - 86400000L * 1
        ),
        Materi(
            id = "m3",
            kelasId = "3",
            pertemuanKe = 3,
            judul = "Normalisasi Tabel",
            deskripsi = "Materi basis data.",
            namaFile = "Modul 3.pdf",
            tipeFile = "application/pdf",
            ukuranByte = 1800000L,
            url = "",
            createdAt = System.currentTimeMillis() - 86400000L * 1
        )
    )

    override fun materiPerKelas(kelasId: String): Flow<List<Materi>> {
        return flowOf(materiList.filter { it.kelasId == kelasId || it.kelasId == "1" })
    }

    override fun materiById(kelasId: String, materiId: String): Flow<Materi?> {
        return flowOf(materiList.firstOrNull { it.id == materiId })
    }

    override suspend fun buatMateri(input: InputMateri): Result<String> {
        return Result.success("materi_sukses_${System.currentTimeMillis()}")
    }
}

class FakeTugasRepository(
    private val kelasRepo: KelasRepository = FakePengajarKelasRepository()
) : TugasRepository {
    private val currentTime = System.currentTimeMillis()
    private val tugasListFlow = MutableStateFlow(listOf(
        Tugas(
            id = "t1",
            kelasId = "1",
            judul = "Membuat UI Login Android",
            deskripsi = "Buat antarmuka login menggunakan ConstraintLayout dan Material Components.",
            pertemuanKe = 2,
            ikon = "ic_assignment_check",
            tipe = "individu",
            tenggat = currentTime + 86400000L * 2, // 2 days later (pending)
            totalPelajar = 28,
            jumlahMengumpulkan = 18,
            status = "dipublikasikan",
            createdAt = currentTime - 86400000L * 3
        ),
        Tugas(
            id = "t2",
            kelasId = "2",
            judul = "Tugas Sistem Cerdas",
            deskripsi = "Analisis logika.",
            pertemuanKe = 1,
            ikon = "ic_assignment_check",
            tipe = "individu",
            tenggat = currentTime - 86400000L * 1, // Past (completed) -> ~40% (13/32)
            totalPelajar = 32,
            jumlahMengumpulkan = 13,
            status = "dipublikasikan",
            createdAt = currentTime - 86400000L * 5
        ),
        Tugas(
            id = "t3",
            kelasId = "3",
            judul = "Tugas Basis Data",
            deskripsi = "Query SQL.",
            pertemuanKe = 2,
            ikon = "ic_assignment_check",
            tipe = "individu",
            tenggat = currentTime - 86400000L * 1, // Past (completed) -> ~75% (19/26)
            totalPelajar = 26,
            jumlahMengumpulkan = 19,
            status = "dipublikasikan",
            createdAt = currentTime - 86400000L * 4
        )
    ))
    private val tugasList: List<Tugas> get() = tugasListFlow.value

    private val lampiranList = listOf(
        LampiranTugas(
            id = "l1",
            tugasId = "t1",
            nama = "Panduan_UI_Login.pdf",
            tipeFile = "application/pdf",
            ukuranByte = 1200000L,
            url = ""
        )
    )

    override fun tugasPerKelas(kelasId: String, filter: String): Flow<List<Tugas>> {
        return tugasListFlow.map { all ->
            var list = all.filter { it.kelasId == kelasId || it.kelasId == "1" }
            if (filter.equals("BERLANGSUNG", ignoreCase = true)) {
                list = list.filter { TaskStatusUtils.hitungStatus(it.tenggat) == "Berlangsung" }
            } else if (filter.equals("SELESAI", ignoreCase = true)) {
                list = list.filter { TaskStatusUtils.hitungStatus(it.tenggat) == "Selesai" }
            }
            list
        }
    }

    override fun tugasMendatang(pelajarId: String): Flow<List<Tugas>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        return kelasRepo.getKelasDiikuti("", pelajarId).map { kelasList ->
            val followedKelasIds = kelasList.map { it.id }
            val now = System.currentTimeMillis()
            tugasList.filter { 
                it.tenggat > now && followedKelasIds.contains(it.kelasId)
            }.sortedBy { it.tenggat }
        }
    }

    override fun tugasUntukPelajar(pelajarId: String): Flow<List<Tugas>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        return kelasRepo.getKelasDiikuti("", pelajarId).map { kelasList ->
            val followedKelasIds = kelasList.map { it.id }
            tugasList.filter { followedKelasIds.contains(it.kelasId) || it.kelasId == "1" }
        }
    }

    override fun tugasById(id: String): Flow<Tugas?> {
        return tugasListFlow.map { list -> list.find { it.id == id } ?: list.firstOrNull() }
    }

    override fun lampiran(tugasId: String): Flow<List<LampiranTugas>> {
        return flowOf(lampiranList.filter { it.tugasId == tugasId })
    }

    override suspend fun buatTugas(input: InputTugas): Result<String> {
        return Result.success("tugas_sukses_${System.currentTimeMillis()}")
    }

    override suspend fun updateTugas(tugasId: String, input: InputTugas): Result<Unit> {
        val current = tugasListFlow.value
        val idx = current.indexOfFirst { it.id == tugasId }
        if (idx == -1) return Result.failure(Exception("Tugas tidak ditemukan"))
        val updated = current.toMutableList()
        updated[idx] = updated[idx].copy(
            kelasId = input.kelasId,
            pertemuanKe = input.pertemuanKe,
            judul = input.judul,
            deskripsi = input.deskripsi,
            tenggat = input.tenggat,
            tipe = input.tipe
        )
        tugasListFlow.value = updated
        return Result.success(Unit)
    }
}

class FakePengumpulanRepository : PengumpulanRepository {
    private val pelajarNames = listOf(
        "Nadia Putri", "Rizky Pratama", "Siti Aulia", "Andi Saputra",
        "Dewi Lestari", "Ahmad Fauzi", "Rina Marlina", "Budi Santoso",
        "Citra Kirana", "Dedi Kurniawan", "Eka Putri", "Fajar Hidayat",
        "Gita Gutawa", "Hadi Sucipto", "Indah Permata", "Joko Widodo",
        "Kartika Sari", "Lukman Hakim", "Maya Estianty", "Novan Pratama",
        "Olivia Zalianty", "Putri Titian", "Qomaruddin", "Rian D'Masiv", "Sinta Bella"
    )

    private val allPelajar = pelajarNames.mapIndexed { index, name ->
        PelajarKelas(
            uid = "p_$index",
            nama = name,
            nim = "105220${String.format(Locale.getDefault(), "%02d", index + 1)}",
            fotoUrl = ""
        )
    }

    private val _pengumpulanFlow = MutableStateFlow(
        buildList {
            add(
                Pengumpulan(
                    id = "peng_t3",
                    tugasId = "t3",
                    pelajarId = "pelajar_me",
                    namaPelajar = "Andi Pratama",
                    waktuKumpul = System.currentTimeMillis() - 86400000L * 2,
                    namaFile = "Laporan_Basis_Data.pdf",
                    tipeFile = "application/pdf",
                    ukuranByte = 2400000L,
                    url = "",
                    jawabanText = "Berikut laporan basis data.",
                    nilai = 85
                )
            )
            allPelajar.take(18).forEachIndexed { index, p ->
                add(
                    Pengumpulan(
                        id = "peng_$index",
                        tugasId = "",
                        pelajarId = p.uid,
                        namaPelajar = p.nama,
                        fotoUrl = p.fotoUrl,
                        waktuKumpul = System.currentTimeMillis() - index * 3600000L,
                        namaFile = "Tugas_${p.nama.replace(" ", "_")}.pdf",
                        tipeFile = "application/pdf",
                        ukuranByte = 2100000L,
                        url = "",
                        jawabanText = "Berikut hasil pengerjaan tugas dari ${p.nama}.",
                        nilai = if (index < 5) 80 + index * 2 else null
                    )
                )
            }
        }
    )

    override suspend fun kumpulkanTugas(tugasId: String, pelajarId: String, jawabanText: String, lampiran: FileLampiranInput?): Result<String> {
        if (pelajarId.isBlank()) {
            return Result.failure(Exception("Pelajar tidak teridentifikasi"))
        }
        val id = "peng_${System.currentTimeMillis()}"
        val p = Pengumpulan(
            id = id,
            tugasId = tugasId,
            pelajarId = pelajarId,
            namaPelajar = "Andi Pratama",
            waktuKumpul = System.currentTimeMillis(),
            namaFile = lampiran?.nama ?: "",
            tipeFile = lampiran?.tipeFile ?: "",
            ukuranByte = lampiran?.ukuranByte ?: 0L,
            url = lampiran?.uriString ?: "",
            jawabanText = jawabanText
        )
        _pengumpulanFlow.value = _pengumpulanFlow.value + p
        return Result.success(id)
    }

    override fun getPengumpulanPelajar(pelajarId: String): Flow<List<Pengumpulan>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        return _pengumpulanFlow.map { list -> list.filter { it.pelajarId == pelajarId } }
    }

    override fun pengumpulanById(id: String): Flow<Pengumpulan?> {
        return _pengumpulanFlow.map { list -> list.find { it.id == id } }
    }

    override suspend fun nilaiPengumpulan(pengumpulanId: String, nilai: Int, catatan: String): Result<Unit> {
        if (nilai !in 0..100) return Result.failure(Exception("Nilai harus antara 0 sampai 100"))
        val updated = _pengumpulanFlow.value.map {
            if (it.id == pengumpulanId) it.copy(nilai = nilai, catatanPengajar = catatan) else it
        }
        _pengumpulanFlow.value = updated
        return Result.success(Unit)
    }

    override fun statusPengumpulan(tugasId: String, query: String, filterStatus: String): Flow<DaftarPengumpulan> {
        return _pengumpulanFlow.map { all ->
            val sudahList = all.filter { it.tugasId.isEmpty() || it.tugasId == tugasId }
            val sudahIds = sudahList.map { it.pelajarId }.toSet()
            val belumFiltered = allPelajar.filter { !sudahIds.contains(it.uid) }

            var filteredSudah = sudahList
            var filteredBelum = belumFiltered

            if (query.isNotBlank()) {
                filteredSudah = filteredSudah.filter { it.namaPelajar.contains(query, ignoreCase = true) }
                filteredBelum = filteredBelum.filter { it.nama.contains(query, ignoreCase = true) }
            }

            val finalSudah = if (filterStatus.equals("BELUM", ignoreCase = true)) emptyList() else filteredSudah
            val finalBelum = if (filterStatus.equals("SUDAH", ignoreCase = true)) emptyList() else filteredBelum

            DaftarPengumpulan(
                sudahMengumpulkan = finalSudah,
                belumMengumpulkan = finalBelum,
                totalSudah = sudahList.size,
                totalBelum = belumFiltered.size
            )
        }
    }
}

class FakePengajarStatistikRepository : PengajarStatistikRepository {
    override fun getStatistik(): Flow<PengajarStatistikBeranda> = flowOf(
        PengajarStatistikBeranda(
            kelasDiampu = 4,
            tugasAktif = 12,
            perluDinilai = 3,
            totalPelajar = 86
        )
    )
}


class FakeKuisRepository(
    private val kelasRepo: KelasRepository = FakePengajarKelasRepository()
) : KuisRepository {
    companion object {
        val kuisList = mutableListOf(
            Kuis(
                id = "k1",
                kelasId = "1",
                pertemuanKe = 2,
                judul = "Sistem Cerdas",
                instruksi = "Kerjakan soal pilihan ganda berikut dengan teliti.",
                durasiMenit = 20,
                nilaiMinimal = 70,
                jumlahSoal = 10,
                status = "dipublikasikan",
                createdAt = System.currentTimeMillis() - 86400000L * 2,
                tenggat = System.currentTimeMillis() + 86400000L * 3,
                soal = listOf(
                    Soal("s1", "k1", 1, "Manakah yang merupakan Layout dasar di Android?", listOf(OpsiSoal("A", "LinearLayout"), OpsiSoal("B", "CardView"), OpsiSoal("C", "TextView"), OpsiSoal("D", "ImageView")), "A"),
                    Soal("s2", "k1", 2, "Komponen utama untuk menampilkan list reaktif adalah?", listOf(OpsiSoal("A", "ListView"), OpsiSoal("B", "RecyclerView"), OpsiSoal("C", "ScrollView"), OpsiSoal("D", "GridView")), "B"),
                    Soal("s3", "k1", 3, "Arsitektur yang direkomendasikan Google untuk aplikasi Android adalah?", listOf(OpsiSoal("A", "MVC"), OpsiSoal("B", "MVP"), OpsiSoal("C", "MVVM"), OpsiSoal("D", "MVI")), "C"),
                    Soal("s4", "k1", 4, "Bahasa pemrograman utama yang didukung Google untuk Android adalah?", listOf(OpsiSoal("A", "Java"), OpsiSoal("B", "Kotlin"), OpsiSoal("C", "Python"), OpsiSoal("D", "C++")), "B"),
                    Soal("s5", "k1", 5, "Fungsi untuk memulai Activity baru di Android adalah?", listOf(OpsiSoal("A", "startService"), OpsiSoal("B", "startActivity"), OpsiSoal("C", "runActivity"), OpsiSoal("D", "initActivity")), "B")
                )
            ),
            Kuis(
                id = "k3",
                kelasId = "3",
                pertemuanKe = 1,
                judul = "Kuis Basis Data",
                instruksi = "Kerjakan soal pilihan ganda berikut dengan teliti.",
                durasiMenit = 20,
                nilaiMinimal = 70,
                jumlahSoal = 3,
                status = "dipublikasikan",
                createdAt = System.currentTimeMillis() - 86400000L,
                tenggat = System.currentTimeMillis() + 86400000L * 5,
                soal = listOf(
                    Soal("kb1", "k3", 1, "Perintah SQL untuk mengambil data adalah?", listOf(OpsiSoal("A", "INSERT"), OpsiSoal("B", "SELECT"), OpsiSoal("C", "DELETE"), OpsiSoal("D", "UPDATE")), "B"),
                    Soal("kb2", "k3", 2, "Kunci utama (primary key) berfungsi untuk?", listOf(OpsiSoal("A", "Membuat tabel"), OpsiSoal("B", "Mengidentifikasi baris secara unik"), OpsiSoal("C", "Menghapus data"), OpsiSoal("D", "Mengubah skema")), "B"),
                    Soal("kb3", "k3", 3, "Normalisasi bertujuan untuk?", listOf(OpsiSoal("A", "Mempercepat query"), OpsiSoal("B", "Mengurangi redundansi data"), OpsiSoal("C", "Menambah tabel"), OpsiSoal("D", "Menghapus indeks")), "B")
                )
            ),
            Kuis(
                id = "k2",
                kelasId = "1",
                pertemuanKe = 3,
                judul = "Layout & View Android",
                instruksi = "Kerjakan soal pilihan ganda berikut dengan teliti.",
                durasiMenit = 20,
                nilaiMinimal = 70,
                jumlahSoal = 3,
                status = "dipublikasikan",
                createdAt = System.currentTimeMillis() - 86400000L,
                jadwalMulai = System.currentTimeMillis() - 86400000L,
                jadwalSelesai = System.currentTimeMillis() + 86400000L * 5,
                tenggat = System.currentTimeMillis() + 86400000L * 5,
                soal = listOf(
                    Soal("ks1", "k2", 1, "Widget untuk menampung data dalam daftar yang dapat di-scroll adalah?", listOf(OpsiSoal("A", "TextView"), OpsiSoal("B", "RecyclerView"), OpsiSoal("C", "Button"), OpsiSoal("D", "ImageView")), "B"),
                    Soal("ks2", "k2", 2, "Atribut untuk mengatur jarak antar komponen dalam LinearLayout vertikal adalah?", listOf(OpsiSoal("A", "layout_weight"), OpsiSoal("B", "gravity"), OpsiSoal("C", "padding"), OpsiSoal("D", "marginTop")), "D"),
                    Soal("ks3", "k2", 3, "File layout XML sebaiknya dipisahkan dari logika Kotlin agar?", listOf(OpsiSoal("A", "Lebih mudah dirawat"), OpsiSoal("B", "Aplikasi lebih lambat"), OpsiSoal("C", "Tidak bisa di-preview"), OpsiSoal("D", "Memori lebih boros")), "A")
                )
            )
        )
    }

    override fun kuisPerKelas(kelasId: String): Flow<List<Kuis>> = flowOf(kuisList.filter { it.kelasId == kelasId || kelasId == "1" })
    override fun kuisById(id: String): Flow<Kuis?> = flowOf(kuisList.find { it.id == id })
    override fun kuisMendatang(pelajarId: String): Flow<List<Kuis>> {
        if (pelajarId.isBlank()) {
            return flowOf(emptyList())
        }
        return kelasRepo.getKelasDiikuti("", pelajarId).map { kelasList ->
            val followedKelasIds = kelasList.map { it.id }
            val now = System.currentTimeMillis()
            kuisList.filter { 
                it.status == "dipublikasikan" && 
                it.tenggat > now && 
                followedKelasIds.contains(it.kelasId)
            }.sortedBy { it.tenggat }
        }
    }
    override suspend fun simpanKuis(input: InputKuis, status: String): Result<String> {
        val id = "kuis_${System.currentTimeMillis()}"
        kuisList.add(
            Kuis(
                id = id,
                kelasId = input.kelasId,
                pertemuanKe = input.pertemuanKe,
                judul = input.judul,
                instruksi = input.instruksi,
                durasiMenit = input.durasiMenit,
                nilaiMinimal = input.nilaiMinimal,
                jumlahSoal = input.soal.size.coerceAtLeast(input.jumlahSoal),
                status = status,
                createdAt = System.currentTimeMillis(),
                jadwalMulai = input.jadwalMulai,
                jadwalSelesai = input.jadwalSelesai,
                tenggat = input.jadwalSelesai,
                soal = input.soal.mapIndexed { idx, s ->
                    s.copy(id = "soal_${System.currentTimeMillis()}_$idx", kuisId = id, nomor = idx + 1)
                }
            )
        )
        return Result.success(id)
    }
}

class FakeHasilKuisRepository : HasilKuisRepository {
    companion object {
        val hasilFinalList = mutableListOf<HasilKuis>()
        val progresList = mutableListOf<HasilKuis>()
    }

    override fun hasilPerKuis(kuisId: String, query: String): Flow<List<HasilKuis>> = flowOf(hasilFinalList.filter { it.kuisId == kuisId })
    override fun hasilById(id: String): Flow<HasilKuis?> = flowOf(hasilFinalList.find { it.id == id })
    override fun soalPerKuis(kuisId: String): Flow<List<Soal>> {
        val kuis = FakeKuisRepository.kuisList.find { it.id == kuisId }
        val list = kuis?.soal ?: emptyList()
        return flowOf(list.sortedBy { it.nomor })
    }

    override suspend fun simpanHasilKuis(hasil: HasilKuis): Result<String> {
        if (hasil.pelajarId.isBlank()) {
            return Result.failure(Exception("Pelajar tidak teridentifikasi"))
        }
        val id = "hasil_${System.currentTimeMillis()}"
        val finalHasil = hasil.copy(id = id)
        hasilFinalList.add(finalHasil)
        progresList.removeAll { it.kuisId == finalHasil.kuisId && it.pelajarId == finalHasil.pelajarId }
        return Result.success(id)
    }

    override fun hasilUntukPelajar(kuisId: String, pelajarId: String): Flow<HasilKuis?> =
        flowOf(hasilFinalList.firstOrNull { it.kuisId == kuisId && (pelajarId.isBlank() || it.pelajarId == pelajarId) })

    override fun progresUntukPelajar(kuisId: String, pelajarId: String): Flow<List<JawabanSoal>> =
        flowOf(progresList.firstOrNull { it.kuisId == kuisId && (pelajarId.isBlank() || it.pelajarId == pelajarId) }?.jawaban ?: emptyList())

    override suspend fun simpanProgresKuis(hasil: HasilKuis): Result<String> {
        if (hasil.pelajarId.isBlank()) {
            return Result.failure(Exception("Pelajar tidak teridentifikasi"))
        }
        val idx = progresList.indexOfFirst { it.kuisId == hasil.kuisId && it.pelajarId == hasil.pelajarId }
        if (idx >= 0) progresList[idx] = hasil else progresList.add(hasil)
        return Result.success("progres_${hasil.kuisId}_${hasil.pelajarId}")
    }
}

class FakeDiskusiRepository : DiskusiRepository {
    private val _pesanFlow = MutableStateFlow(
        mutableListOf(
            PesanDiskusi("p1", "1", "teacher_budi", "Budi Santoso", "Bagaimana cara kerja algoritma BFS? Saya masih bingung dengan cara kerjanya.", System.currentTimeMillis() - 600000L, false),
            PesanDiskusi("p2", "1", "pelajar_me", "Andi Pratama", "Algoritma BFS (Breadth First Search) bekerja dengan menjelajahi simpul secara level atau per tingkat.", System.currentTimeMillis() - 400000L, false),
            PesanDiskusi("p3", "1", "user_siti", "Siti Aminah", "Apakah bisa diberikan contoh kode sederhana?", System.currentTimeMillis() - 200000L, false),
            PesanDiskusi("p4", "1", "teacher_budi", "Budi Santoso", "Tentu! Berikut contoh kode sederhana dalam Python:\n\nfrom collections import deque\ndef bfs(graph, start):\n    visited = set()\n    queue = deque([start])", System.currentTimeMillis() - 100000L, true)
        )
    )

    override fun pesanPerKelas(kelasId: String): Flow<List<PesanDiskusi>> {
        return _pesanFlow.map { list -> list.filter { it.kelasId == kelasId || it.kelasId == "1" } }
    }

    override suspend fun kirimPesan(kelasId: String, pengirimId: String, namaPengirim: String, teks: String): Result<String> {
        if (teks.trim().isBlank()) {
            return Result.failure(Exception("Pesan tidak boleh kosong"))
        }
        val id = "pesan_${System.currentTimeMillis()}"
        val pesan = PesanDiskusi(
            id = id,
            kelasId = if (kelasId.isBlank()) "1" else kelasId,
            pengirimId = if (pengirimId.isBlank()) "pelajar_me" else pengirimId,
            namaPengirim = if (namaPengirim.isBlank()) "Andi Pratama" else namaPengirim,
            teks = teks,
            waktu = System.currentTimeMillis(),
            isKode = false
        )
        val current = _pesanFlow.value.toMutableList()
        current.add(pesan)
        _pesanFlow.value = current
        return Result.success(id)
    }
}

class FakeChatAiRepository : ChatAiRepository {
    private val _pesanFlow = MutableStateFlow(
        mutableListOf(
            PesanChatAi("ai_1", "Halo! Aku TemanStudi. Materi apa yang ingin kamu pelajari hari ini?", false, System.currentTimeMillis() - 60000L)
        )
    )

    override fun pesanSesi(): Flow<List<PesanChatAi>> = _pesanFlow

    override suspend fun kirimPesanAi(teks: String): Result<String> {
        if (teks.trim().isBlank()) {
            return Result.failure(Exception("Pesan tidak boleh kosong"))
        }
        val userMsgId = "user_${System.currentTimeMillis()}"
        val userMsg = PesanChatAi(userMsgId, teks, true, System.currentTimeMillis())

        val currentList = _pesanFlow.value.toMutableList()
        currentList.add(userMsg)
        _pesanFlow.value = currentList

        val botMsgId = "bot_${System.currentTimeMillis() + 1}"
        val botMsgTeks = if (AiGuardrail.isAllowed(teks.lowercase(Locale.ROOT))) {
            "Maaf, aku belum bisa menjawab pertanyaan ini sekarang. Fitur AI Assistant akan segera hadir!"
        } else {
            AiGuardrail.rejectionMessage()
        }
        val botMsg = PesanChatAi(
            botMsgId,
            botMsgTeks,
            false,
            System.currentTimeMillis() + 500L
        )
        currentList.add(botMsg)
        _pesanFlow.value = currentList

        return Result.success(userMsgId)
    }
}

class FakePengajarNotifikasiRepository : PengajarNotifikasiRepository {
    private val _notifikasiFlow = MutableStateFlow(
        listOf(
            NotifikasiPengajar("1", "Tugas Baru: UI Login", "Tugas 'Membuat UI Login Android' telah dipublikasikan.", TipeNotifikasiPengajar.TUGAS_BARU, false, System.currentTimeMillis() - 3600000L, "t1"),
            NotifikasiPengajar("2", "Nilai Keluar: Basis Data", "Hasil kuis 'Basis Data' sudah keluar.", TipeNotifikasiPengajar.NILAI_DIBUTUHKAN, false, System.currentTimeMillis() - 7200000L, "k3", "3"),
            NotifikasiPengajar("3", "Pengumpulan Baru", "Siswa mengumpulkan tugas kemarin.", TipeNotifikasiPengajar.TUGAS_BARU, true, System.currentTimeMillis() - 26 * 3600000L, "t2"),
            NotifikasiPengajar("4", "Pengumuman Institusi", "Pengumuman lama untuk pemeriksaan grup tanggal.", TipeNotifikasiPengajar.PENGUMUMAN_KELAS, true, System.currentTimeMillis() - 4 * 24 * 3600000L, "pengumuman_1", "3"),
            NotifikasiPengajar("5", "Materi Baru: Normalisasi Tabel", "Materi 'Normalisasi Tabel' telah ditambahkan.", TipeNotifikasiPengajar.MATERI_BARU, false, System.currentTimeMillis() - 30 * 60000L, "m3", "3")
        )
    )
    override fun getUnreadCount(): Flow<Int> = _notifikasiFlow.map { list -> list.count { !it.sudahDibaca } }
    override fun getNotifikasi(pengajarId: String): Flow<List<NotifikasiPengajar>> = _notifikasiFlow
    override suspend fun tandaiDibaca(id: String): Result<Unit> {
        _notifikasiFlow.value = _notifikasiFlow.value.map {
            if (it.id == id) it.copy(sudahDibaca = true) else it
        }
        return Result.success(Unit)
    }
    override suspend fun tandaiSemuaDibaca(pengajarId: String): Result<Unit> {
        _notifikasiFlow.value = _notifikasiFlow.value.map { it.copy(sudahDibaca = true) }
        return Result.success(Unit)
    }
}
