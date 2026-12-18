package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.await
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

/**
 * Pengumpulan tugas institusi di Firestore, realtime dua arah:
 * - pelajar submit -> dosen langsung melihat di daftar pengumpulan
 * - dosen menilai -> pelajar langsung melihat nilai & catatan
 */
class FirestorePengumpulanRepository : PengumpulanRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun col() = db.collection("pengumpulan")

    private fun toLong(value: Any?): Long = when (value) {
        is Number -> value.toLong()
        is Timestamp -> value.toDate().time
        else -> 0L
    }

    private fun map(doc: DocumentSnapshot): Pengumpulan {
        val d = doc.data ?: emptyMap()
        return Pengumpulan(
            id = doc.id,
            tugasId = d["tugasId"]?.toString().orEmpty(),
            pelajarId = d["pelajarId"]?.toString().orEmpty(),
            namaPelajar = d["namaPelajar"]?.toString().orEmpty(),
            fotoUrl = d["fotoUrl"]?.toString().orEmpty(),
            waktuKumpul = toLong(d["waktuKumpul"]),
            namaFile = d["namaFile"]?.toString().orEmpty(),
            tipeFile = d["tipeFile"]?.toString().orEmpty(),
            ukuranByte = toLong(d["ukuranByte"]),
            url = d["url"]?.toString().orEmpty(),
            jawabanText = d["jawabanText"]?.toString().orEmpty(),
            nilai = (d["nilai"] as? Number)?.toInt(),
            catatanPengajar = d["catatanPengajar"]?.toString().orEmpty()
        )
    }

    private suspend fun profil(uid: String): Pair<String, String> {
        val inst = db.collection("pelajar_institusi").document(uid).get().await()
        var nama = inst.getString("nama")?.takeIf { it.isNotBlank() }
        var foto = inst.getString("foto_profil_url") ?: inst.getString("fotoUrl")
        if (nama == null) {
            val mand = db.collection("pelajar_mandiri").document(uid).get().await()
            nama = mand.getString("nama")
            if (foto.isNullOrBlank()) foto = mand.getString("foto_profil_url") ?: mand.getString("fotoUrl")
        }
        return (nama ?: "") to (foto ?: "")
    }

    private suspend fun loadRoster(kelasId: String): List<PelajarKelas> {
        val code = kelasId.trim().uppercase()
        if (code.isBlank()) return emptyList()
        val members = db.collectionGroup("kelas_diikuti").whereEqualTo("classCode", code).get().await()
        val uids = members.documents.mapNotNull { it.reference.parent.parent?.id }.distinct()
        val result = mutableListOf<PelajarKelas>()
        for (uid in uids) {
            val (nama, foto) = profil(uid)
            if (nama.isNotBlank()) result.add(PelajarKelas(uid = uid, nama = nama, fotoUrl = foto))
        }
        return result
    }

    override fun statusPengumpulan(
        tugasId: String,
        query: String,
        filterStatus: String,
        kelasId: String
    ): Flow<DaftarPengumpulan> = callbackFlow {
        var sudah: List<Pengumpulan> = emptyList()
        var roster: List<PelajarKelas> = emptyList()

        fun kirim() {
            val sudahIds = sudah.map { it.pelajarId }.toSet()
            val belum = roster.filter { it.uid !in sudahIds }
            var filteredSudah = sudah
            var filteredBelum = belum
            if (query.isNotBlank()) {
                filteredSudah = filteredSudah.filter { it.namaPelajar.contains(query, ignoreCase = true) }
                filteredBelum = filteredBelum.filter { it.nama.contains(query, ignoreCase = true) }
            }
            val outSudah = if (filterStatus.equals("BELUM", ignoreCase = true)) emptyList() else filteredSudah
            val outBelum = if (filterStatus.equals("SUDAH", ignoreCase = true)) emptyList() else filteredBelum
            trySend(DaftarPengumpulan(outSudah, outBelum, sudah.size, belum.size))
        }

        val reg = col().whereEqualTo("tugasId", tugasId).addSnapshotListener { snap, _ ->
            sudah = snap?.documents?.map { map(it) } ?: emptyList()
            kirim()
        }
        launch {
            roster = loadRoster(kelasId)
            kirim()
        }
        awaitClose { reg.remove() }
    }

    override suspend fun kumpulkanTugas(
        tugasId: String,
        pelajarId: String,
        jawabanText: String,
        lampiran: FileLampiranInput?
    ): Result<String> = try {
        if (tugasId.isBlank() || pelajarId.isBlank()) throw Exception("Tugas atau pelajar tidak valid")
        val url = lampiran?.let {
            if (it.filePath.isNotBlank()) it.filePath
            else it.uriString
        } ?: ""
        val (nama, foto) = profil(pelajarId)
        val id = "${tugasId}_$pelajarId"
        val payload = mapOf(
            "tugasId" to tugasId,
            "pelajarId" to pelajarId,
            "namaPelajar" to nama,
            "fotoUrl" to foto,
            "waktuKumpul" to System.currentTimeMillis(),
            "namaFile" to (lampiran?.nama ?: ""),
            "tipeFile" to (lampiran?.tipeFile ?: ""),
            "ukuranByte" to (lampiran?.ukuranByte ?: 0L),
            "url" to url,
            "jawabanText" to jawabanText,
            "nilai" to null,
            "catatanPengajar" to ""
        )
        col().document(id).set(payload).await()
        Result.success(id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun getPengumpulanPelajar(pelajarId: String): Flow<List<Pengumpulan>> = callbackFlow {
        if (pelajarId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = col().whereEqualTo("pelajarId", pelajarId).addSnapshotListener { snap, _ ->
            trySend(snap?.documents?.map { map(it) } ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    override fun pengumpulanById(id: String): Flow<Pengumpulan?> = callbackFlow {
        val reg = col().document(id).addSnapshotListener { snap, _ ->
            trySend(if (snap != null && snap.exists()) map(snap) else null)
        }
        awaitClose { reg.remove() }
    }

    override suspend fun nilaiPengumpulan(pengumpulanId: String, nilai: Int, catatan: String): Result<Unit> = try {
        if (nilai !in 0..100) throw Exception("Nilai harus antara 0 sampai 100")
        col().document(pengumpulanId).update(
            mapOf(
                "nilai" to nilai,
                "catatanPengajar" to catatan,
                "dinilaiAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
