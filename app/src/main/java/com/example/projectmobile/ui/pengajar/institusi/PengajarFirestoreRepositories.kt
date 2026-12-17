package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.FirebaseAuthManager
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Pembacaan kelas pengajar institusi langsung dari Firestore `kelas_institusi`
 * (dokumen dibuat oleh FirebaseManager.saveTeacherClass: code, name, description,
 * topic, category, level, capacity, participantCount, ownerUid, teacherName).
 * Realtime lewat addSnapshotListener; listener dilepas saat flow ditutup.
 */
class FirestorePengajarKelasRepository : PengajarKelasRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun mapKelas(doc: DocumentSnapshot): Kelas {
        val data = doc.data ?: emptyMap<String, Any>()
        fun str(vararg keys: String): String {
            for (k in keys) {
                val v = data[k]?.toString()
                if (!v.isNullOrBlank()) return v
            }
            return ""
        }
        fun parsePertemuanJadwal(): List<com.example.projectmobile.PertemuanJadwal> {
            return (data["pertemuanJadwal"] as? List<*>)?.mapNotNull { item ->
                (item as? Map<*, *>)?.let { map ->
                    val ke = (map["ke"] as? Number)?.toInt() ?: 0
                    val mulai = (map["mulai"] as? Number)?.toLong() ?: 0L
                    val selesai = (map["selesai"] as? Number)?.toLong() ?: 0L
                    val topik = map["topik"]?.toString().orEmpty()
                    val lampiranNama = map["lampiranNama"]?.toString().orEmpty()
                    val lampiranUrl = map["lampiranUrl"]?.toString().orEmpty()
                    val sudahPresensi = map["sudahPresensi"] as? Boolean ?: false
                    if (ke > 0 && mulai > 0 && selesai > mulai) {
                        com.example.projectmobile.PertemuanJadwal(
                            ke = ke,
                            mulai = mulai,
                            selesai = selesai,
                            topik = topik,
                            lampiranNama = lampiranNama,
                            lampiranUrl = lampiranUrl,
                            sudahPresensi = sudahPresensi
                        )
                    } else null
                }
            } ?: emptyList()
        }
        return Kelas(
            id = doc.id,
            namaMataKuliah = str("mataKulih", "topic", "name"),
            namaKelas = str("name"),
            kodeKelas = str("code").ifBlank { doc.id },
            jenisInstitusi = str("category"),
            semester = str("level"),
            jumlahPelajar = (data["participantCount"] as? Number)?.toInt() ?: 0,
            guruId = str("ownerUid"),
            deskripsi = str("description"),
            dosenPengampu = str("teacherName"),
            arsip = data["archived"] as? Boolean ?: false,
            jenjang = str("jenjang"),
            ruang = str("ruang"),
            prodi = str("prodi"),
            jumlahPertemuan = (data["jumlahPertemuan"] as? Number)?.toInt() ?: 0,
            pertemuan = (data["pertemuan"] as? List<*>)?.map { it.toString() } ?: emptyList(),
            pertemuanJadwal = parsePertemuanJadwal(),
            jadwalMulai = (data["jadwalMulai"] as? Number)?.toLong() ?: 0L,
            jadwalSelesai = (data["jadwalSelesai"] as? Number)?.toLong() ?: 0L
        )
    }

    private fun saring(
        list: List<Kelas>,
        searchQuery: String,
        filterInstitusi: Boolean,
        semester: String,
        guruId: String
    ): List<PengajarKelas> {
        var hasil = list
        if (guruId.isNotBlank()) hasil = hasil.filter { it.guruId == guruId }
        if (filterInstitusi) hasil = hasil.filter { it.jenisInstitusi.isNotBlank() }
        if (semester.isNotBlank() && semester != "Semester ▾") {
            hasil = hasil.filter { it.semester.equals(semester, ignoreCase = true) }
        }
        if (searchQuery.isNotBlank()) {
            hasil = hasil.filter {
                it.namaMataKuliah.contains(searchQuery, true) ||
                    it.namaKelas.contains(searchQuery, true) ||
                    it.kodeKelas.contains(searchQuery, true)
            }
        }
        return hasil.map {
            PengajarKelas(
                id = it.id,
                namaMataKuliah = it.namaMataKuliah,
                namaKelas = it.namaKelas,
                kodeKelas = it.kodeKelas,
                jenisInstitusi = it.jenisInstitusi,
                semester = it.semester,
                ikon = if (it.jenisInstitusi.contains("data", true)) "ic_database" else "ic_book",
                jumlahPelajar = it.jumlahPelajar,
                guruId = it.guruId,
                arsip = it.arsip,
                jenjang = it.jenjang,
                ruang = it.ruang,
                prodi = it.prodi,
                jadwalMulai = it.jadwalMulai,
                jadwalSelesai = it.jadwalSelesai
            )
        }
    }

    override fun getKelasList(
        searchQuery: String,
        filterInstitusi: Boolean,
        semester: String,
        guruId: String
    ): Flow<List<PengajarKelas>> = callbackFlow {
        val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
        val targetGuru = guruId.ifBlank { uid }
        if (targetGuru.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = db.collection("kelas_institusi")
            .whereEqualTo("ownerUid", targetGuru)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.map { mapKelas(it) } ?: emptyList()
                trySend(saring(list, searchQuery, filterInstitusi, semester, guruId))
            }
        awaitClose { registration.remove() }
    }

    private fun toPengajarKelas(doc: DocumentSnapshot, code: String): PengajarKelas {
        if (doc.reference.path.startsWith("kelas_institusi/")) {
            val k = mapKelas(doc)
            return PengajarKelas(
                id = doc.id,
                namaMataKuliah = k.namaMataKuliah,
                namaKelas = k.namaKelas,
                kodeKelas = k.kodeKelas,
                jenisInstitusi = k.jenisInstitusi,
                semester = k.semester,
                ikon = if (k.jenisInstitusi.contains("data", true)) "ic_database" else "ic_book",
                jumlahPelajar = k.jumlahPelajar,
                guruId = k.guruId,
                arsip = k.arsip,
                jenjang = k.jenjang,
                ruang = k.ruang,
                prodi = k.prodi,
                jadwalMulai = k.jadwalMulai,
                jadwalSelesai = k.jadwalSelesai
            )
        }
        val name = doc.getString("name").orEmpty()
        val topic = doc.getString("topic").orEmpty()
        return PengajarKelas(
            id = doc.id,
            namaMataKuliah = topic.ifBlank { name },
            namaKelas = name,
            kodeKelas = doc.getString("code").orEmpty().ifBlank { code },
            jenisInstitusi = "Mandiri",
            semester = "",
            ikon = "ic_book",
            jumlahPelajar = (doc.getLong("participantCount") ?: 0L).toInt(),
            guruId = doc.getString("ownerUid").orEmpty(),
            arsip = false
        )
    }

    override fun getKelasDiikuti(searchQuery: String, pelajarId: String): Flow<List<PengajarKelas>> = callbackFlow {
        val uid = pelajarId.ifBlank { FirebaseAuthManager.currentUser?.uid.orEmpty() }
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val membershipRef = db.collection("pelajar_mandiri").document(uid).collection("kelas_diikuti")
        val paths = listOf("kelas_institusi", "kelas_mandiri")
        val docsByCode = mutableMapOf<String, MutableMap<String, DocumentSnapshot>>()
        val listenersByCode = mutableMapOf<String, MutableList<ListenerRegistration>>()
        val firedByCode = mutableMapOf<String, Int>()
        var knownCodes = emptyList<String>()
        val kelasByCode = mutableMapOf<String, PengajarKelas>()

        fun refresh(code: String) {
            val docs = docsByCode[code]
            val doc = docs?.get("kelas_institusi/$code") ?: docs?.get("kelas_mandiri/$code")
            if (doc != null) kelasByCode[code] = toPengajarKelas(doc, code) else kelasByCode.remove(code)
        }

        fun emitIfResolved() {
            if (knownCodes.any { (firedByCode[it] ?: 0) < paths.size }) return
            val filtered = kelasByCode.values.filter { k ->
                searchQuery.isBlank() ||
                    k.namaMataKuliah.contains(searchQuery, true) ||
                    k.namaKelas.contains(searchQuery, true) ||
                    k.kodeKelas.contains(searchQuery, true)
            }
            trySend(filtered)
        }

        fun attach(code: String) {
            if (listenersByCode.containsKey(code)) return
            val regs = mutableListOf<ListenerRegistration>()
            for (path in paths) {
                val reg = db.collection(path).document(code).addSnapshotListener { snapshot, _ ->
                    firedByCode[code] = (firedByCode[code] ?: 0) + 1
                    if (snapshot != null) {
                        val docs = docsByCode.getOrPut(code) { mutableMapOf() }
                        if (snapshot.exists()) docs["$path/$code"] = snapshot else docs.remove("$path/$code")
                        refresh(code)
                    }
                    emitIfResolved()
                }
                regs.add(reg)
            }
            listenersByCode[code] = regs
        }

        val registration = membershipRef.addSnapshotListener { snapshot, _ ->
            val codes = (snapshot?.documents ?: emptyList())
                .map { it.getString("classCode") ?: it.id }
                .distinct()
            for (code in listenersByCode.keys - codes.toSet()) {
                listenersByCode[code]?.forEach { it.remove() }
                listenersByCode.remove(code)
                docsByCode.remove(code)
                firedByCode.remove(code)
                kelasByCode.remove(code)
            }
            knownCodes = codes
            for (code in codes) attach(code)
            emitIfResolved()
        }


        awaitClose {
            registration.remove()
            listenersByCode.values.forEach { list -> list.forEach { it.remove() } }
            listenersByCode.clear()
            docsByCode.clear()
            firedByCode.clear()
        }
    }

    override fun kelasById(id: String): Flow<Kelas?> = callbackFlow {
        if (id.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val paths = listOf("kelas_institusi", "kelas_mandiri")
        val docsByPath = mutableMapOf<String, DocumentSnapshot>()
        val livePath = mutableSetOf<String>()

        fun emitResolved() {
            val doc = docsByPath["kelas_institusi"] ?: docsByPath["kelas_mandiri"]
            trySend(if (doc != null && doc.exists()) mapKelas(doc) else null)
        }

        val regs = mutableListOf<ListenerRegistration>()
        for (path in paths) {
            val reg = db.collection(path).document(id).addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    docsByPath[path] = snapshot
                    livePath.add(path)
                    emitResolved()
                }
            }
            regs.add(reg)
        }
        awaitClose { regs.forEach { it.remove() } }
    }

    override suspend fun tambahPertemuan(kelasId: String, mulaiMillis: Long, selesaiMillis: Long): Result<Int> =
        suspendCancellableCoroutine { c ->
            if (kelasId.isBlank()) {
                if (c.isActive) c.resume(Result.failure(Exception("Kode kelas kosong")))
                return@suspendCancellableCoroutine
            }
            if (selesaiMillis <= mulaiMillis) {
                if (c.isActive) c.resume(Result.failure(Exception("Selesai harus setelah mulai")))
                return@suspendCancellableCoroutine
            }
            val ref = db.collection("kelas_institusi").document(kelasId)
            db.runTransaction { transaction ->
                val snap = transaction.get(ref)
                if (!snap.exists()) throw IllegalArgumentException("Kelas tidak ditemukan")
                val data = snap.data ?: emptyMap<String, Any>()
                val current = (data["pertemuanJadwal"] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
                val nextKe = (current.mapNotNull { (it["ke"] as? Number)?.toInt() }.maxOrNull() ?: 0) + 1
                val baru = mapOf(
                    "ke" to nextKe,
                    "mulai" to mulaiMillis,
                    "selesai" to selesaiMillis
                )
                val jumlahPertemuan = maxOf((data["jumlahPertemuan"] as? Number)?.toInt() ?: 0, current.size + 1)
                transaction.update(
                                                    ref,
                                                    mapOf(
                                                        "pertemuanJadwal" to (current + baru),
                                                        "jumlahPertemuan" to jumlahPertemuan
                                                    )
                )
                nextKe
            }.addOnSuccessListener { ke -> if (c.isActive) c.resume(Result.success(ke)) }
             .addOnFailureListener { e -> if (c.isActive) c.resume(Result.failure(e)) }
        }

    override suspend fun updatePertemuan(
        kelasId: String,
        ke: Int,
        topik: String?,
        lampiranNama: String?,
        lampiranUrl: String?,
        sudahPresensi: Boolean?
    ): Result<Unit> = suspendCancellableCoroutine { c ->
        if (kelasId.isBlank()) {
            if (c.isActive) c.resume(Result.failure(Exception("Kode kelas kosong")))
            return@suspendCancellableCoroutine
        }
        val ref = db.collection("kelas_institusi").document(kelasId)
        db.runTransaction { transaction ->
            val snap = transaction.get(ref)
            if (!snap.exists()) throw IllegalArgumentException("Kelas tidak ditemukan")
            val data = snap.data ?: emptyMap<String, Any>()
            val current = (data["pertemuanJadwal"] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
            if (current.none { (it["ke"] as? Number)?.toInt() == ke }) {
                throw IllegalArgumentException("Pertemuan ke-$ke tidak ditemukan")
            }
            val next = current.map { item ->
                if ((item["ke"] as? Number)?.toInt() != ke) item
                else {
                    val mutable = HashMap<String, Any?>()
                    for ((k, v) in item) mutable[k.toString()] = v
                    if (topik != null) mutable["topik"] = topik
                    if (lampiranNama != null) mutable["lampiranNama"] = lampiranNama
                    if (lampiranUrl != null) mutable["lampiranUrl"] = lampiranUrl
                    if (sudahPresensi != null) mutable["sudahPresensi"] = sudahPresensi
                    mutable
                }
            }
            transaction.update(ref, "pertemuanJadwal", next)
            Unit
        }.addOnSuccessListener { if (c.isActive) c.resume(Result.success(Unit)) }
         .addOnFailureListener { e -> if (c.isActive) c.resume(Result.failure(e)) }
    }
}

/**
 * Statistik beranda dihitung langsung dari Firestore milik pengajar yang login:
 * kelas diampu + total pelajar dari `kelas_institusi.participantCount`,
 * tugas aktif dari `tugas.deadlineMillis`, dan perlu dinilai = pengumpulan
 * pada tugas yang tenggatnya lewat dan belum punya field `score`.
 */
class FirestorePengajarStatistikRepository : PengajarStatistikRepository {

    private val db = FirebaseFirestore.getInstance()

    override fun getStatistik(): Flow<PengajarStatistikBeranda> = callbackFlow {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(PengajarStatistikBeranda())
            close()
            return@callbackFlow
        }

        var kelasDiampu = 0
        var totalPelajar = 0
        var tugasAktif = 0
        var perluDinilai = 0

        fun kirim() {
            trySend(
                PengajarStatistikBeranda(
                    kelasDiampu = kelasDiampu,
                    tugasAktif = tugasAktif,
                    perluDinilai = perluDinilai,
                    totalPelajar = totalPelajar
                )
            )
        }

        val kelasReg = db.collection("kelas_institusi")
            .whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snapshot, _ ->
                val docs = snapshot?.documents ?: emptyList()
                kelasDiampu = docs.size
                totalPelajar = docs.sumOf { (it.get("participantCount") as? Number)?.toInt() ?: 0 }
                kirim()
            }

        val tugasReg = db.collectionGroup("tugas")
            .whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snapshot, _ ->
                val docs = snapshot?.documents ?: emptyList()
                val now = System.currentTimeMillis()
                fun tenggat(doc: DocumentSnapshot) =
                    (doc.get("deadlineMillis") as? Number)?.toLong() ?: 0L

                tugasAktif = docs.count { tenggat(it) > now }
                val lewat = docs.filter { tenggat(it) in 1..now }
                perluDinilai = 0
                if (lewat.isEmpty()) {
                    kirim()
                    return@addSnapshotListener
                }
                var sisa = lewat.size
                for (t in lewat) {
                    t.reference.collection("pengumpulan").get()
                        .addOnSuccessListener { p ->
                            perluDinilai += p.documents.count { !it.contains("score") }
                            if (--sisa == 0) kirim()
                        }
                        .addOnFailureListener { if (--sisa == 0) kirim() }
                }
            }

        awaitClose {
            kelasReg.remove()
            tugasReg.remove()
        }
    }
}
