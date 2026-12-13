package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import com.example.projectmobile.FirebaseAuthManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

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

/**
 * Implementasi Firestore untuk [PelajarNotifikasiRepository].
 * Jalur siap terhubung ke database asli. Nama koleksi dan pemetaan field
 * disesuaikan dengan backend yang dikelola tim timan.
 *
 * Koleksi target: `notifikasi_pelajar`
 * Field dokumen: id (doc id), judul, isi, tipe, sudahDibaca, createdAt, sumberId, pelajarId
 */
class FirestorePelajarNotifikasiRepository : PelajarNotifikasiRepository {

    private val db = FirebaseFirestore.getInstance()
    private val COLLECTION = "notifikasi_pelajar"

    override fun getNotifikasi(pelajarId: String): Flow<List<NotifikasiPelajar>> = flow {
        val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
        val targetId = pelajarId.takeIf { it.isNotBlank() } ?: uid

        val list = suspendCancellableCoroutine<List<NotifikasiPelajar>> { continuation ->
            db.collection(COLLECTION)
                .whereEqualTo("pelajarId", targetId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { snapshot ->
                    val result = mutableListOf<NotifikasiPelajar>()
                    for (doc in snapshot.documents) {
                        val data = doc.data!! // aman karena onSuccess, tapi tetap bisa null jika empty
                        result.add(NotifikasiPelajar(
                            id = doc.id,
                            judul = data["judul"]?.toString()?.takeIf { it.isNotEmpty() } ?: "",
                            isi = data["isi"]?.toString()?.takeIf { it.isNotEmpty() } ?: "",
                            tipe = TipeNotifikasiPelajar.valueOf(
                                data["tipe"]?.toString()?.takeIf { it.isNotEmpty() } ?: "PENGUMUMAN_KELAS"
                            ),
                            sudahDibaca = data["sudahDibaca"] as? Boolean ?: false,
                            createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
                            sumberId = data["sumberId"]?.toString()?.takeIf { it.isNotEmpty() } ?: ""
                        ))
                    }
                    if (continuation.isActive) continuation.resume(result)
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resume(emptyList())
                }
        }

        emit(list)
    }

    override suspend fun tandaiDibaca(id: String): Result<Unit> =
        suspendCancellableCoroutine { continuation ->
            db.collection(COLLECTION).document(id)
                .update("sudahDibaca", true)
                .addOnSuccessListener {
                    if (continuation.isActive) continuation.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resume(Result.failure(e))
                }
        }

    override suspend fun tandaiSemuaDibaca(pelajarId: String): Result<Unit> =
        suspendCancellableCoroutine { continuation ->
            val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
            val targetId = pelajarId.takeIf { it.isNotBlank() } ?: uid

            db.collection(COLLECTION)
                .whereEqualTo("pelajarId", targetId)
                .whereEqualTo("sudahDibaca", false)
                .get()
                .addOnSuccessListener { snapshot ->
                    val batch = db.batch()
                    for (doc in snapshot.documents) {
                        batch.update(doc.reference, "sudahDibaca", true)
                    }
                    batch.commit().addOnSuccessListener {
                        if (continuation.isActive) continuation.resume(Result.success(Unit))
                    }.addOnFailureListener { e ->
                        if (continuation.isActive) continuation.resume(Result.failure(e))
                    }
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resume(Result.failure(e))
                }
        }
}
