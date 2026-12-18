package com.example.projectmobile

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object FirebaseManager {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    /**
     * Koleksi kelas sesuai mode. Mode institution dan INSTITUSI dianggap sama;
     * nilai lain (termasuk MANDIRI) memakai kelas_mandiri.
     */
    private fun getCollectionForMode(mode: String): String =
        if (mode.trim().uppercase() == "INSTITUSI") "kelas_institusi" else "kelas_mandiri"


    data class JoinedStudent(val uid: String, val name: String)

    fun getJoinedStudents(
        classCode: String,
        onSuccess: (List<JoinedStudent>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }
        db.collectionGroup("kelas_diikuti")
            .whereEqualTo("classCode", normalizedCode)
            .get()
            .addOnSuccessListener { snap ->
                val uids = snap.documents.mapNotNull { doc ->
                    val uid = doc.getString("uid")
                    if (!uid.isNullOrBlank()) uid else null
                }.distinct()
                if (uids.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }
                val tasks = uids.map { uid ->
                    db.collection("pelajar_mandiri").document(uid).get()
                }
                Tasks.whenAllSuccess<DocumentSnapshot>(tasks)
                    .addOnSuccessListener { profiles ->
                        val students = profiles.mapNotNull { prof ->
                            val name = prof.getString("nama")?.trim().orEmpty()
                            if (name.isBlank()) null else JoinedStudent(prof.id, name)
                        }
                        onSuccess(students)
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memuat daftar pelajar.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memuat keanggotaan kelas.")
            }
    }

    fun savePengajarMandiriProfile(
        uid: String,
        nama: String,
        email: String,
        nomorTelepon: String,
        bidangKeahlian: String,
        namaInstansi: String,
        pengalamanMengajar: String,
        fotoProfilUrl: String? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (uid.isBlank() || nama.isBlank() || email.isBlank() || bidangKeahlian.isBlank()) {
            onFailure("Nama, email, dan bidang keahlian wajib diisi.")
            return
        }

        if (FirebaseAuthManager.currentUser?.uid != uid) {
            onFailure("UID pengguna tidak sesuai dengan sesi Firebase.")
            return
        }

        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("pengajar_mandiri").document(uid)

        val profileData = hashMapOf<String, Any>(
            "uid" to uid,
            "nama" to nama.trim(),
            "email" to email.trim(),
            "nomor_telepon" to nomorTelepon.trim(),
            "bidang_keahlian" to bidangKeahlian.trim(),
            "nama_instansi" to namaInstansi.trim(),
            "pengalaman_mengajar" to pengalamanMengajar.trim(),
            "role" to "pengajar",
            "mode" to "mandiri",
            "profil_lengkap" to true,
            "updated_at" to FieldValue.serverTimestamp()
        )

        if (!fotoProfilUrl.isNullOrBlank()) {
            profileData["foto_profil_url"] = fotoProfilUrl
        }

        db.runTransaction { transaction ->
            val userSnapshot = transaction.get(userRef)
            val profileSnapshot = transaction.get(profileRef)

            // "nama" tidak ditulis ke users/{uid}: field itu milik dokumen profil
            // per peran/mode agar tidak tertimpa lintas peran.
            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "email" to email.trim(),
                "role" to "pengajar",
                "mode" to "mandiri",
                "updated_at" to FieldValue.serverTimestamp()
            )

            if (!userSnapshot.exists()) {
                userData["created_at"] = FieldValue.serverTimestamp()
            }

            if (!profileSnapshot.exists()) {
                profileData["created_at"] = FieldValue.serverTimestamp()
            }

            transaction.set(
                userRef,
                userData,
                com.google.firebase.firestore.SetOptions.merge()
            )

            transaction.set(
                profileRef,
                profileData,
                com.google.firebase.firestore.SetOptions.merge()
            )
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal menyimpan profil pengajar.")
        }
    }



    fun saveRoleModeProfile(
        uid: String,
        collection: String,
        role: String,
        mode: String,
        data: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val expectedCollection = when {
            role == "pengajar" && mode == "institusi" -> "pengajar_institusi"
            role == "pelajar" && mode == "mandiri" -> "pelajar_mandiri"
            role == "pelajar" && mode == "institusi" -> "pelajar_institusi"
            else -> null
        }

        if (expectedCollection == null || collection != expectedCollection) {
            onFailure("Koleksi profil tidak sesuai dengan peran dan mode pengguna.")
            return
        }

        if (uid.isBlank() || FirebaseAuthManager.currentUser?.uid != uid) {
            onFailure("UID pengguna tidak sesuai dengan sesi Firebase.")
            return
        }

        val nama = data["nama"] as? String ?: ""
        val email = data["email"] as? String ?: ""

        if (nama.isBlank() || email.isBlank()) {
            onFailure("Nama dan email wajib tersedia untuk menyimpan profil.")
            return
        }

        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection(collection).document(uid)

        val profileData = HashMap<String, Any>(data).apply {
            put("uid", uid)
            put("role", role)
            put("mode", mode)
            put("profil_lengkap", true)
            put("updated_at", FieldValue.serverTimestamp())
        }

        db.runTransaction { transaction ->
            val userSnapshot = transaction.get(userRef)
            val profileSnapshot = transaction.get(profileRef)

            // "nama" hanya disimpan di dokumen profil per peran/mode.
            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "email" to email.trim(),
                "role" to role,
                "mode" to mode,
                "updated_at" to FieldValue.serverTimestamp()
            )

            if (!userSnapshot.exists()) {
                userData["created_at"] = FieldValue.serverTimestamp()
            }

            if (!profileSnapshot.exists()) {
                profileData["created_at"] = FieldValue.serverTimestamp()
            }

            transaction.set(
                userRef,
                userData,
                com.google.firebase.firestore.SetOptions.merge()
            )

            transaction.set(
                profileRef,
                profileData,
                com.google.firebase.firestore.SetOptions.merge()
            )
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal menyimpan profil.")
        }
    }

    fun saveProfileEdits(
        uid: String,
        collection: String,
        role: String,
        mode: String,
        data: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val expectedCollection = when {
            role == "pengajar" && mode == "mandiri" -> "pengajar_mandiri"
            role == "pengajar" && mode == "institusi" -> "pengajar_institusi"
            role == "pelajar" && mode == "mandiri" -> "pelajar_mandiri"
            role == "pelajar" && mode == "institusi" -> "pelajar_institusi"
            else -> null
        }

        if (expectedCollection == null || collection != expectedCollection) {
            onFailure("Koleksi profil tidak sesuai dengan peran dan mode pengguna.")
            return
        }

        if (uid.isBlank() || FirebaseAuthManager.currentUser?.uid != uid) {
            onFailure("UID pengguna tidak sesuai dengan sesi Firebase.")
            return
        }

        val nama = data["nama"] as? String ?: ""
        val email = data["email"] as? String ?: ""

        if (nama.isBlank() || email.isBlank()) {
            onFailure("Nama dan email wajib diisi.")
            return
        }

        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection(collection).document(uid)

        val profileData = HashMap<String, Any>(data).apply {
            put("uid", uid)
            put("role", role)
            put("mode", mode)
            put("updated_at", FieldValue.serverTimestamp())
        }

        db.runTransaction { transaction ->
            val userSnapshot = transaction.get(userRef)
            transaction.get(profileRef)

            // "nama" hanya disimpan di dokumen profil per peran/mode.
            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "email" to email.trim(),
                "role" to role,
                "mode" to mode,
                "updated_at" to FieldValue.serverTimestamp()
            )

            if (!userSnapshot.exists()) {
                userData["created_at"] = FieldValue.serverTimestamp()
            }

            transaction.set(
                userRef,
                userData,
                com.google.firebase.firestore.SetOptions.merge()
            )

            transaction.set(
                profileRef,
                profileData,
                com.google.firebase.firestore.SetOptions.merge()
            )
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal memperbarui profil.")
        }
    }


    fun saveUserProfile(
        uid: String,
        nama: String,
        email: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (uid.isBlank() || nama.isBlank() || email.isBlank()) {
            onFailure("UID, nama, dan email harus diisi.")
            return
        }

        val currentUid = FirebaseAuthManager.currentUser?.uid

        if (currentUid != uid) {
            onFailure("UID pengguna tidak sesuai dengan sesi Firebase.")
            return
        }

        // "nama" tidak ditulis ke users/{uid}: field itu milik dokumen profil
        // per peran/mode agar tidak tertimpa lintas peran.
        val profile = hashMapOf(
        "uid" to uid,
        "email" to email.trim(),
        "created_at" to FieldValue.serverTimestamp(),
        "updated_at" to FieldValue.serverTimestamp(),
        "profil_lengkap" to false
        )

        db.collection("users")
            .document(uid)
            .set(profile)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { error ->
                onFailure(
                    error.message ?: "Gagal menyimpan profil pengguna."
                )
            }
    }

    fun ensureUserProfile(
        scope: CoroutineScope,
        uid: String,
        nama: String,
        email: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (uid.isBlank() || email.isBlank()) {
            onFailure("UID dan email harus diisi.")
            return
        }

        val currentUid = FirebaseAuthManager.currentUser?.uid

        if (currentUid != uid) {
            onFailure("UID pengguna tidak sesuai dengan sesi Firebase.")
            return
        }

        val userRef = db.collection("users").document(uid)

        scope.launch {
            try {
                GoogleLoginRecovery.execute(
                    operation = {
                        suspendCancellableCoroutine { continuation ->
                            db.runTransaction { transaction ->
                                val snapshot = transaction.get(userRef)

                                if (!snapshot.exists()) {
                                    // "nama" tidak ditulis ke users/{uid}: field itu milik dokumen profil
                                    // per peran/mode agar tidak tertimpa lintas peran.
                                    val profile = hashMapOf(
                                    "uid" to uid,
                                    "email" to email.trim(),
                                    "created_at" to FieldValue.serverTimestamp(),
                                    "updated_at" to FieldValue.serverTimestamp(),
                                    "profil_lengkap" to false
                                    )

                                    transaction.set(userRef, profile)
                                }

                                null
                            }.addOnSuccessListener {
                                continuation.resume(Unit)
                            }.addOnFailureListener { error ->
                                continuation.resumeWithException(error)
                            }
                        }
                    },
                    shouldRetry = { error ->
                        GoogleLoginRecovery.isRetryableNetworkError(error) ||
                        (
                            error is com.google.firebase.firestore.FirebaseFirestoreException &&
                            (
                                error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                                error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                            )
                        )
                    }
                )

                onSuccess()
            } catch (error: Exception) {
                onFailure(error.message ?: "Gagal memeriksa profil pengguna.")
            }
        }
    }


    /**
     * Menyimpan kelas mandiri pengajar ke Firestore.
     * Document ID menggunakan kode kelas.
     */
    fun saveTeacherClass(
        teacherClass: TeacherClass,
        teacherName: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali untuk membuat kelas.")
            return
        }

        if (teacherClass.ownerUid != uid) {
            onFailure("UID pemilik kelas tidak sesuai dengan sesi Firebase.")
            return
        }

        if (teacherName.isBlank()) {
            onFailure("Nama pengajar belum tersedia. Lengkapi profil terlebih dahulu.")
            return
        }

val isInstitusi = teacherClass.mode == "INSTITUSI"
         val isValid = if (isInstitusi) {
             teacherClass.code.isNotBlank() &&
                 teacherClass.name.isNotBlank() &&
                 teacherClass.mataKulih.isNotBlank() &&
                 teacherClass.jenjang.isNotBlank() &&
                 teacherClass.ruang.isNotBlank() &&
                 teacherClass.capacity == 30 &&
                 teacherClass.jumlahPertemuan in 1..100 &&
                 teacherClass.jadwalMulai > 0 &&
                 teacherClass.jadwalSelesai > teacherClass.jadwalMulai &&
                 teacherClass.pertemuan.size == teacherClass.jumlahPertemuan &&
                 teacherClass.pertemuanJadwal.size == teacherClass.jumlahPertemuan &&
                 teacherClass.pertemuanJadwal.all { it.selesai > it.mulai && it.mulai > 0 }
         } else {
             !(teacherClass.code.isBlank() ||
                 teacherClass.name.isBlank() ||
                 teacherClass.topic.isBlank() ||
                 teacherClass.category.isBlank() ||
                 teacherClass.level.isBlank() ||
                 (
                     teacherClass.capacity != TeacherClassStore.CAPACITY_UNLIMITED &&
                         (teacherClass.capacity !in 5..200 || teacherClass.capacity % 5 != 0)
                 ))
         }

        if (!isValid) {
            onFailure("Data kelas tidak valid. Periksa kembali informasi kelas.")
            return
        }

        val classRef = db.collection(
            if (isInstitusi) "kelas_institusi" else "kelas_mandiri"
        ).document(teacherClass.code)

        val classData = hashMapOf<String, Any>(
            "code" to teacherClass.code,
            "name" to teacherClass.name.trim(),
            "description" to teacherClass.description.trim(),
            "topic" to teacherClass.topic,
            "category" to teacherClass.category,
            "level" to teacherClass.level,
            "capacity" to teacherClass.capacity,
            "participantCount" to 0,
            "ownerUid" to uid,
            "teacherName" to teacherName.trim(),
            "mataKulih" to teacherClass.mataKulih,
            "createdAt" to FieldValue.serverTimestamp(),
            "jenjang" to teacherClass.jenjang,
            "ruang" to teacherClass.ruang,
            "mode" to teacherClass.mode,
            "jumlahPertemuan" to teacherClass.jumlahPertemuan,
            "pertemuanJadwal" to teacherClass.pertemuanJadwal.map {
                mapOf(
                    "ke" to it.ke,
                    "mulai" to it.mulai,
                    "selesai" to it.selesai,
                    "topik" to it.topik,
                    "lampiranNama" to it.lampiranNama,
                    "lampiranUrl" to it.lampiranUrl,
                    "sudahPresensi" to it.sudahPresensi
                )
            },
            "jadwalMulai" to teacherClass.jadwalMulai,
            "jadwalSelesai" to teacherClass.jadwalSelesai
        )
        if (isInstitusi) classData["prodi"] = teacherClass.prodi

        db.runTransaction { transaction ->
            val existing = transaction.get(classRef)

            if (existing.exists()) {
                throw IllegalStateException(
                    "Kode kelas sudah digunakan. Silakan coba lagi."
                )
            }

            transaction.set(classRef, classData)
            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(
                error.message ?: "Gagal menyimpan kelas ke Firestore."
            )
        }
    }



    /**
     * Mengambil seluruh tugas milik pengajar.
     * Daftar kelas diambil berdasarkan ownerUid pada dokumen kelas,
     * kemudian tugas diambil dari subkoleksi masing-masing kelas.
     */
    /**
     * Memperbarui data kelas di Firestore setelah memverifikasi pemiliknya.
     * Metadata kepemilikan, pembuatan, dan peserta tetap dipertahankan.
     */
    fun updateTeacherClass(
        teacherClass: TeacherClass,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali untuk mengubah kelas.")
            return
        }

        if (teacherClass.ownerUid != uid) {
            onFailure("UID pemilik kelas tidak sesuai dengan akun aktif.")
            return
        }

        if (teacherClass.code.isBlank() || teacherClass.name.isBlank()) {
            onFailure("Data kelas tidak valid.")
            return
        }

        val isInstitusi = teacherClass.mode == "INSTITUSI"

        val classRef = db.collection(
            if (isInstitusi) "kelas_institusi" else "kelas_mandiri"
        ).document(teacherClass.code.trim().uppercase())

        val updates = hashMapOf<String, Any>(
            "name" to teacherClass.name.trim(),
            "description" to teacherClass.description.trim(),
            "topic" to teacherClass.topic,
            "category" to teacherClass.category,
            "level" to teacherClass.level,
            "capacity" to teacherClass.capacity
        )

        if (isInstitusi) {
            updates["jenjang"] = teacherClass.jenjang
            updates["ruang"] = teacherClass.ruang
            updates["prodi"] = teacherClass.prodi
            updates["mataKulih"] = teacherClass.mataKulih
            updates["mode"] = teacherClass.mode
            updates["jumlahPertemuan"] = teacherClass.jumlahPertemuan
            updates["pertemuan"] = teacherClass.pertemuan
            updates["pertemuanJadwal"] = teacherClass.pertemuanJadwal.map {
                mapOf(
                    "ke" to it.ke,
                    "mulai" to it.mulai,
                    "selesai" to it.selesai,
                    "topik" to it.topik,
                    "lampiranNama" to it.lampiranNama,
                    "lampiranUrl" to it.lampiranUrl,
                    "sudahPresensi" to it.sudahPresensi
                )
            }
            updates["jadwalMulai"] = teacherClass.jadwalMulai
            updates["jadwalSelesai"] = teacherClass.jadwalSelesai
        }

        db.runTransaction { transaction ->
            val existing = transaction.get(classRef)

            if (!existing.exists()) {
                throw IllegalStateException("Kelas tidak ditemukan di server.")
            }

            if (existing.getString("ownerUid") != uid) {
                throw IllegalStateException(
                    "Hanya pemilik kelas yang dapat mengubah kelas ini."
                )
            }

            transaction.update(classRef, updates)
            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal memperbarui kelas di Firestore.")
        }
    }

    fun getTeacherTasksForCurrentUser(
        onSuccess: (List<Pair<TeacherClass, List<TeacherTask>>>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        android.util.Log.d("TemanStudi_Debug", "UID Current: $uid")

        getTeacherClasses(
            onSuccess = { classes ->
                android.util.Log.d("TemanStudi_Debug", "Classes found: ${classes.size}")
                if (classes.isEmpty()) {
                    onSuccess(emptyList())
                    return@getTeacherClasses
                }

                val results = java.util.Collections.synchronizedList(
                    mutableListOf<Pair<TeacherClass, List<TeacherTask>>>()
                )
                val remaining = java.util.concurrent.atomic.AtomicInteger(classes.size)
                val hasFailed = java.util.concurrent.atomic.AtomicBoolean(false)

                classes.forEach { teacherClass ->
                    val code = teacherClass.code.trim().uppercase()
                    android.util.Log.d("TemanStudi_Debug", "Fetching tasks for class: $code")

                    db.collection("kelas_mandiri")
                        .document(code)
                        .collection("tugas")
                        .get()  // Ambil semua tugas di kelas ini tanpa filter ownerUid ketat
                        .addOnSuccessListener { snapshot ->
                            android.util.Log.d("TemanStudi_Debug", "Tasks in $code: ${snapshot.size()}")
                            val tasks = snapshot.documents.mapNotNull { document ->
                                val title = document.getString("title").orEmpty()
                                if (title.isBlank()) {
                                    android.util.Log.w("TemanStudi_Debug", "Found task with blank title in $code: ${document.id}")
                                    return@mapNotNull null
                                }

                                TeacherTask(
                                    id = document.getString("id") ?: document.id,
                                    classCode = code,
                                    title = title,
                                    instructions = document.getString("instructions").orEmpty(),
                                    deadlineMillis = document.getLong("deadlineMillis") ?: 0L,
                                    createdAt = document.getTimestamp("createdAt")?.toDate()?.time
                                        ?: document.getLong("createdAt")
                                        ?: 0L,
                                    meeting = document.getLong("meeting")?.toInt() ?: 0,
                                    attachmentName = document.getString("attachmentName").orEmpty()
                                )
                            }

                            if (!hasFailed.get()) {
                                results.add(teacherClass to tasks)
                            }

                            if (remaining.decrementAndGet() == 0 && !hasFailed.get()) {
                                onSuccess(results.toList().sortedByDescending {
                                    it.first.createdAt
                                })
                            }
                        }
                        .addOnFailureListener { error ->
                            android.util.Log.e("TemanStudi_Debug", "Error fetching tasks for $code", error)
                            if (hasFailed.compareAndSet(false, true)) {
                                onFailure(
                                    error.message ?: "Gagal mengambil tugas kelas dari server."
                                )
                            }
                        }
                }
            },
            onFailure = { err ->
                android.util.Log.e("TemanStudi_Debug", "Error fetching classes", Exception(err))
                onFailure(err)
            }
        )
    }

    /** Mendapatkan seluruh kuis milik pengajar untuk satu kelas.
     * Mengambil data dari subkoleksi kuis dan memetakan ke objek Quiz.
     */
    fun getTeacherQuizzesForClass(
        classCode: String,
        onSuccess: (List<Quiz>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank() || classCode.isBlank()) {
            onFailure("Sesi pengguna atau kode kelas tidak valid.")
            return
        }

        val normalizedCode = classCode.trim().uppercase()
        db.collection(getCollectionForMode(mode))
            .document(normalizedCode)
            .collection("kuis")
            .get()
            .addOnSuccessListener { snapshot ->
                val quizzes = mutableListOf<Quiz>()
                for (doc in snapshot.documents) {
                    val quiz = doc.toPublicQuiz()
                    if (quiz != null) {
                        quizzes.add(quiz)
                    }
                }
                onSuccess(quizzes.sortedBy { it.createdAt })
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil kuis dari server.")
            }
    }

    /**
     * Memantau perubahan daftar kelas mandiri milik pengajar yang sedang login.
     * Listener harus dilepas melalui ListenerRegistration.remove() saat tidak digunakan.
     */
    fun listenTeacherClasses(
        onUpdate: (List<TeacherClass>) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return null
        }

        return db.collection("kelas_mandiri")
            .whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.message ?: "Gagal memantau daftar kelas.")
                    return@addSnapshotListener
                }

                if (snapshot == null) return@addSnapshotListener

                val classes = snapshot.documents.mapNotNull { document ->
                    val code = document.getString("code") ?: document.id
                    val name = document.getString("name").orEmpty()

                    if (code.isBlank() || name.isBlank()) {
                        null
                    } else {
                        val createdAt = document.getTimestamp("createdAt")
                            ?.toDate()?.time
                            ?: document.getLong("createdAt")
                            ?: 0L

                        val jumlahPertemuan = document.getLong("jumlahPertemuan")?.toInt() ?: 0
                        val pertemuan = (document.get("pertemuan") as? List<*>)?.map { it.toString() } ?: emptyList()
                        val pertemuanJadwal = (document.get("pertemuanJadwal") as? List<*>)?.mapNotNull { item ->
                                                            (item as? Map<*, *>)?.let { map ->
                                                                val ke = (map["ke"] as? Number)?.toInt() ?: 0
                                                                val mulai = (map["mulai"] as? Number)?.toLong() ?: 0L
                                                                val selesai = (map["selesai"] as? Number)?.toLong() ?: 0L
                                                                val topik = map["topik"]?.toString().orEmpty()
                                                                val lampiranNama = map["lampiranNama"]?.toString().orEmpty()
                                                                val lampiranUrl = map["lampiranUrl"]?.toString().orEmpty()
                                                                val sudahPresensi = map["sudahPresensi"] as? Boolean ?: false
                                                                PertemuanJadwal(ke, mulai, selesai, topik, lampiranNama, lampiranUrl, sudahPresensi)
                                                            }
                                                            } ?: emptyList()

                        TeacherClass(
                                                            code = code,
                                                            name = name,
                                                            description = document.getString("description").orEmpty(),
                                                            topic = document.getString("topic").orEmpty(),
                                                            category = document.getString("category").orEmpty(),
                                                            level = document.getString("level").orEmpty(),
                                                            capacity = document.getLong("capacity")?.toInt()
                                                                ?: TeacherClassStore.CAPACITY_DEFAULT,
                                                            createdAt = createdAt,
                                                            ownerUid = uid,
                                                            participantCount = document.getLong("participantCount")?.toInt() ?: 0,
                                                            jumlahPertemuan = jumlahPertemuan,
                                                            pertemuan = pertemuan,
                                                            pertemuanJadwal = pertemuanJadwal,
                                                            jenjang = document.getString("jenjang").orEmpty(),
                                                            ruang = document.getString("ruang").orEmpty(),
                                                            prodi = document.getString("prodi").orEmpty(),
                                                            mode = document.getString("mode").orEmpty().ifBlank { "MANDIRI" }
                                                        )
                    }
                }.sortedByDescending { it.createdAt }

                onUpdate(classes)
            }
    }

    /**
     * Memantau perubahan tugas pada seluruh kelas mandiri milik pengajar.
     * Listener kelas dan seluruh listener tugas dilepas melalui remove().
     */
    fun listenTeacherTasksForCurrentUser(
        onUpdate: (List<Pair<TeacherClass, List<TeacherTask>>>) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {

        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return null
        }

        var removed = false

        // Kita pantau perubahan pada daftar kelas mandiri milik pengajar.
        return db.collection("kelas_mandiri")
            .whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (removed) return@addSnapshotListener

                if (error != null) {
                    onFailure(error.message ?: "Gagal memantau daftar kelas.")
                    return@addSnapshotListener
                }

                if (snapshot == null) return@addSnapshotListener

                val classes = snapshot.documents.mapNotNull { document ->
                    val code = document.getString("code") ?: document.id
                    val name = document.getString("name").orEmpty()
                    if (code.isBlank() || name.isBlank()) null else {
                        val createdAt = document.getTimestamp("createdAt")?.toDate()?.time
                            ?: document.getLong("createdAt") ?: 0L
                        TeacherClass(
                            code = code,
                            name = name,
                            description = document.getString("description").orEmpty(),
                            topic = document.getString("topic").orEmpty(),
                            category = document.getString("category").orEmpty(),
                            level = document.getString("level").orEmpty(),
                            capacity = document.getLong("capacity")?.toInt() ?: TeacherClassStore.CAPACITY_DEFAULT,
                            createdAt = createdAt,
                            ownerUid = uid,
                            participantCount = document.getLong("participantCount")?.toInt() ?: 0
                        )
                    }
                }.sortedByDescending { it.createdAt }

                if (classes.isEmpty()) {
                    onUpdate(emptyList())
                    return@addSnapshotListener
                }

                // Untuk setiap kelas, kita ambil tugasnya secara manual (one-shot get).
                // Ini jauh lebih stabil daripada collectionGroup karena tidak butuh index tambahan.
                val results = java.util.Collections.synchronizedList(mutableListOf<Pair<TeacherClass, List<TeacherTask>>>())
                val remaining = java.util.concurrent.atomic.AtomicInteger(classes.size)

                classes.forEach { teacherClass ->
                    val classCode = teacherClass.code.trim().uppercase()
                    db.collection("kelas_mandiri").document(classCode).collection("tugas").get()
                        .addOnSuccessListener { taskSnapshot ->
                            if (removed) return@addOnSuccessListener
                            
                            val tasks = taskSnapshot.documents.mapNotNull { doc ->
                                val title = doc.getString("title").orEmpty()
                                if (title.isBlank()) null else {
                                    val tCreated = doc.getTimestamp("createdAt")?.toDate()?.time
                                        ?: doc.getLong("createdAt") ?: 0L
                                    TeacherTask(
                                        id = doc.getString("id") ?: doc.id,
                                        classCode = classCode,
                                        title = title,
                                        instructions = doc.getString("instructions").orEmpty(),
                                        deadlineMillis = doc.getLong("deadlineMillis") ?: 0L,
                                        createdAt = tCreated,
                                        meeting = doc.getLong("meeting")?.toInt() ?: 0,
                                        attachmentName = doc.getString("attachmentName").orEmpty()
                                    )
                                }
                            }.sortedBy { it.createdAt }

                            results.add(teacherClass to tasks)
                            if (remaining.decrementAndGet() == 0) {
                                // Semua kelas sudah dicek tugasnya, kirim ke UI.
                                onUpdate(results.toList().sortedByDescending { it.first.createdAt })
                            }
                        }
                        .addOnFailureListener {
                            if (remaining.decrementAndGet() == 0) {
                                onUpdate(results.toList().sortedByDescending { it.first.createdAt })
                            }
                        }
                }
            }.let { registration ->
                object : ListenerRegistration {
                    override fun remove() {
                        removed = true
                        registration.remove()
                    }
                }
            }
    }

    fun getTeacherClasses(
        onSuccess: (List<TeacherClass>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        db.collection(getCollectionForMode(mode))
            .whereEqualTo("ownerUid", uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val classes = snapshot.documents.mapNotNull { document ->
                    val code = document.getString("code") ?: document.id
                    val name = document.getString("name").orEmpty()

                    if (code.isBlank() || name.isBlank()) {
                        null
                    } else {
                        val createdAt = document.getTimestamp("createdAt")
                            ?.toDate()?.time
                            ?: document.getLong("createdAt")
                            ?: 0L

                        val jumlahPertemuan = document.getLong("jumlahPertemuan")?.toInt() ?: 0
                        val pertemuan = (document.get("pertemuan") as? List<*>)?.map { it.toString() } ?: emptyList()
                        val pertemuanJadwal = (document.get("pertemuanJadwal") as? List<*>)?.mapNotNull { item ->
                                                            (item as? Map<*, *>)?.let { map ->
                                                                val ke = (map["ke"] as? Number)?.toInt() ?: 0
                                                                val mulai = (map["mulai"] as? Number)?.toLong() ?: 0L
                                                                val selesai = (map["selesai"] as? Number)?.toLong() ?: 0L
                                                                val topik = map["topik"]?.toString().orEmpty()
                                                                val lampiranNama = map["lampiranNama"]?.toString().orEmpty()
                                                                val lampiranUrl = map["lampiranUrl"]?.toString().orEmpty()
                                                                val sudahPresensi = map["sudahPresensi"] as? Boolean ?: false
                                                                PertemuanJadwal(ke, mulai, selesai, topik, lampiranNama, lampiranUrl, sudahPresensi)
                                                            }
                                                            } ?: emptyList()

                        TeacherClass(
                                                            code = code,
                                                            name = name,
                                                            description = document.getString("description").orEmpty(),
                                                            topic = document.getString("topic").orEmpty(),
                                                            category = document.getString("category").orEmpty(),
                                                            level = document.getString("level").orEmpty(),
                                                            capacity = document.getLong("capacity")?.toInt()
                                                                ?: TeacherClassStore.CAPACITY_DEFAULT,
                                                            createdAt = createdAt,
                                                            ownerUid = uid,
                                                            participantCount = document.getLong("participantCount")?.toInt() ?: 0,
                                                            jumlahPertemuan = jumlahPertemuan,
                                                            pertemuan = pertemuan,
                                                            pertemuanJadwal = pertemuanJadwal,
                                                            jenjang = document.getString("jenjang").orEmpty(),
                                                            ruang = document.getString("ruang").orEmpty(),
                                                            prodi = document.getString("prodi").orEmpty(),
                                                            mode = document.getString("mode").orEmpty().ifBlank { "MANDIRI" }
                                                            )
                    }
                }.sortedByDescending { it.createdAt }

                onSuccess(classes)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil daftar kelas dari server.")
            }
    }

    /**
     * Mencari kelas (mandiri atau institusi) di Firestore.
     * Nama pengajar dibaca dari dokumen kelas, bukan profil privat.
     */
    fun findTeacherClass(
        code: String,
        onSuccess: (ClassInfo) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = code.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak boleh kosong.")
            return
        }

        fun tryCollection(name: String) {
            db.collection(name).document(normalizedCode).get()
                .addOnSuccessListener { classSnapshot ->
                    if (classSnapshot.exists()) {
                        val className = classSnapshot.getString("name").orEmpty()
                        val teacherName = classSnapshot.getString("teacherName")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Pengajar TemanStudi"

                        val topic = classSnapshot.getString("topic").orEmpty()
                        val description = classSnapshot.getString("description").orEmpty()

                        onSuccess(
                            ClassInfo(
                                code = normalizedCode,
                                name = className,
                                teacher = teacherName,
                                field = topic,
                                participants = 0,
                                type = if (name == "kelas_institusi") ClassStore.TYPE_INSTITUSI else ClassStore.TYPE_MANDIRI,
                                description = description.ifBlank {
                                    if (name == "kelas_institusi") "Kelas institusi $className." else "Kelas mandiri $className."
                                },
                                iconRes = TeacherClassStore.iconFor(topic),
                                nextMeeting = "Belum ada materi",
                                schedule = "Belum dijadwalkan"
                            )
                        )
                    } else {
                        val next = if (name == "kelas_mandiri") "kelas_institusi" else null
                        if (next != null) {
                            tryCollection(next)
                        } else {
                            onFailure("Kode kelas tidak ditemukan.")
                        }
                    }
                }
                .addOnFailureListener { error ->
                    onFailure(error.message ?: "Gagal mencari kelas di server.")
                }
        }

        tryCollection("kelas_mandiri")
    }


    /**
     * Menyimpan keanggotaan kelas mandiri pelajar ke Firestore.
     * Data kelas diambil ulang dari dokumen kelas agar tidak bergantung
     * pada informasi yang dikirim oleh perangkat pelajar.
     */
    fun joinTeacherClass(
        code: String,
        onSuccess: (ClassInfo) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = code.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        val mandiriRef = db.collection("kelas_mandiri").document(normalizedCode)
        val institusiRef = db.collection("kelas_institusi").document(normalizedCode)

        val memberRef = db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")
            .document(normalizedCode)

        db.runTransaction { transaction ->
            val mandiriSnapshot = transaction.get(mandiriRef)
            val institusiSnapshot = transaction.get(institusiRef)
            val classSnapshot = if (mandiriSnapshot.exists()) mandiriSnapshot else institusiSnapshot
            val classRef = if (mandiriSnapshot.exists()) mandiriRef else institusiRef
            val isInstitusiClass = classRef == institusiRef

            if (!classSnapshot.exists()) {
                throw IllegalStateException("Kelas tidak ditemukan.")
            }

            val memberSnapshot = transaction.get(memberRef)

            val className = classSnapshot.getString("name").orEmpty()
            val teacherName = classSnapshot.getString("teacherName").orEmpty()
            val topic = classSnapshot.getString("topic").orEmpty()
            val description = classSnapshot.getString("description").orEmpty()

            val capacity = classSnapshot.getLong("capacity")
                ?: throw IllegalStateException("Kapasitas kelas tidak valid.")

            val participantCount = classSnapshot.getLong("participantCount")
                ?: throw IllegalStateException(
                    "Data penghitung anggota belum tersedia. Hubungi pengajar."
                )

            if (
                className.isBlank() ||
                teacherName.isBlank() ||
                topic.isBlank()
            ) {
                throw IllegalStateException(
                    "Informasi kelas belum lengkap. Hubungi pengajar."
                )
            }

            val unlimited = capacity == TeacherClassStore.CAPACITY_UNLIMITED.toLong()

            if (
                capacity < 0 ||
                participantCount < 0 ||
                (!unlimited && participantCount > capacity)
            ) {
                throw IllegalStateException(
                    "Data kapasitas kelas tidak valid. Hubungi pengajar."
                )
            }

            val updatedCount = if (memberSnapshot.exists()) {
                participantCount
            } else {
                if (!unlimited && participantCount >= capacity) {
                    throw IllegalStateException(
                        "Kelas sudah penuh. Tidak dapat bergabung."
                    )
                }

                val nextCount = participantCount + 1

                val memberData = hashMapOf<String, Any>(
                    "uid" to uid,
                    "classCode" to normalizedCode,
                    "name" to className,
                    "teacherName" to teacherName,
                    "topic" to topic,
                    "description" to description,
                    "capacity" to capacity.toInt(),
                    "joinedAt" to FieldValue.serverTimestamp()
                )

                transaction.update(
                    classRef,
                    "participantCount",
                    nextCount
                )
                transaction.set(memberRef, memberData)

                nextCount
            }

            ClassInfo(
                code = normalizedCode,
                name = className,
                teacher = teacherName,
                field = topic,
                participants = updatedCount.toInt(),
                type = if (isInstitusiClass) ClassStore.TYPE_INSTITUSI else ClassStore.TYPE_MANDIRI,
                description = description.ifBlank {
                    if (isInstitusiClass) "Kelas institusi $className." else "Kelas mandiri $className."
                },
                iconRes = TeacherClassStore.iconFor(topic),
                nextMeeting = "Belum ada materi",
                schedule = "Belum dijadwalkan"
            )
        }.addOnSuccessListener { info ->
            onSuccess(info)
        }.addOnFailureListener { error ->
            onFailure(
                error.message ?: "Gagal bergabung dengan kelas."
            )
        }
    }

    fun getJoinedTeacherClasses(
        onSuccess: (List<ClassInfo>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val membershipRef = db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")

        membershipRef.get()
            .addOnSuccessListener { snapshot ->
                val membershipDocuments = snapshot.documents

                if (membershipDocuments.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }

                val classTasks = membershipDocuments.map { document ->
                    val code = document.getString("classCode") ?: document.id
                    val normalized = code.trim().uppercase()
                    val mandiriTask = db.collection("kelas_mandiri")
                        .document(normalized)
                        .get()
                    val institusiTask = db.collection("kelas_institusi")
                        .document(normalized)
                        .get()
                    Tasks.whenAllSuccess<DocumentSnapshot>(mandiriTask, institusiTask)
                        .continueWithTask { pairTask: Task<List<DocumentSnapshot>> ->
                            val snaps = pairTask.result
                            val chosen = if (snaps[0].exists()) snaps[0] else snaps[1]
                            Tasks.forResult(chosen)
                        }
                }

                Tasks.whenAllSuccess<DocumentSnapshot>(classTasks)
                    .addOnSuccessListener { classSnapshots ->
                        val classes = mutableListOf<ClassInfo>()

                        membershipDocuments.forEachIndexed { index, membership ->
                            val classDocument = classSnapshots[index]
                            val code = membership.getString("classCode")
                                ?: membership.id

                            if (!classDocument.exists()) {
                                membership.reference.delete()
                                return@forEachIndexed
                            }

                            val name = classDocument.getString("name")
                                ?: membership.getString("name").orEmpty()
                            val teacher = classDocument.getString("teacherName")
                                ?: membership.getString("teacherName").orEmpty()
                            val topic = classDocument.getString("topic")
                                ?: membership.getString("topic").orEmpty()
                            val description = classDocument.getString("description")
                                ?: membership.getString("description").orEmpty()

                            if (name.isNotBlank() && code.isNotBlank()) {
                                val isInstitusi = classDocument.reference.path.startsWith("kelas_institusi/")

                                classes.add(
                                    ClassInfo(
                                        code = code,
                                        name = name,
                                        teacher = teacher,
                                        field = topic,
                                        participants = (classDocument.getLong("participantCount") ?: 0L).toInt(),
                                        type = if (isInstitusi) ClassStore.TYPE_INSTITUSI else ClassStore.TYPE_MANDIRI,
                                        description = description.ifBlank {
                                            if (isInstitusi) "Kelas institusi $name." else "Kelas mandiri $name."
                                        },
                                        iconRes = TeacherClassStore.iconFor(topic),
                                        nextMeeting = "Belum ada materi",
                                        schedule = "Belum dijadwalkan"
                                    )
                                )
                            }
                        }

                        onSuccess(classes)
                    }
                    .addOnFailureListener { error ->
                        onFailure(
                            error.message ?: "Gagal memeriksa kelas di server."
                        )
                    }
            }
            .addOnFailureListener { error ->
                onFailure(
                    error.message ?: "Gagal mengambil daftar kelas."
                )
            }
    }

    /**
     * Menghapus kelas milik pengajar beserta seluruh keanggotaan pelajarnya.
     */
    fun deleteTeacherClass(
        code: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = code.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        val mandiriRef = db.collection("kelas_mandiri").document(normalizedCode)
        val institusiRef = db.collection("kelas_institusi").document(normalizedCode)

        Tasks.whenAllSuccess<DocumentSnapshot>(mandiriRef.get(), institusiRef.get())
            .addOnSuccessListener { snapshots ->
                val classSnapshot = if (snapshots[0].exists()) snapshots[0] else snapshots[1]
                val classRef = if (snapshots[0].exists()) mandiriRef else institusiRef
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan di server.")
                    return@addOnSuccessListener
                }

                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Anda tidak memiliki izin menghapus kelas ini.")
                    return@addOnSuccessListener
                }

                // Hapus dokumen kelas terlebih dahulu.
                classRef.delete()
                    .addOnSuccessListener {
                        // Bersihkan keanggotaan setelah kelas berhasil dihapus.
                        db.collectionGroup("kelas_diikuti")
                            .whereEqualTo("classCode", normalizedCode)
                            .get()
                            .addOnSuccessListener { memberships ->
                                val documents = memberships.documents

                                if (documents.isEmpty()) {
                                    onSuccess()
                                    return@addOnSuccessListener
                                }

                                lateinit var deleteBatch: (Int) -> Unit

                                deleteBatch = { startIndex ->
                                    val endIndex = minOf(
                                        startIndex + 500,
                                        documents.size
                                    )

                                    val batch = db.batch()

                                    documents.subList(startIndex, endIndex)
                                        .forEach { document ->
                                            batch.delete(document.reference)
                                        }

                                    batch.commit()
                                        .addOnSuccessListener {
                                            if (endIndex < documents.size) {
                                                deleteBatch(endIndex)
                                            } else {
                                                onSuccess()
                                            }
                                        }
                                        .addOnFailureListener {
                                            // Penghapusan kelas sudah berhasil.
                                            onSuccess()
                                        }
                                }

                                deleteBatch(0)
                            }
                            .addOnFailureListener {
                                // Jangan tampilkan error pembersihan keanggotaan.
                                onSuccess()
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(
                            error.message ?: "Gagal menghapus kelas."
                        )
                    }
            }
            .addOnFailureListener { error ->
                onFailure(
                    error.message ?: "Gagal memeriksa kepemilikan kelas."
                )
            }
    }

    /**
     * Menghapus keanggotaan kelas mandiri milik pelajar login.
     */
    fun leaveTeacherClass(
        code: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = code.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        val mandiriRef = db.collection("kelas_mandiri").document(normalizedCode)
        val institusiRef = db.collection("kelas_institusi").document(normalizedCode)

        val memberRef = db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")
            .document(normalizedCode)

        db.runTransaction { transaction ->
            val mandiriSnapshot = transaction.get(mandiriRef)
            val institusiSnapshot = transaction.get(institusiRef)
            val classSnapshot = if (mandiriSnapshot.exists()) mandiriSnapshot else institusiSnapshot
            val classRef = if (mandiriSnapshot.exists()) mandiriRef else institusiRef
            val memberSnapshot = transaction.get(memberRef)

            if (!memberSnapshot.exists()) {
                return@runTransaction true
            }

            if (!classSnapshot.exists()) {
                transaction.delete(memberRef)
                return@runTransaction true
            }

            val participantCount = classSnapshot.getLong("participantCount")
                ?: throw IllegalStateException(
                    "Data penghitung anggota belum tersedia. Hubungi pengajar."
                )

            if (participantCount <= 0) {
                throw IllegalStateException(
                    "Jumlah anggota kelas tidak valid. Hubungi pengajar."
                )
            }

            transaction.update(
                classRef,
                "participantCount",
                participantCount - 1
            )

            transaction.delete(memberRef)

            true
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(
                error.message ?: "Gagal keluar dari kelas."
            )
        }
    }


    /**
     * Mengambil materi kelas mandiri dari Firestore.
     */
    /**
     * Mengambil materi pengajar dari Firestore sebagai TeacherMaterial.
     */
    fun getTeacherMaterials(
        classCode: String,
        onSuccess: (List<TeacherMaterial>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val normalizedCode = classCode.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        db.collection(getCollectionForMode(mode))
            .document(normalizedCode)
            .collection("materi")
            .get()
            .addOnSuccessListener { snapshot ->
                val materials = snapshot.documents.mapNotNull { document ->
                    val title = document.getString("title").orEmpty()
                    val meeting = document.getLong("meeting")?.toInt() ?: 0

                    if (title.isBlank() || meeting <= 0) {
                        return@mapNotNull null
                    }

                    val createdAt = document.getTimestamp("createdAt")
                        ?.toDate()?.time
                        ?: document.getLong("createdAt")
                        ?: 0L

                    TeacherMaterial(
                        id = document.getString("id") ?: document.id,
                        classCode = normalizedCode,
                        title = title,
                        description = document.getString("description").orEmpty(),
                        fileName = document.getString("fileName").orEmpty(),
                        createdAt = createdAt,
                        meeting = meeting,
                        filePath = document.getString("filePath").orEmpty(),
                        mimeType = document.getString("mimeType").orEmpty(),
                        fileSize = document.getLong("fileSize") ?: 0L,
                        jadwalKelas = document.getLong("jadwalKelas") ?: 0L,
                        jadwalSelesai = document.getLong("jadwalSelesai") ?: 0L
                    )
                }.sortedBy { it.meeting }

                onSuccess(materials)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil materi pengajar dari server.")
            }
    }

    fun getClassMaterials(
        classCode: String,
        onSuccess: (List<Meeting>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = classCode.trim().uppercase()

        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        db.collection("kelas_mandiri")
            .document(normalizedCode)
            .collection("materi")
            .get()
            .addOnSuccessListener { snapshot ->
                val meetings = snapshot.documents.mapNotNull { document ->
                    val number = document.getLong("meeting")?.toInt()
                        ?: return@mapNotNull null
                    val title = document.getString("title").orEmpty()

                    if (number <= 0 || title.isBlank()) {
                        return@mapNotNull null
                    }

                    val createdAt = document.getTimestamp("createdAt")
                        ?.toDate()?.time
                        ?: document.getLong("createdAt")
                        ?: 0L

                    Meeting(
                        number = number,
                        title = title,
                        materials = 1,
                        date = if (createdAt > 0L) {
                            TeacherClassStore.formatDate(createdAt)
                        } else {
                            "Tanggal tidak tersedia"
                        },
                        description = document.getString("description").orEmpty(),
                        fileName = document.getString("fileName").orEmpty(),
                        custom = true,
                        materialId = document.getString("id") ?: document.id,
                        filePath = document.getString("filePath").orEmpty(),
                        mimeType = document.getString("mimeType").orEmpty(),
                        fileSize = document.getLong("fileSize") ?: 0L
                    )
                }.sortedBy { it.number }

                onSuccess(meetings)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil materi kelas dari server.")
            }
    }


    /**
     * Materi kelas institusi tersimpan di `kelas_institusi/{kelasId}/materi`
     * (dokumen dibuat FirestoreMateriRepository.buatMateri: title, instructions,
     * meeting, attachmentName, url, mimeType, fileSize).
     */
    fun getInstitutionMaterials(
        kelasId: String,
        onSuccess: (List<Meeting>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val id = kelasId.trim()
        if (id.isBlank()) {
            onFailure("Kelas tidak ditemukan.")
            return
        }

        db.collection("kelas_institusi")
            .document(id)
            .collection("materi")
            .get()
            .addOnSuccessListener { snapshot ->
                val meetings = snapshot.documents.mapNotNull { document ->
                    val number = (document.get("meeting") as? Number)?.toInt() ?: return@mapNotNull null
                    val title = document.getString("title").orEmpty()
                    if (number <= 0 || title.isBlank()) {
                        return@mapNotNull null
                    }
                    val createdAt = document.getTimestamp("createdAt")?.toDate()?.time
                        ?: (document.get("createdAt") as? Number)?.toLong()
                        ?: 0L
                    Meeting(
                        number = number,
                        title = title,
                        materials = 1,
                        date = if (createdAt > 0L) TeacherClassStore.formatDate(createdAt) else "",
                        description = document.getString("instructions").orEmpty(),
                        fileName = document.getString("attachmentName").orEmpty()
                            .ifBlank { document.getString("fileName").orEmpty() },
                        custom = true,
                        materialId = document.id,
                        filePath = document.getString("url").orEmpty()
                            .ifBlank { document.getString("filePath").orEmpty() },
                        mimeType = document.getString("mimeType").orEmpty(),
                        fileSize = (document.get("fileSize") as? Number)?.toLong() ?: 0L
                    )
                }.sortedBy { it.number }

                onSuccess(meetings)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil materi kelas.")
            }
    }

    /** Menyimpan presensi manual pengajar ke database: satu dokumen per pelajar. */
    data class ManualPresence(val status: String, val markedAt: Long)

    /**
     * Menyimpan tanda manual per pelajar. Bila [knownStudentUids] diberikan (roster lengkap),
     * dokumen pelajar yang tidak lagi ditandai dihapus supaya status lama tidak tersisa.
     */
    fun saveManualPresence(
        classCode: String,
        materialId: String,
        entries: List<Pair<String, String>>,
        knownStudentUids: List<String> = emptyList(),
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }
        val code = classCode.trim().uppercase()
        val filtered = entries.filter { it.second.isNotEmpty() && it.first.isNotBlank() }
        if (filtered.isEmpty() && knownStudentUids.isEmpty()) {
            onSuccess()
            return
        }
        val presensi = db.collection("kelas_mandiri").document(code)
            .collection("materi").document(materialId)
            .collection("presensi")

        fun commit(batch: WriteBatch) {
            batch.commit()
                .addOnSuccessListener { onSuccess() }
                .addOnFailureListener { error ->
                    onFailure(error.message ?: "Gagal menyimpan presensi ke server.")
                }
        }

        val batch = db.batch()
        filtered.forEach { (studentUid, status) ->
            batch.set(
                presensi.document(studentUid),
                mapOf(
                    "studentUid" to studentUid,
                    "status" to status,
                    "classCode" to code,
                    "materialId" to materialId,
                    "markedBy" to uid,
                    "markedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
        }
        if (knownStudentUids.isNotEmpty()) {
            val marked = filtered.map { it.first }.toSet()
            presensi.get().addOnSuccessListener { existing ->
                existing.documents.forEach { doc ->
                    val uidDoc = doc.getString("studentUid") ?: doc.id
                    if (uidDoc !in marked && uidDoc in knownStudentUids) batch.delete(doc.reference)
                }
                commit(batch)
            }.addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal menyimpan presensi ke server.")
            }
        } else {
            commit(batch)
        }
    }

        /** Membaca semua tanda manual dari database untuk satu pertemuan (sisi pengajar). */
    fun loadTeacherManualPresence(
        classCode: String,
        materialId: String,
        onSuccess: (Map<String, String>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val code = classCode.trim().uppercase()
        db.collection(getCollectionForMode(mode)).document(code)
            .collection("materi").document(materialId)
            .collection("presensi")
            .get()
            .addOnSuccessListener { snap ->
                val map = mutableMapOf<String, String>()
                snap.documents.forEach { doc ->
                    val uid = doc.getString("studentUid") ?: doc.id
                    val status = doc.getString("status").orEmpty()
                    if (uid.isNotBlank() && status.isNotBlank()) map[uid] = status
                }
                onSuccess(map)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memuat presensi dari server.")
            }
    }

        /** Pelajar membaca status presensinya sendiri pada satu pertemuan. */
        fun loadManualPresence(
        classCode: String,
        materialId: String,
        onSuccess: (ManualPresence?) -> Unit,
        onFailure: (String) -> Unit
        ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
        onFailure("Silakan login kembali.")
        return
        }
        db.collection("kelas_mandiri").document(classCode.trim().uppercase())
        .collection("materi").document(materialId)
        .collection("presensi").document(uid)
        .get()
        .addOnSuccessListener { doc ->
        if (doc != null && doc.exists()) {
        val status = doc.getString("status").orEmpty()
        val at = doc.getTimestamp("markedAt")?.toDate()?.time
        ?: doc.getLong("markedAt") ?: 0L
        onSuccess(ManualPresence(status, at))
        } else {
        onSuccess(null)
        }
        }
        .addOnFailureListener { error ->
        onFailure(error.message ?: "Gagal mengambil presensi dari server.")
        }
        }

        /** Mengambil semua data presensi untuk satu pelajar di semua pertemuan kelas. */
    fun loadAllPresence(
        classCode: String,
        studentUid: String,
        onSuccess: (List<Map<String, Any>>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        db.collection("kelas_mandiri").document(classCode.trim().uppercase())
            .collection("materi")
            .get()
            .addOnSuccessListener { materiSnap ->
                val docs = materiSnap.documents
                if (docs.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }
                val results = mutableListOf<Map<String, Any>>()
                var completed = 0
                docs.forEach { mDoc ->
                    db.collection("kelas_mandiri").document(classCode.trim().uppercase())
                        .collection("materi").document(mDoc.id)
                        .collection("presensi").document(studentUid)
                        .get()
                        .addOnSuccessListener { pDoc ->
                            if (pDoc.exists() && pDoc.data != null) {
                                val map = pDoc.data!!.toMutableMap()
                                map["materialId"] = mDoc.id
                                results.add(map)
                            }
                            completed++
                            if (completed == docs.size) {
                                onSuccess(results)
                            }
                        }
                        .addOnFailureListener {
                            completed++
                            if (completed == docs.size) {
                                onSuccess(results)
                            }
                        }
                }
            }
            .addOnFailureListener { onFailure(it.message ?: "Gagal memuat presensi") }
    }

    /** Menyimpan atau memperbarui tugas kelas mandiri milik pengajar. */
    fun saveTeacherTask(
        task: TeacherTask,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val code = task.classCode.trim().uppercase()
        if (code.isBlank() || task.id.isBlank() || task.title.isBlank()) {
            onFailure("Data tugas tidak lengkap.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(code)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }

                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Hanya pemilik kelas yang dapat mengelola tugas.")
                    return@addOnSuccessListener
                }

                val taskRef = classRef.collection("tugas").document(task.id)

                taskRef.get()
                    .addOnSuccessListener { existingTask ->
                        val data = hashMapOf<String, Any>(
                            "id" to task.id,
                            "classCode" to code,
                            "title" to task.title.trim(),
                            "instructions" to task.instructions,
                            "deadlineMillis" to task.deadlineMillis,
                            "meeting" to task.meeting,
                            "attachmentName" to task.attachmentName,
                            "ownerUid" to uid
                        )

                        if (existingTask.exists()) {
                            val originalCreatedAt = existingTask.get("createdAt")
                            if (originalCreatedAt == null) {
                                onFailure("Data waktu pembuatan tugas tidak ditemukan.")
                                return@addOnSuccessListener
                            }

                            data["createdAt"] = originalCreatedAt

                            // Pertahankan metadata migrasi jika dokumen memilikinya.
                            existingTask.get("migratedAt")?.let {
                                data["migratedAt"] = it
                            }
                        } else {
                            data["createdAt"] = FieldValue.serverTimestamp()
                        }

                        taskRef.set(data)
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Gagal menyimpan tugas ke server.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memeriksa data tugas.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
            }
    }

    /** Memantau materi kelas secara real-time. Pemanggil bertanggung jawab untuk berhenti memantau saat halaman ditutup. */
    fun listenTeacherMaterials(
        classCode: String,
        onUpdate: (List<TeacherMaterial>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ): com.google.firebase.firestore.ListenerRegistration? {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return null
        }

        val code = classCode.trim().uppercase()
        if (code.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return null
        }

        return db.collection(getCollectionForMode(mode)).document(code).collection("materi")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.message ?: "Gagal memantau materi.")
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    onFailure("Data materi tidak dapat dimuat.")
                    return@addSnapshotListener
                }

                val materials = snapshot.documents.mapNotNull { document ->
                    val title = document.getString("title").orEmpty()
                    val meeting = document.getLong("meeting")?.toInt() ?: 0
                    if (title.isBlank() || meeting <= 0) return@mapNotNull null

                    val ts = document.getTimestamp("createdAt")
                    val createdAt = ts?.toDate()?.time ?: document.getLong("createdAt") ?: 0L

                    TeacherMaterial(
                        id = document.getString("id") ?: document.id,
                        classCode = code,
                        title = title,
                        description = document.getString("description").orEmpty(),
                        fileName = document.getString("fileName").orEmpty(),
                        createdAt = createdAt,
                        meeting = meeting,
                        filePath = document.getString("filePath").orEmpty(),
                        mimeType = document.getString("mimeType").orEmpty(),
                        fileSize = document.getLong("fileSize") ?: 0L,
                        jadwalKelas = document.getLong("jadwalKelas") ?: 0L,
                        jadwalSelesai = document.getLong("jadwalSelesai") ?: 0L
                    )
                }.sortedBy { it.meeting }

                onUpdate(materials)
            }
    }

    /** Menyimpan atau memperbarui materi kelas milik pengajar. */
    fun saveTeacherMaterial(
        material: TeacherMaterial,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val code = material.classCode.trim().uppercase()
        if (code.isBlank() || material.id.isBlank() || material.title.isBlank()) {
            onFailure("Data materi tidak lengkap.")
            return
        }

        val classRef = db.collection(getCollectionForMode(mode)).document(code)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }

                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Hanya pemilik kelas yang dapat mengelola materi.")
                    return@addOnSuccessListener
                }

                val materialRef = classRef.collection("materi").document(material.id)

                materialRef.get()
                    .addOnSuccessListener { existingMaterial ->
                        val data = hashMapOf<String, Any>(
                            "id" to material.id,
                            "classCode" to code,
                            "title" to material.title.trim(),
                            "description" to material.description,
                            "fileName" to material.fileName,
                            "filePath" to material.filePath,
                            "mimeType" to material.mimeType,
                            "fileSize" to material.fileSize,
                            "meeting" to material.meeting,
                            "jadwalKelas" to material.jadwalKelas,
                            "jadwalSelesai" to material.jadwalSelesai,
                            "ownerUid" to uid
                        )

                        if (existingMaterial.exists()) {
                            val originalCreatedAt = existingMaterial.get("createdAt")
                            if (originalCreatedAt == null) {
                                onFailure("Data waktu pembuatan materi tidak ditemukan.")
                                return@addOnSuccessListener
                            }
                            data["createdAt"] = originalCreatedAt
                        } else {
                            data["createdAt"] = FieldValue.serverTimestamp()
                        }

                        materialRef.set(data)
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Gagal menyimpan materi ke server.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memeriksa data materi.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
            }
    }

    /** Mengambil tugas untuk pemilik kelas atau pelajar yang sudah bergabung. */
    fun getClassTasks(
        classCode: String,
        onSuccess: (List<TeacherTask>) -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val code = classCode.trim().uppercase()
        if (code.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        val classRef = db.collection(getCollectionForMode(mode)).document(code)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }

                fun loadTasks() {
                    classRef.collection("tugas").get()
                        .addOnSuccessListener { snapshot ->
                            val tasks = snapshot.documents.mapNotNull { document ->
                                val title = document.getString("title").orEmpty()
                                if (title.isBlank()) return@mapNotNull null

                                TeacherTask(
                                    id = document.getString("id") ?: document.id,
                                    classCode = code,
                                    title = title,
                                    instructions = document.getString("instructions").orEmpty(),
                                    deadlineMillis = document.getLong("deadlineMillis") ?: 0L,
                                    createdAt = document.getTimestamp("createdAt")?.toDate()?.time
                                        ?: document.getLong("createdAt")
                                        ?: 0L,
                                    meeting = document.getLong("meeting")?.toInt() ?: 0,
                                    attachmentName = document.getString("attachmentName").orEmpty()
                                )
                            }.sortedBy { it.createdAt }
                            onSuccess(tasks)
                        }
                        .addOnFailureListener { error ->
                            onFailure(error.message ?: "Gagal mengambil tugas dari server.")
                        }
                }

                if (classSnapshot.getString("ownerUid") == uid) {
                    loadTasks()
                } else {
                    db.collection("pelajar_mandiri")
                        .document(uid)
                        .collection("kelas_diikuti")
                        .document(code)
                        .get()
                        .addOnSuccessListener { memberSnapshot ->
                            if (memberSnapshot.exists()) {
                                loadTasks()
                            } else {
                                onFailure("Anda belum bergabung di kelas ini.")
                            }
                        }
                        .addOnFailureListener { error ->
                            onFailure(error.message ?: "Gagal memeriksa keanggotaan kelas.")
                        }
                }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kelas.")
            }
    }

    /** Menghapus materi beserta presensi turunannya; hanya pemilik kelas yang dapat melakukannya. */
    fun deleteTeacherMaterial(
        classCode: String,
        materialId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val code = classCode.trim().uppercase()
        if (code.isBlank() || materialId.isBlank()) {
            onFailure("Data kelas atau materi tidak valid.")
            return
        }

        val classRef = db.collection(getCollectionForMode(mode)).document(code)
        val materialRef = classRef.collection("materi").document(materialId)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }
                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Hanya pemilik kelas yang dapat menghapus materi.")
                    return@addOnSuccessListener
                }

                materialRef.collection("presensi").get()
                    .addOnSuccessListener { presensi ->
                        val batch = db.batch()
                        presensi.documents.forEach { batch.delete(it.reference) }
                        batch.delete(materialRef)
                        batch.commit()
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Gagal menghapus materi dari server.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memeriksa presensi materi.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
            }
    }

    /** Menghapus tugas Firestore; hanya pemilik kelas yang dapat melakukannya. */
    fun deleteTeacherTask(
        classCode: String,
        taskId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        mode: String = "MANDIRI"
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val code = classCode.trim().uppercase()
        if (code.isBlank() || taskId.isBlank()) {
            onFailure("Data kelas atau tugas tidak valid.")
            return
        }

        val classRef = db.collection(getCollectionForMode(mode)).document(code)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }
                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Hanya pemilik kelas yang dapat menghapus tugas.")
                    return@addOnSuccessListener
                }

                classRef.collection("tugas").document(taskId).delete()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal menghapus tugas dari server.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
            }
    }

    /** Menyimpan pengumpulan tugas pelajar ke Firestore. File binary sudah diunggah ke Storage. */
    fun saveStudentSubmission(
        classCode: String,
        taskId: String,
        studentUid: String,
        answer: String,
        filePaths: List<String>,
        fileNames: List<String> = emptyList(),
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUid = FirebaseAuthManager.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != studentUid) {
            onFailure("Sesi login pelajar tidak valid.")
            return
        }
        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank() || taskId.isBlank()) {
            onFailure("Data pengumpulan tidak lengkap.")
            return
        }
        val user = FirebaseAuthManager.currentUser
        val data = hashMapOf<String, Any>(
            "answer" to answer,
            "files" to filePaths,
            "fileNames" to fileNames,
            "submittedAt" to FieldValue.serverTimestamp(),
            "taskId" to taskId,
            "studentUid" to studentUid,
            "studentName" to (user?.displayName ?: "")
        )
        db.collection("kelas_mandiri").document(normalizedCode)
            .collection("tugas").document(taskId)
            .collection("pengumpulan").document(studentUid)
            .set(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error -> onFailure(error.message ?: "Gagal menyimpan pengumpulan.") }
    }

    /** Mengambil pengumpulan milik pelajar yang sedang login untuk memulihkan status setelah login ulang. */
    fun getStudentSubmission(
        classCode: String,
        taskId: String,
        studentUid: String,
        onSuccess: (StudentSubmissionDto?) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUid = FirebaseAuthManager.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != studentUid) {
            onFailure("Sesi login pelajar tidak valid.")
            return
        }
        val code = classCode.trim().uppercase()
        if (code.isBlank() || taskId.isBlank()) {
            onFailure("Kode kelas atau ID tugas tidak valid.")
            return
        }
        db.collection("kelas_mandiri").document(code)
            .collection("tugas").document(taskId)
            .collection("pengumpulan").document(studentUid)
            .get()
            .addOnSuccessListener { doc ->
                onSuccess(if (doc.exists()) doc.toStudentSubmission(taskId) else null)
            }
            .addOnFailureListener { error -> onFailure(error.message ?: "Gagal mengambil status pengumpulan.") }
    }

    /** Menyimpan nilai dan catatan pengajar untuk pengumpulan pelajar. */
    fun saveTeacherGrade(
        classCode: String,
        taskId: String,
        studentUid: String,
        score: Int,
        feedback: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank() || taskId.isBlank() || studentUid.isBlank()) {
            onFailure("Data nilai tidak lengkap.")
            return
        }

        if (score !in 0..100) {
            onFailure("Nilai harus antara 0-100.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(normalizedCode)
        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }

                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Hanya pemilik kelas yang dapat memberi nilai.")
                    return@addOnSuccessListener
                }

                val studentRef = classRef.collection("tugas").document(taskId).collection("pengumpulan").document(studentUid)
                val updates = hashMapOf<String, Any>(
                    "score" to score,
                    "feedback" to feedback,
                    "gradedAt" to FieldValue.serverTimestamp(),
                    "gradedByUid" to uid
                )

                studentRef.update(updates)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal menyimpan nilai.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
            }
    }

    /** Membatalkan pengumpulan pelajar (menghapus dari Firestore). */
    fun cancelStudentSubmission(
        classCode: String,
        taskId: String,
        studentUid: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank() || taskId.isBlank() || studentUid.isBlank()) {
            onFailure("Data pembatalan tidak lengkap.")
            return
        }

        val studentRef = db.collection("kelas_mandiri").document(normalizedCode).collection("tugas").document(taskId).collection("pengumpulan").document(studentUid)
        studentRef.delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error -> onFailure(error.message ?: "Gagal membatalkan pengumpulan.") }
    }

    /** Mengambil semua pengumpulan tugas untuk kelas dan tugas tertentu. */
    fun getTaskSubmissions(
        classCode: String,
        taskId: String,
        onSuccess: (List<StudentSubmissionDto>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank() || taskId.isBlank()) {
            onFailure("Kode kelas atau ID tugas tidak valid.")
            return
        }
        db.collection("kelas_mandiri").document(normalizedCode)
            .collection("tugas").document(taskId)
            .collection("pengumpulan").get()
            .addOnSuccessListener { snapshot ->
                onSuccess(snapshot.documents.map { it.toStudentSubmission(taskId) })
            }
            .addOnFailureListener { error -> onFailure(error.message ?: "Gagal mengambil pengumpulan.") }
    }

    /** Mengambil semua pengumpulan pelajar saat ini dari semua kelas yang diikuti. Gunakan untuk sinkronisasi cache lokal. */
    fun getStudentSubmissionsForAllClasses(
        onSuccess: (List<StudentSubmissionDto>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        // Ambil semua kelas yang diikuti pelajar
        getJoinedTeacherClasses(
            onSuccess = { classes ->
                val allSubmissions = mutableListOf<StudentSubmissionDto>()
                if (classes.isEmpty()) {
                    onSuccess(allSubmissions)
                    return@getJoinedTeacherClasses
                }

                val remaining = java.util.concurrent.atomic.AtomicInteger(classes.size)
                for (cls in classes) {
                    db.collection("kelas_mandiri").document(cls.code)
                        .collection("tugas").get()
                        .addOnSuccessListener { tasksSnapshot ->
                            val tasks = tasksSnapshot.documents
                            if (tasks.isEmpty()) {
                                if (remaining.decrementAndGet() == 0) onSuccess(allSubmissions)
                                return@addOnSuccessListener
                            }

                            val remainingTasks = java.util.concurrent.atomic.AtomicInteger(tasks.size)
                            for (taskDoc in tasks) {
                                val taskId = taskDoc.id
                                taskDoc.reference.collection("pengumpulan").document(uid).get()
                                    .addOnSuccessListener { submissionDoc ->
                                        if (submissionDoc.exists()) {
                                            allSubmissions.add(submissionDoc.toStudentSubmission(taskId))
                                        }
                                        if (remainingTasks.decrementAndGet() == 0 && remaining.decrementAndGet() == 0) {
                                            onSuccess(allSubmissions)
                                        }
                                    }
                                    .addOnFailureListener {
                                        if (remainingTasks.decrementAndGet() == 0 && remaining.decrementAndGet() == 0) {
                                            onSuccess(allSubmissions)
                                        }
                                    }
                            }
                        }
                        .addOnFailureListener {
                            if (remaining.decrementAndGet() == 0) onSuccess(allSubmissions)
                        }
                }
            },
            onFailure = onFailure
        )
    }


    // ------------------------------------------------------------------
    // Kuis Mode Mandiri - Firestore
    // Dokumen publik tidak pernah memuat kunci jawaban.
    // ------------------------------------------------------------------

    private fun quizPublicData(quiz: Quiz, ownerUid: String): Map<String, Any> {
        val publicQuestions = quiz.questions.map { question ->
            hashMapOf<String, Any>(
                "text" to question.text,
                "options" to question.options,
                "type" to question.type
            )
        }
        val hasEssay = quiz.questions.any { it.type == QuizStore.TYPE_ISIAN }
        return hashMapOf(
            "quizId" to quiz.id,
            "classCode" to quiz.classCode.trim().uppercase(),
            "ownerUid" to ownerUid,
            "title" to quiz.title,
            "durationMin" to quiz.durationMin,
            "passScore" to quiz.passScore,
            "questions" to publicQuestions,
            "questionCount" to quiz.questions.size,
            "hasEssay" to hasEssay,
            "createdAt" to quiz.createdAt,
            "instruction" to quiz.instruction,
            "meeting" to quiz.meeting,
            "shuffle" to quiz.shuffle,
            "attachmentName" to quiz.attachmentName,
            "attachmentUri" to quiz.attachmentUri,
            "scheduleStart" to quiz.scheduleStart,
            "scheduleEnd" to quiz.scheduleEnd,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun quizAnswerKeyData(quiz: Quiz, ownerUid: String): Map<String, Any> =
        hashMapOf(
            "ownerUid" to ownerUid,
            "quizId" to quiz.id,
            "answers" to quiz.questions.mapIndexed { index, question ->
                hashMapOf(
                    "index" to index,
                    "correctIndex" to question.correctIndex,
                    "answer" to question.answer,
                    "explanation" to question.explanation
                )
            },
            "updatedAt" to FieldValue.serverTimestamp()
        )

    private fun DocumentSnapshot.toPublicQuiz(): Quiz? {
        val title = getString("title").orEmpty()
        val classCode = getString("classCode").orEmpty()
        if (title.isBlank() || classCode.isBlank()) return null

        val rawQuestions = (get("questions") as? List<Map<*, *>>)?.mapNotNull { raw ->
            val item = raw
            val options = (item["options"] as? List<*>)?.filterIsInstance<String>().orEmpty()
            val questionType = item["type"] as? String ?: QuizStore.TYPE_PG
            val hasEssay = (item["hasEssay"] as? Boolean) ?: false
            QuizQuestion(
                text = item["text"] as? String ?: "",
                options = options,
                correctIndex = if (!hasEssay) (item["correctIndex"] as? Number)?.toInt() ?: -1 else -1,
                explanation = "",
                type = questionType,
                answer = ""
            )
        }.orEmpty()

        val hasEssay = (get("hasEssay") as? Boolean) ?: false

        return Quiz(
            id = id,
            classCode = classCode,
            title = title,
            durationMin = (getLong("durationMin") ?: 20L).toInt(),
            passScore = 0,
            questions = rawQuestions,
            createdAt = getLong("createdAt") ?: 0L,
            instruction = getString("instruction").orEmpty(),
            meeting = (getLong("meeting") ?: 0L).toInt(),
            shuffle = getBoolean("shuffle") ?: false,
            attachmentName = getString("attachmentName").orEmpty(),
            attachmentUri = getString("attachmentUri").orEmpty(),
            scheduleStart = (getLong("scheduleStart") ?: getLong("scheduleTime") ?: 0L),
            scheduleEnd = getLong("scheduleEnd") ?: 0L
        )
    }

    private fun DocumentSnapshot.toQuizAttempt(): QuizAttempt {
        val answers = (get("answers") as? List<*>)?.map {
            (it as? Number)?.toInt() ?: -1
        }.orEmpty()
        val texts = (get("texts") as? List<*>)?.map { it as? String ?: "" }.orEmpty()
        val manualScores = (get("manualScores") as? Map<*, *>)?.mapNotNull { (key, value) ->
            val keyStr = key?.toString() ?: return@mapNotNull null
            val number = value as? Number ?: return@mapNotNull null
            keyStr to number.toInt()
        }?.toMap().orEmpty()
        return QuizAttempt(
            quizId = getString("quizId") ?: "",
            uid = getString("studentUid") ?: id,
            answers = answers,
            correct = (getLong("correct") ?: 0L).toInt(),
            total = (getLong("total") ?: answers.size.toLong()).toInt(),
            percent = (getLong("percent") ?: 0L).toInt(),
            finishedAt = getTimestamp("finishedAt")?.toDate()?.time
                ?: getLong("finishedAt") ?: 0L,
            texts = texts,
            isFinished = getBoolean("isFinished") ?: false,
            manualScores = manualScores,
            gradedAt = getTimestamp("gradedAt")?.toDate()?.time ?: getLong("gradedAt") ?: 0L
        )
    }

    /** Simpan kuis milik pengajar. Kunci disimpan pada subkoleksi terpisah. */
    fun saveTeacherQuiz(
        quiz: Quiz,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = quiz.classCode.trim().uppercase()
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }
        if (quiz.id.isBlank() || code.isBlank() || quiz.title.isBlank() || quiz.questions.isEmpty()) {
            onFailure("Data kuis belum lengkap.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(code)
        val quizRef = classRef.collection("kuis").document(quiz.id)
        val keyRef = quizRef.collection("kunci").document("utama")

        db.runTransaction { transaction ->
            val classSnapshot = transaction.get(classRef)
            if (!classSnapshot.exists() || classSnapshot.getString("ownerUid") != uid) {
                throw IllegalStateException("Hanya pengajar pemilik kelas yang dapat menyimpan kuis.")
            }
            // Pertahankan createdAt asli saat EDIT agar aturan Firestore (createdAt == resource.data.createdAt)
            // tidak menolak pembaruan. Saat BUAT baru, gunakan createdAt dari model (System.currentTimeMillis).
            val existingQuiz = transaction.get(quizRef)
            val preservedCreatedAt = if (existingQuiz.exists()) existingQuiz.getLong("createdAt") else null
            val quizToSave = quiz.copy(
                classCode = code,
                createdAt = preservedCreatedAt ?: quiz.createdAt
            )
            transaction.set(quizRef, quizPublicData(quizToSave, uid))
            transaction.set(keyRef, quizAnswerKeyData(quizToSave, uid))
            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal menyimpan kuis ke Firestore.")
        }
    }

    /** Daftar kuis tanpa kunci jawaban untuk pelajar yang terdaftar di kelas. */
    fun getClassQuizzes(
        classCode: String,
        onSuccess: (List<Quiz>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank()) {
            onFailure("Sesi pengguna atau kode kelas tidak valid.")
            return
        }

        db.collection("kelas_mandiri").document(code)
            .collection("kuis").get()
            .addOnSuccessListener { snapshot ->
                onSuccess(snapshot.documents.mapNotNull { it.toPublicQuiz() }.sortedBy { it.createdAt })
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil daftar kuis.")
            }
    }

    /** Ambil kuis beserta kunci; hanya dipanggil dari sisi pengajar pemilik kelas. */
    fun getTeacherQuiz(
        classCode: String,
        quizId: String,
        onSuccess: (Quiz) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank() || quizId.isBlank()) {
            onFailure("Data kuis atau sesi pengguna tidak valid.")
            return
        }

        val quizRef = db.collection("kelas_mandiri").document(code)
            .collection("kuis").document(quizId)
        quizRef.get().addOnSuccessListener { quizDoc ->
            if (!quizDoc.exists() || quizDoc.getString("ownerUid") != uid) {
                onFailure("Kuis tidak ditemukan atau bukan milik akun ini.")
                return@addOnSuccessListener
            }
            val publicQuiz = quizDoc.toPublicQuiz()
            if (publicQuiz == null) {
                onFailure("Data kuis di server tidak valid.")
                return@addOnSuccessListener
            }
            quizRef.collection("kunci").document("utama").get()
                .addOnSuccessListener { keyDoc ->
                    if (!keyDoc.exists()) {
                        onFailure("Kunci jawaban kuis tidak ditemukan.")
                        return@addOnSuccessListener
                    }
                    val keyRows = keyDoc.get("answers") as? List<*> ?: emptyList<Any>()
                    val mergedQuestions = publicQuiz.questions.mapIndexed { index, question ->
                        val row = keyRows.getOrNull(index) as? Map<*, *> ?: emptyMap<Any, Any>()
                        question.copy(
                            correctIndex = (row["correctIndex"] as? Number)?.toInt() ?: -1,
                            answer = row["answer"] as? String ?: "",
                            explanation = row["explanation"] as? String ?: ""
                        )
                    }
                    onSuccess(publicQuiz.copy(questions = mergedQuestions))
                }
                .addOnFailureListener { error ->
                    onFailure(error.message ?: "Gagal mengambil kunci jawaban.")
                }
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal mengambil data kuis.")
        }
    }

    /** Pengajar menyimpan nilai manual (khusus isian singkat) pada percobaan pelajar. */
    fun saveTeacherManualScores(
        classCode: String,
        quizId: String,
        studentUid: String,
        manualScores: Map<String, Int>,
        correct: Int,
        percent: Int,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank() || quizId.isBlank() || studentUid.isBlank()) {
            onFailure("Data tidak lengkap untuk menyimpan penilaian.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(code)
        val attemptRef = classRef.collection("kuis").document(quizId)
            .collection("percobaan").document(studentUid)

        db.runTransaction { transaction ->
            val classDoc = transaction.get(classRef)
            if (!classDoc.exists() || classDoc.getString("ownerUid") != uid) {
                throw IllegalStateException("Hanya pengajar pemilik kelas yang dapat menilai kuis.")
            }
            val attemptDoc = transaction.get(attemptRef)
            if (!attemptDoc.exists()) {
                throw IllegalStateException("Dokumen percobaan pelajar tidak ditemukan.")
            }
            transaction.update(
                attemptRef,
                mapOf(
                    "manualScores" to manualScores,
                    "correct" to correct,
                    "percent" to percent,
                    "gradedAt" to FieldValue.serverTimestamp(),
                    "gradedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal memperbarui nilai manual.")
        }
    }
    fun saveStudentQuizAttempt(
        classCode: String,
        quizId: String,
        answers: List<Int>,
        texts: List<String>,
        isFinished: Boolean,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank() || quizId.isBlank()) {
            onFailure("Sesi pengguna atau data kuis tidak valid.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(code)
        val attemptRef = classRef.collection("kuis").document(quizId)
            .collection("percobaan").document(uid)
        val membershipRef = db.collection("pelajar_mandiri").document(uid)
            .collection("kelas_diikuti").document(code)

        db.runTransaction { transaction ->
            val classSnapshot = transaction.get(classRef)
            val membershipSnapshot = transaction.get(membershipRef)
            val quizSnapshot = transaction.get(attemptRef.parent.parent!!)
            if (!classSnapshot.exists() || !membershipSnapshot.exists() || !quizSnapshot.exists()) {
                throw IllegalStateException("Kelas, keanggotaan, atau kuis tidak ditemukan.")
            }
            val hasEssay = quizSnapshot.exists() &&
                (quizSnapshot.get("questions") as? List<*>)?.any { (it as? Map<*, *>)?.get("type") == "isian" } ?: false
            val correctAnswers: List<Int> = if (!hasEssay) {
                val keyRef = quizSnapshot.reference.collection("kunci").document("utama")
                val keyDoc = transaction.get(keyRef)
                (keyDoc.get("answers") as? List<*>)
                    ?.mapNotNull { (it as? Map<*, *>)?.get("correctIndex") as? Number }
                    ?.map { it.toInt() }
                    ?: emptyList()
            } else {
                emptyList()
            }
            val total = maxOf(answers.size, texts.size)
            var correctCount = 0
            for (i in answers.indices) {
                if (i < correctAnswers.size && answers[i] == correctAnswers[i]) {
                    correctCount++
                }
            }
            val maxPoints = getQuestionMaxPoints(total, 0)
            val totalScore = correctCount * maxPoints
            val percent = if (total > 0) (correctCount * 100 / total) else 0
            val data = hashMapOf<String, Any>(
            "quizId" to quizId,
            "studentUid" to uid,
            "answers" to answers,
            "texts" to texts,
            "isFinished" to isFinished,
            "total" to total,
            "updatedAt" to FieldValue.serverTimestamp()
            )
            // Skor hanya ditulis saat kuis selesai; draf autosave jangan membawa nilai 0.
            if (isFinished) {
                data["correct"] = correctCount
                data["percent"] = percent
                data["finishedAt"] = FieldValue.serverTimestamp()
            }
            transaction.set(attemptRef, data)
            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal menyimpan percobaan kuis.")
        }
    }

    /** Pengajar mengambil seluruh percobaan kuis untuk menghitung nilai dan analisis. */
    fun getTeacherQuizAttempts(
        classCode: String,
        quizId: String,
        onSuccess: (List<QuizAttempt>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank() || quizId.isBlank()) {
            onFailure("Data kuis atau sesi pengguna tidak valid.")
            return
        }
        val classRef = db.collection("kelas_mandiri").document(code)
        classRef.get().addOnSuccessListener { classDoc ->
            if (!classDoc.exists() || classDoc.getString("ownerUid") != uid) {
                onFailure("Hanya pemilik kelas yang dapat melihat hasil kuis.")
                return@addOnSuccessListener
            }
            classRef.collection("kuis").document(quizId)
                .collection("percobaan").get()
                .addOnSuccessListener { snapshot ->
                    onSuccess(snapshot.documents.map { it.toQuizAttempt() })
                }
                .addOnFailureListener { error ->
                    onFailure(error.message ?: "Gagal mengambil hasil kuis.")
                }
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal memeriksa kepemilikan kelas.")
        }
    }

    /** Pelajar hanya membaca percobaannya sendiri. */
    fun getStudentQuizAttempt(
        classCode: String,
        quizId: String,
        onSuccess: (QuizAttempt?) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }
        db.collection("kelas_mandiri").document(classCode.trim().uppercase())
            .collection("kuis").document(quizId)
            .collection("percobaan").document(uid).get()
            .addOnSuccessListener { snapshot ->
                onSuccess(if (snapshot.exists()) snapshot.toQuizAttempt() else null)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil hasil pengerjaan.")
            }
    }

    /** Pengajar memantau percobaan seluruh pelajar secara real-time. */
    fun listenTeacherQuizAttempts(
        classCode: String,
        quizId: String,
        onUpdate: (List<QuizAttempt>) -> Unit,
        onError: (String) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val code = classCode.trim().uppercase()
        if (code.isBlank() || quizId.isBlank()) {
            onError("Data kuis tidak valid.")
            return null
        }
        return db.collection("kelas_mandiri").document(code)
            .collection("kuis").document(quizId)
            .collection("percobaan")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Gagal memantau percobaan kuis.")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    onUpdate(snapshot.documents.mapNotNull { it.toQuizAttempt() })
                }
            }
    }

    /** Pelajar memantau percobaan miliknya sendiri secara real-time. */
    fun listenStudentQuizAttempt(
        classCode: String,
        quizId: String,
        onUpdate: (QuizAttempt?) -> Unit,
        onError: (String) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("Silakan login kembali.")
            return null
        }
        return db.collection("kelas_mandiri").document(classCode.trim().uppercase())
            .collection("kuis").document(quizId)
            .collection("percobaan").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Gagal memantau hasil pengerjaan.")
                    return@addSnapshotListener
                }
                onUpdate(if (snapshot != null && snapshot.exists()) snapshot.toQuizAttempt() else null)
            }
    }

    fun deleteTeacherQuiz(
        classCode: String,
        quizId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }
        val classRef = db.collection("kelas_mandiri").document(classCode.trim().uppercase())
        val quizRef = classRef.collection("kuis").document(quizId)
        classRef.get().addOnSuccessListener { classDoc ->
            if (!classDoc.exists() || classDoc.getString("ownerUid") != uid) {
                onFailure("Hanya pemilik kelas yang dapat menghapus kuis.")
                return@addOnSuccessListener
            }
            val attemptsRef = quizRef.collection("percobaan")
            attemptsRef.get().addOnSuccessListener { attempts ->
                val batch = db.batch()
                attempts.documents.forEach { batch.delete(it.reference) }
                batch.delete(quizRef.collection("kunci").document("utama"))
                batch.delete(quizRef)
                batch.commit()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal menghapus kuis.")
                    }
            }.addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memeriksa percobaan kuis.")
            }
        }.addOnFailureListener { error ->
            onFailure(error.message ?: "Gagal memeriksa kelas.")
        }
    }

    /** Mendengarkan daftar kuis kelas secara real-time untuk pelajar. */
    fun listenClassQuizzes(
        classCode: String,
        onUpdate: (List<Quiz>) -> Unit,
        onError: (String) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val code = classCode.trim().uppercase()
        if (code.isBlank()) {
            onError("Kode kelas tidak valid.")
            return null
        }
        return db.collection("kelas_mandiri").document(code)
            .collection("kuis")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Gagal mendengarkan pembaruan kuis.")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val quizzes = snapshot.documents.mapNotNull { it.toPublicQuiz() }.sortedBy { it.createdAt }
                    onUpdate(quizzes)
                }
            }
    }

    /** Mendengarkan daftar kuis kelas secara real-time untuk pengajar (beserta kunci atau info pendukung). */
    fun listenTeacherQuizzes(
        classCode: String,
        onUpdate: (List<Quiz>) -> Unit,
        onError: (String) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val uid = FirebaseAuthManager.currentUser?.uid
        val code = classCode.trim().uppercase()
        if (uid.isNullOrBlank() || code.isBlank()) {
            onError("Sesi atau kode kelas tidak valid.")
            return null
        }
        return db.collection("kelas_mandiri").document(code)
            .collection("kuis")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Gagal mendengarkan kuis pengajar.")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val quizzes = snapshot.documents.mapNotNull { it.toPublicQuiz() }.sortedBy { it.createdAt }
                    onUpdate(quizzes)
                }
            }
    }

    /** Simpan pesan diskusi kelas mandiri. id pesan dibuat di sisi klien. */
    fun saveClassDiskusiMessage(
        classCode: String,
        messageId: String,
        senderUid: String,
        senderName: String,
        role: String,
        text: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val code = classCode.trim().uppercase()
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }
        if (uid != senderUid) {
            onFailure("UID pengirim tidak sesuai dengan sesi Firebase.")
            return
        }
        if (text.isBlank()) {
            onFailure("Pesan kosong.")
            return
        }

        val data = hashMapOf(
            "id" to messageId,
            "classCode" to code,
            "senderUid" to uid,
            "senderName" to senderName.trim(),
            "role" to role,
            "text" to text,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("kelas_mandiri").document(code)
            .collection("diskusi").document(messageId)
            .set(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengirim pesan diskusi.")
            }
    }

    /** Mendengarkan pesan diskusi kelas mandiri secara real-time. */
    fun listenClassDiskusi(
        classCode: String,
        onUpdate: (List<DiscussionMessage>) -> Unit,
        onError: (String) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val code = classCode.trim().uppercase()
        if (code.isBlank()) {
            onError("Kode kelas tidak valid.")
            return null
        }
        return db.collection("kelas_mandiri").document(code)
            .collection("diskusi")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Gagal mendengarkan diskusi kelas.")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val messages = snapshot.documents.map { doc ->
                    DiscussionMessage(
                        id = doc.id,
                        classCode = doc.getString("classCode") ?: code,
                        role = doc.getString("role").orEmpty(),
                        sender = doc.getString("senderName").orEmpty(),
                        text = doc.getString("text").orEmpty(),
                        at = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        senderUid = doc.getString("senderUid").orEmpty()
                    )
                }.sortedBy { it.at }
                onUpdate(messages)
            }
    }

    /**
     * Async cek akses diskusi kelas mandiri: pengajar harus pemilik kelas,
     * pelajar harus punya dokumen keanggotaan. Dipakai sebagai guard UI;
     * Firestore Rules tetap pengaman utama.
     */
    fun checkClassDiscussionAccess(
        uid: String,
        classCode: String,
        isTeacher: Boolean,
        onResult: (allowed: Boolean, definitive: Boolean) -> Unit
    ) {
        val code = classCode.trim().uppercase()
        if (uid.isBlank() || code.isBlank()) {
            onResult(false, true)
            return
        }
        if (isTeacher) {
            db.collection("kelas_mandiri").document(code).get()
                .addOnSuccessListener { snap ->
                    onResult(snap.exists() && snap.getString("ownerUid") == uid, true)
                }
                .addOnFailureListener { onResult(true, false) }
        } else {
            db.collection("pelajar_mandiri").document(uid)
                .collection("kelas_diikuti").document(code)
                .get()
                .addOnSuccessListener { onResult(it.exists(), true) }
                .addOnFailureListener { onResult(true, false) }
        }
    }

}

private fun DocumentSnapshot.toStudentSubmission(taskId: String): StudentSubmissionDto {
    val rawFiles = get("files")
    val filePaths = when (rawFiles) {
        is List<*> -> rawFiles.filterIsInstance<String>().filter { it.isNotBlank() }
        is String -> rawFiles.split("|").map { it.trim() }.filter { it.isNotBlank() }
        else -> emptyList()
    }
    val fileNames = (get("fileNames") as? List<*>)
        ?.filterIsInstance<String>()?.filter { it.isNotBlank() }
        .orEmpty()
    val timestamp = getTimestamp("submittedAt")?.toDate()?.time
        ?: getLong("submittedAt")
        ?: 0L
    return StudentSubmissionDto(
        uid = getString("studentUid") ?: id,
        taskId = taskId,
        answer = getString("answer").orEmpty(),
        files = filePaths,
        fileNames = fileNames,
        submittedAt = timestamp,
        score = getLong("score")?.toInt(),
        feedback = getString("feedback").orEmpty(),
        studentName = getString("studentName").orEmpty()
    )
}

data class StudentSubmissionDto(
    val uid: String,
    val taskId: String,
    val answer: String,
    val files: List<String>,
    val submittedAt: Long,
    val fileNames: List<String> = emptyList(),
    val score: Int? = null,
    val feedback: String = "",
    val studentName: String = ""
)