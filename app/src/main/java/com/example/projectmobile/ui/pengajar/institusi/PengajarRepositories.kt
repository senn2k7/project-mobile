package com.example.projectmobile.ui.pengajar.institusi

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.example.projectmobile.FirebaseAuthManager
import com.google.firebase.Timestamp
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

typealias KelasRepository = PengajarKelasRepository

interface PengajarProfilRepository {
    fun getProfil(): Flow<PengajarProfilGuru?>
}

interface ProfilPelajarRepository {
    fun getProfilPelajar(): Flow<ProfilPelajar?>
    suspend fun updateProfil(input: InputProfilPelajar): Result<Unit>
}

interface PengajarKelasRepository {
    fun getKelasList(searchQuery: String = "", filterInstitusi: Boolean = false, semester: String = "", guruId: String = ""): Flow<List<PengajarKelas>>
    fun getKelasDiikuti(searchQuery: String = "", pelajarId: String = ""): Flow<List<PengajarKelas>>
    fun kelasById(id: String): Flow<Kelas?>
    suspend fun tambahPertemuan(kelasId: String, mulaiMillis: Long, selesaiMillis: Long): Result<Int>

    /** Update sebagian field pertemuan ke-`ke`; parameter null berarti field lama dipertahankan. */
    suspend fun updatePertemuan(
        kelasId: String,
        ke: Int,
        topik: String? = null,
        lampiranNama: String? = null,
        lampiranUrl: String? = null,
        sudahPresensi: Boolean? = null
    ): Result<Unit>
}

interface MateriRepository {
    fun materiPerKelas(kelasId: String): Flow<List<Materi>>
    fun materiById(kelasId: String, materiId: String): Flow<Materi?>
    suspend fun buatMateri(input: InputMateri): Result<String>
}

interface TugasRepository {
    fun tugasPerKelas(kelasId: String, filter: String = "SEMUA"): Flow<List<Tugas>>
    fun tugasById(id: String): Flow<Tugas?>
    fun lampiran(tugasId: String): Flow<List<LampiranTugas>>
    suspend fun buatTugas(input: InputTugas): Result<String>
    suspend fun updateTugas(tugasId: String, input: InputTugas): Result<Unit>
    fun tugasMendatang(pelajarId: String = ""): Flow<List<Tugas>>
    fun tugasUntukPelajar(pelajarId: String = ""): Flow<List<Tugas>>
}

interface KuisRepository {
    fun kuisPerKelas(kelasId: String): Flow<List<Kuis>>
    fun kuisById(id: String): Flow<Kuis?>
    suspend fun simpanKuis(input: InputKuis, status: String): Result<String>
    fun kuisMendatang(pelajarId: String = ""): Flow<List<Kuis>>
}

interface HasilKuisRepository {
    fun hasilPerKuis(kuisId: String, query: String = ""): Flow<List<HasilKuis>>
    fun hasilById(id: String): Flow<HasilKuis?>
    fun soalPerKuis(kuisId: String): Flow<List<Soal>>
    suspend fun simpanHasilKuis(hasil: HasilKuis): Result<String>
    fun hasilUntukPelajar(kuisId: String, pelajarId: String = ""): Flow<HasilKuis?>
    fun progresUntukPelajar(kuisId: String, pelajarId: String = ""): Flow<List<JawabanSoal>>
    suspend fun simpanProgresKuis(hasil: HasilKuis): Result<String>
}

interface PengumpulanRepository {
    fun statusPengumpulan(tugasId: String, query: String = "", filterStatus: String = "SEMUA"): Flow<DaftarPengumpulan>
    suspend fun kumpulkanTugas(tugasId: String, pelajarId: String, jawabanText: String, lampiran: FileLampiranInput?): Result<String>
    fun getPengumpulanPelajar(pelajarId: String = ""): Flow<List<Pengumpulan>>
    fun pengumpulanById(id: String): Flow<Pengumpulan?>
    suspend fun nilaiPengumpulan(pengumpulanId: String, nilai: Int, catatan: String): Result<Unit>
}

interface PengajarStatistikRepository {
    fun getStatistik(): Flow<PengajarStatistikBeranda>
}

interface DiskusiRepository {
    fun pesanPerKelas(kelasId: String): Flow<List<PesanDiskusi>>
    suspend fun kirimPesan(kelasId: String, pengirimId: String, namaPengirim: String, teks: String): Result<String>
}

interface ChatAiRepository {
    fun pesanSesi(): Flow<List<PesanChatAi>>
    suspend fun kirimPesanAi(teks: String): Result<String>
}

class FirestorePengajarProfilRepository : PengajarProfilRepository {
    override fun getProfil(): Flow<PengajarProfilGuru?> = callbackFlow {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val db = FirebaseFirestore.getInstance()
        val docRef = db.collection("pengajar_institusi").document(uid)

        fun toProfil(data: Map<String, Any?>): PengajarProfilGuru = PengajarProfilGuru(
            uid = uid,
            nama = data["nama"]?.toString() ?: "",
            gelar = data["gelar"]?.toString() ?: "",
            fotoUrl = data["foto_url"]?.toString() ?: data["fotoUrl"]?.toString() ?: "",
            institusiId = data["institusi_id"]?.toString() ?: data["institusiId"]?.toString() ?: "",
        )

        // Initial value, lalu realtime via listener (listeners ditutup di close)
        docRef.get().addOnSuccessListener { snapshot ->
            if (snapshot != null && snapshot.exists()) {
                trySend(toProfil(snapshot.data as? Map<String, Any> ?: emptyMap()))
            }
        }

        val registration = docRef.addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                trySend(toProfil(snapshot.data as? Map<String, Any> ?: emptyMap()))
            }
        }
        awaitClose { registration.remove() }
    }
}

class EmptyPengajarProfilRepository : PengajarProfilRepository {
    override fun getProfil(): Flow<PengajarProfilGuru?> = flowOf(null)
}

class EmptyProfilPelajarRepository : ProfilPelajarRepository {
    override fun getProfilPelajar(): Flow<ProfilPelajar?> = flowOf(null)
    override suspend fun updateProfil(input: InputProfilPelajar): Result<Unit> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyPengajarKelasRepository : PengajarKelasRepository {
    override fun getKelasList(searchQuery: String, filterInstitusi: Boolean, semester: String, guruId: String): Flow<List<PengajarKelas>> = flowOf(emptyList())
    override fun getKelasDiikuti(searchQuery: String, pelajarId: String): Flow<List<PengajarKelas>> = flowOf(emptyList())
    override fun kelasById(id: String): Flow<Kelas?> = flowOf(null)
    override suspend fun tambahPertemuan(kelasId: String, mulaiMillis: Long, selesaiMillis: Long): Result<Int> = Result.failure(Exception("Belum terhubung ke database"))
    override suspend fun updatePertemuan(kelasId: String, ke: Int, topik: String?, lampiranNama: String?, lampiranUrl: String?, sudahPresensi: Boolean?): Result<Unit> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyMateriRepository : MateriRepository {
    override fun materiPerKelas(kelasId: String): Flow<List<Materi>> = flowOf(emptyList())
    override fun materiById(kelasId: String, materiId: String): Flow<Materi?> = flowOf(null)
    override suspend fun buatMateri(input: InputMateri): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyTugasRepository : TugasRepository {
    override fun tugasPerKelas(kelasId: String, filter: String): Flow<List<Tugas>> = flowOf(emptyList())
    override fun tugasById(id: String): Flow<Tugas?> = flowOf(null)
    override fun lampiran(tugasId: String): Flow<List<LampiranTugas>> = flowOf(emptyList())
    override suspend fun buatTugas(input: InputTugas): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
    override suspend fun updateTugas(tugasId: String, input: InputTugas): Result<Unit> = Result.failure(Exception("Belum terhubung ke database"))
    override fun tugasMendatang(pelajarId: String): Flow<List<Tugas>> = flowOf(emptyList())
    override fun tugasUntukPelajar(pelajarId: String): Flow<List<Tugas>> = flowOf(emptyList())
}

class EmptyKuisRepository : KuisRepository {
    override fun kuisPerKelas(kelasId: String): Flow<List<Kuis>> = flowOf(emptyList())
    override fun kuisById(id: String): Flow<Kuis?> = flowOf(null)
    override suspend fun simpanKuis(input: InputKuis, status: String): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
    override fun kuisMendatang(pelajarId: String): Flow<List<Kuis>> = flowOf(emptyList())
}

class EmptyHasilKuisRepository : HasilKuisRepository {
    override fun hasilPerKuis(kuisId: String, query: String): Flow<List<HasilKuis>> = flowOf(emptyList())
    override fun hasilById(id: String): Flow<HasilKuis?> = flowOf(null)
    override fun soalPerKuis(kuisId: String): Flow<List<Soal>> = flowOf(emptyList())
    override suspend fun simpanHasilKuis(hasil: HasilKuis): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
    override fun hasilUntukPelajar(kuisId: String, pelajarId: String): Flow<HasilKuis?> = flowOf(null)
    override fun progresUntukPelajar(kuisId: String, pelajarId: String): Flow<List<JawabanSoal>> = flowOf(emptyList())
    override suspend fun simpanProgresKuis(hasil: HasilKuis): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyPengumpulanRepository : PengumpulanRepository {
    override fun statusPengumpulan(tugasId: String, query: String, filterStatus: String): Flow<DaftarPengumpulan> = flowOf(DaftarPengumpulan())
    override suspend fun kumpulkanTugas(tugasId: String, pelajarId: String, jawabanText: String, lampiran: FileLampiranInput?): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
    override fun getPengumpulanPelajar(pelajarId: String): Flow<List<Pengumpulan>> = flowOf(emptyList())
    override fun pengumpulanById(id: String): Flow<Pengumpulan?> = flowOf(null)
    override suspend fun nilaiPengumpulan(pengumpulanId: String, nilai: Int, catatan: String): Result<Unit> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyPengajarStatistikRepository : PengajarStatistikRepository {
    override fun getStatistik(): Flow<PengajarStatistikBeranda> = flowOf(PengajarStatistikBeranda())
}

class EmptyDiskusiRepository : DiskusiRepository {
    override fun pesanPerKelas(kelasId: String): Flow<List<PesanDiskusi>> = flowOf(emptyList())
    override suspend fun kirimPesan(kelasId: String, pengirimId: String, namaPengirim: String, teks: String): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
}

class EmptyChatAiRepository : ChatAiRepository {
    override fun pesanSesi(): Flow<List<PesanChatAi>> = flowOf(emptyList())
    override suspend fun kirimPesanAi(teks: String): Result<String> = Result.failure(Exception("Belum terhubung ke database"))
}

class FirestoreTugasRepository : TugasRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun mapTugas(doc: DocumentSnapshot, kelasIdFallback: String): Tugas {
        val data = doc.data ?: return Tugas(id = doc.id, kelasId = kelasIdFallback)
        val createdAt = when (val raw = data["createdAt"]) {
            is Timestamp -> raw.toDate().time
            is Number -> raw.toLong()
            else -> 0L
        }
        return Tugas(
            id = doc.id,
            kelasId = data["classCode"]?.toString() ?: kelasIdFallback,
            judul = data["title"]?.toString() ?: "",
            deskripsi = data["instructions"]?.toString() ?: "",
            pertemuanKe = (data["meeting"] as? Number)?.toInt() ?: 1,
            ikon = "ic_assignment_check",
            tipe = data["tipe"]?.toString() ?: "individu",
            tenggat = (data["deadlineMillis"] as? Number)?.toLong() ?: 0L,
            totalPelajar = 0,
            jumlahMengumpulkan = 0,
            status = data["status"]?.toString() ?: "dipublikasikan",
            createdAt = createdAt
        )
    }

    private fun daftar(snapshot: QuerySnapshot?, kelasId: String): List<Tugas> =
        snapshot?.documents?.mapNotNull { mapTugas(it, kelasId) } ?: emptyList()

    private fun filtrer(list: List<Tugas>, filter: String): List<Tugas> {
        return when (filter) {
            "SEMUA" -> list
            "BERLANGSUNG" -> list.filter { TaskStatusUtils.hitungStatus(it.tenggat) == "Berlangsung" }
            "SELESAI" -> list.filter { TaskStatusUtils.hitungStatus(it.tenggat) == "Selesai" }
            else -> list
        }
    }

    override fun tugasPerKelas(kelasId: String, filter: String): Flow<List<Tugas>> = callbackFlow {
        val ref = db.collection("kelas_institusi").document(kelasId).collection("tugas")

        ref.get().addOnSuccessListener { snapshot ->
            trySend(filtrer(daftar(snapshot, kelasId), filter))
        }

        val registration = ref.addSnapshotListener { snapshot, _ ->
            trySend(filtrer(daftar(snapshot, kelasId), filter))
        }
        awaitClose { registration.remove() }
    }

    override fun tugasById(id: String): Flow<Tugas?> = callbackFlow {
        val ref = db.collectionGroup("tugas").whereEqualTo(com.google.firebase.firestore.FieldPath.documentId(), id)

        ref.get().addOnSuccessListener { snapshot ->
            val doc = snapshot.documents.firstOrNull()
            if (doc != null) {
                val data = doc.data
                val kelasId = data?.get("classCode")?.toString() ?: ""
                trySend(mapTugas(doc, kelasId))
            } else {
                trySend(null)
            }
        }

        val registration = ref.addSnapshotListener { snapshot, _ ->
            val doc = snapshot?.documents?.firstOrNull()
            if (doc != null) {
                val kelasId = doc.data?.get("classCode")?.toString() ?: ""
                trySend(mapTugas(doc, kelasId))
            } else {
                trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    override fun lampiran(tugasId: String): Flow<List<LampiranTugas>> = callbackFlow {
        val docRef = db.collectionGroup("tugas").whereEqualTo(com.google.firebase.firestore.FieldPath.documentId(), tugasId)

        docRef.get().addOnSuccessListener { snapshot ->
            val doc = snapshot.documents.firstOrNull()
            val nama = doc?.get("attachmentName")?.toString().orEmpty()
            if (nama.isNotEmpty()) {
                trySend(listOf(LampiranTugas(id = tugasId, tugasId = tugasId, nama = nama)))
            } else {
                trySend(emptyList())
            }
        }

        val registration = docRef.addSnapshotListener { snapshot, _ ->
            val doc = snapshot?.documents?.firstOrNull()
            val nama = doc?.get("attachmentName")?.toString().orEmpty()
            if (nama.isNotEmpty()) {
                trySend(listOf(LampiranTugas(id = tugasId, tugasId = tugasId, nama = nama)))
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { registration.remove() }
    }

    override suspend fun buatTugas(input: InputTugas): Result<String> = suspendCancellableCoroutine { c ->
        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("kelas_institusi").document(input.kelasId).collection("tugas").document()

        val payload = mapOf(
            "title" to input.judul,
            "instructions" to input.deskripsi,
            "meeting" to input.pertemuanKe,
            "tipe" to input.tipe,
            "deadlineMillis" to input.tenggat,
            "classCode" to input.kelasId,
            "ownerUid" to (FirebaseAuthManager.currentUser?.uid ?: ""),
            "createdAt" to FieldValue.serverTimestamp()
        )

        ref.set(payload).addOnSuccessListener {
            if (c.isActive) c.resume(Result.success(ref.id))
        }.addOnFailureListener { e ->
            if (c.isActive) c.resume(Result.failure(e))
        }
    }

    override suspend fun updateTugas(tugasId: String, input: InputTugas): Result<Unit> = suspendCancellableCoroutine { c ->
        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("kelas_institusi").document(input.kelasId).collection("tugas").document(tugasId)

        val payload = mapOf(
            "title" to input.judul,
            "instructions" to input.deskripsi,
            "meeting" to input.pertemuanKe,
            "tipe" to input.tipe,
            "deadlineMillis" to input.tenggat,
            "classCode" to input.kelasId
        )

        ref.set(payload, SetOptions.merge()).addOnSuccessListener {
            if (c.isActive) c.resume(Result.success(Unit))
        }.addOnFailureListener { e ->
            if (c.isActive) c.resume(Result.failure(e))
        }
    }

    override fun tugasMendatang(pelajarId: String): Flow<List<Tugas>> = flowOf(emptyList())
    override fun tugasUntukPelajar(pelajarId: String): Flow<List<Tugas>> = flowOf(emptyList())
}

object PengajarRepositoryProvider {
    private val fakeProfilRepo by lazy { FakePengajarProfilRepository() }
    private val fakeProfilPelajarRepo by lazy { FakeProfilPelajarRepository() }
    private val fakeKelasRepo by lazy { FakePengajarKelasRepository() }
    private val fakeMateriRepo by lazy { FakeMateriRepository() }
    private val fakeTugasRepo by lazy { FakeTugasRepository(fakeKelasRepo) }
    private val fakeKuisRepo by lazy { FakeKuisRepository(fakeKelasRepo) }
    private val fakeHasilKuisRepo by lazy { FakeHasilKuisRepository() }
    private val fakePengumpulanRepo by lazy { FakePengumpulanRepository() }
    private val fakeStatistikRepo by lazy { FakePengajarStatistikRepository() }
    private val fakeNotifikasiRepo by lazy { FakePengajarNotifikasiRepository() }
    private val fakeDiskusiRepo by lazy { FakeDiskusiRepository() }
    private val fakeChatAiRepo by lazy { FakeChatAiRepository() }
    private val fakeAktivitasPelajarRepo by lazy { FakeAktivitasPelajarRepository() }
    private val fakeNotifikasiPelajarRepo by lazy { FakePelajarNotifikasiRepository() }

    fun provideProfilRepo(): PengajarProfilRepository =
        if (PengajarRepoConfig.useFakeData) fakeProfilRepo
        else FirestorePengajarProfilRepository()

    fun provideProfilPelajarRepo(): ProfilPelajarRepository =
        if (PengajarRepoConfig.useFakeData) fakeProfilPelajarRepo else FirestoreProfilPelajarRepository()

    fun provideKelasRepo(): KelasRepository =
        if (PengajarRepoConfig.useFakeData) fakeKelasRepo else FirestorePengajarKelasRepository()

    fun provideMateriRepo(): MateriRepository =
        if (PengajarRepoConfig.useFakeData) fakeMateriRepo else EmptyMateriRepository()

    fun provideTugasRepo(): TugasRepository =
        if (PengajarRepoConfig.useFakeData) fakeTugasRepo else FirestoreTugasRepository()

    fun provideKuisRepo(): KuisRepository =
        if (PengajarRepoConfig.useFakeData) fakeKuisRepo else EmptyKuisRepository()

    fun provideHasilKuisRepo(): HasilKuisRepository =
        if (PengajarRepoConfig.useFakeData) fakeHasilKuisRepo else EmptyHasilKuisRepository()

    fun providePengumpulanRepo(): PengumpulanRepository =
        if (PengajarRepoConfig.useFakeData) fakePengumpulanRepo else EmptyPengumpulanRepository()

    fun provideDiskusiRepo(): DiskusiRepository =
        if (PengajarRepoConfig.useFakeData) fakeDiskusiRepo else EmptyDiskusiRepository()

    fun provideChatAiRepo(): ChatAiRepository =
        if (PengajarRepoConfig.useFakeData) fakeChatAiRepo else EmptyChatAiRepository()

    fun provideStatistikRepo(): PengajarStatistikRepository =
        if (PengajarRepoConfig.useFakeData) fakeStatistikRepo else FirestorePengajarStatistikRepository()

    fun provideNotifikasiRepo(): PengajarNotifikasiRepository =
        if (PengajarRepoConfig.useFakeData) fakeNotifikasiRepo else EmptyPengajarNotifikasiRepository()

    fun provideAktivitasPelajarRepo(): AktivitasPelajarRepository =
        if (PengajarRepoConfig.useFakeData) fakeAktivitasPelajarRepo else EmptyAktivitasPelajarRepository()

    fun provideNotifikasiPelajarRepo(): PelajarNotifikasiRepository =
        if (PengajarRepoConfig.useFakeData) fakeNotifikasiPelajarRepo else FirestorePelajarNotifikasiRepository()
}