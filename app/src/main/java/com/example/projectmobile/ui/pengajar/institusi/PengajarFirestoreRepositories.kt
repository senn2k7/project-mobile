package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.FirebaseAuthManager
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Pembacaan kelas pengajar institusi langsung dari Firestore `kelas_mandiri`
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
        return Kelas(
            id = doc.id,
            namaMataKuliah = str("topic", "name"),
            namaKelas = str("name"),
            kodeKelas = str("code").ifBlank { doc.id },
            jenisInstitusi = str("category"),
            semester = str("level"),
            jumlahPelajar = (data["participantCount"] as? Number)?.toInt() ?: 0,
            guruId = str("ownerUid"),
            deskripsi = str("description"),
            dosenPengampu = str("teacherName"),
            ruang = str("ruang"),
            arsip = data["archived"] as? Boolean ?: false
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
                arsip = it.arsip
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
        val registration = db.collection("kelas_mandiri")
            .whereEqualTo("ownerUid", targetGuru)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.map { mapKelas(it) } ?: emptyList()
                trySend(saring(list, searchQuery, filterInstitusi, semester, guruId))
            }
        awaitClose { registration.remove() }
    }

    override fun getKelasDiikuti(searchQuery: String, pelajarId: String): Flow<List<PengajarKelas>> =
        flowOf(emptyList())

    override fun kelasById(id: String): Flow<Kelas?> = callbackFlow {
        if (id.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val registration = db.collection("kelas_mandiri").document(id)
            .addSnapshotListener { snapshot, _ ->
                trySend(if (snapshot != null && snapshot.exists()) mapKelas(snapshot) else null)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun updateDeskripsi(kelasId: String, deskripsi: String): Result<Unit> =
        suspendCancellableCoroutine { c ->
            if (kelasId.isBlank()) {
                if (c.isActive) c.resume(Result.failure(Exception("Kode kelas kosong")))
                return@suspendCancellableCoroutine
            }
            db.collection("kelas_mandiri").document(kelasId)
                .set(mapOf("description" to deskripsi), SetOptions.merge())
                .addOnSuccessListener { if (c.isActive) c.resume(Result.success(Unit)) }
                .addOnFailureListener { e -> if (c.isActive) c.resume(Result.failure(e)) }
        }
}

/**
 * Statistik beranda dihitung langsung dari Firestore milik pengajar yang login:
 * kelas diampu + total pelajar dari `kelas_mandiri.participantCount`,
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

        val kelasReg = db.collection("kelas_mandiri")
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
