package com.example.projectmobile.ui.pengajar.institusi

import com.example.projectmobile.FirebaseAuthManager

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Pembacaan profil pelajar institusi langsung dari Firestore `pelajar_institusi`
 * (dokumen dibuat oleh: uid yang login, fields: nama, email, nim, program_studi, institusi).
 * Realtime lewat addSnapshotListener; listener dilepas saat flow ditutup.
 */
class FirestoreProfilPelajarRepository : ProfilPelajarRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun mapProfil(doc: DocumentSnapshot): ProfilPelajar {
        val data = doc.data ?: emptyMap<String, Any>()
        fun str(vararg keys: String): String {
            for (k in keys) {
                val v = data[k]?.toString()
                if (!v.isNullOrBlank()) return v
            }
            return ""
        }
        return ProfilPelajar(
            uid = doc.id,
            nama = str("nama"),
            email = str("email"),
            nim = str("nim"),
            programStudi = str("program_studi"),
            institusi = str("nama_instansi", "institusi"),
            fotoUrl = str("foto_profil_url", "fotoUrl")
        )
    }

    override fun getProfilPelajar(): Flow<ProfilPelajar?> = callbackFlow {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = db.collection("pelajar_institusi").document(uid)

        // Initial value
        docRef.get().addOnSuccessListener { snap ->
            trySend(if (snap != null && snap.exists()) mapProfil(snap) else null)
        }.addOnFailureListener { e ->
            trySend(null)
        }

        // Realtime listener
        val registration = docRef.addSnapshotListener { snapshot, _ ->
            trySend(if (snapshot != null && snapshot.exists()) mapProfil(snapshot) else null)
        }
        awaitClose { registration.remove() }
    }

    override suspend fun updateProfil(input: InputProfilPelajar): Result<Unit> = suspendCancellableCoroutine { c ->
        val db = FirebaseFirestore.getInstance()
        val uid = FirebaseAuthManager.currentUser?.uid ?: ""
        val docRef = db.collection("pelajar_institusi").document(uid)

        val payload = mapOf(
            "nama" to input.nama,
            "email" to input.email,
            "nim" to input.nim,
            "program_studi" to input.programStudi,
            "nama_instansi" to input.institusi,
        )

        docRef.set(payload, SetOptions.merge()).addOnSuccessListener {
            if (c.isActive) c.resume(Result.success(Unit))
        }.addOnFailureListener { e ->
            if (c.isActive) c.resume(Result.failure(e))
        }
    }
}

/**
 * Input data class untuk form edit profil pelajar.
 * Field sesuai dengan koleksi `pelajar_institusi` di Firestore.
 */
data class InputProfilPelajar(
    var nama: String = "",
    var email: String = "",
    var nim: String = "",
    var programStudi: String = "",
    var institusi: String = ""
)
