package com.example.projectmobile

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object FirebaseManager {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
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

            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "nama" to nama.trim(),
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

            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "nama" to nama.trim(),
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

            val userData = hashMapOf<String, Any>(
                "uid" to uid,
                "nama" to nama.trim(),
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

        val profile = hashMapOf(
            "uid" to uid,
            "nama" to nama.trim(),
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
                                    val profile = hashMapOf(
                                        "uid" to uid,
                                        "nama" to nama.trim(),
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

        if (
            teacherClass.code.isBlank() ||
            teacherClass.name.isBlank() ||
            teacherClass.topic.isBlank() ||
            teacherClass.category.isBlank() ||
            teacherClass.level.isBlank() ||
            (
                teacherClass.capacity != TeacherClassStore.CAPACITY_UNLIMITED &&
                    (teacherClass.capacity !in 5..200 || teacherClass.capacity % 5 != 0)
            )
        ) {
            onFailure("Data kelas tidak valid. Periksa kembali informasi kelas.")
            return
        }

        val classRef = db.collection("kelas_mandiri")
            .document(teacherClass.code)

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
            "createdAt" to FieldValue.serverTimestamp()
        )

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
     * Mengambil seluruh kelas mandiri milik pengajar yang sedang login.
     * Firestore menjadi sumber data utama; hasilnya akan dicache oleh pemanggil.
     */
    fun getTeacherClasses(
        onSuccess: (List<TeacherClass>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        db.collection("kelas_mandiri")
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
                            participantCount = document.getLong("participantCount")?.toInt() ?: 0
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
     * Mencari kelas mandiri di Firestore.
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

        db.collection("kelas_mandiri")
            .document(normalizedCode)
            .get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kode kelas tidak ditemukan.")
                    return@addOnSuccessListener
                }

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
                        type = ClassStore.TYPE_MANDIRI,
                        description = description.ifBlank {
                            "Kelas mandiri $className."
                        },
                        iconRes = TeacherClassStore.iconFor(topic),
                        nextMeeting = "Belum ada materi",
                        schedule = "Belum dijadwalkan"
                    )
                )
            }
            .addOnFailureListener { error ->
                onFailure(
                    error.message ?: "Gagal mencari kelas di server."
                )
            }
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

        val classRef = db.collection("kelas_mandiri")
            .document(normalizedCode)

        val memberRef = db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")
            .document(normalizedCode)

        db.runTransaction { transaction ->
            val classSnapshot = transaction.get(classRef)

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
                type = ClassStore.TYPE_MANDIRI,
                description = description.ifBlank {
                    "Kelas mandiri $className."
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
                    db.collection("kelas_mandiri")
                        .document(code.trim().uppercase())
                        .get()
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
                                classes.add(
                                    ClassInfo(
                                        code = code,
                                        name = name,
                                        teacher = teacher,
                                        field = topic,
                                        participants = (classDocument.getLong("participantCount") ?: 0L).toInt(),
                                        type = ClassStore.TYPE_MANDIRI,
                                        description = description.ifBlank {
                                            "Kelas mandiri $name."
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

        val classRef = db.collection("kelas_mandiri")
            .document(normalizedCode)

        classRef.get()
            .addOnSuccessListener { classSnapshot ->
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

        val classRef = db.collection("kelas_mandiri")
            .document(normalizedCode)

        val memberRef = db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")
            .document(normalizedCode)

        db.runTransaction { transaction ->
            val classSnapshot = transaction.get(classRef)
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
                        fileSize = document.getLong("fileSize") ?: 0L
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

    // ------------------------------------------------------------ Tugas Mandiri

    data class TaskMigrationReport(
        val created: Int = 0,
        val skipped: Int = 0,
        val conflicts: Int = 0,
        val unverified: Int = 0
    )

    private fun parseTeacherTask(
        document: DocumentSnapshot,
        normalizedClassCode: String
    ): TeacherTask? {
        val id = document.getString("id") ?: document.id
        val classCode = (document.getString("classCode") ?: normalizedClassCode).trim().uppercase()
        val title = document.getString("title").orEmpty()
        if (id.isBlank() || classCode.isBlank() || title.isBlank()) return null

        val createdAt = document.getTimestamp("createdAt")?.toDate()?.time
            ?: document.getLong("createdAt")
            ?: return null

        val deadlineMillis = document.getTimestamp("deadlineMillis")?.toDate()?.time
            ?: document.getLong("deadlineMillis")
            ?: 0L

        return TeacherTask(
            id = id,
            classCode = classCode,
            title = title,
            instructions = document.getString("instructions").orEmpty(),
            deadlineMillis = deadlineMillis,
            createdAt = createdAt,
            meeting = (document.getLong("meeting") ?: 0L).toInt(),
            attachmentName = document.getString("attachmentName").orEmpty(),
            ownerUid = document.getString("ownerUid").orEmpty()
        )
    }

    private fun taskToMap(task: TeacherTask, createdAtValue: Any): HashMap<String, Any> {
        return hashMapOf(
            "id" to task.id,
            "classCode" to task.classCode,
            "title" to task.title,
            "instructions" to task.instructions,
            "deadlineMillis" to task.deadlineMillis,
            "createdAt" to createdAtValue,
            "meeting" to task.meeting,
            "attachmentName" to task.attachmentName,
            "ownerUid" to task.ownerUid
        )
    }

    private fun isTaskEquivalent(existing: TeacherTask, incoming: TeacherTask): Boolean {
        return existing.id == incoming.id &&
            existing.classCode.equals(incoming.classCode, ignoreCase = true) &&
            existing.title == incoming.title &&
            existing.instructions == incoming.instructions &&
            existing.deadlineMillis == incoming.deadlineMillis &&
            existing.createdAt == incoming.createdAt &&
            existing.meeting == incoming.meeting &&
            existing.attachmentName == incoming.attachmentName &&
            existing.ownerUid == incoming.ownerUid
    }

    /** Membuat tugas baru di Firestore setelah memvalidasi kepemilikan kelas. */
    fun createTeacherTask(
        classCode: String,
        task: TeacherTask,
        onSuccess: (TeacherTask) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }
        if (task.id.isBlank() || task.title.isBlank()) {
            onFailure("Data tugas tidak lengkap.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(normalizedCode)
        val taskRef = classRef.collection("tugas").document(task.id)

        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan di server.")
                    return@addOnSuccessListener
                }
                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Anda tidak memiliki izin mengelola tugas kelas ini.")
                    return@addOnSuccessListener
                }

                val payload = taskToMap(
                    task.copy(classCode = normalizedCode, ownerUid = uid),
                    FieldValue.serverTimestamp()
                )

                taskRef.set(payload)
                    .addOnSuccessListener {
                        taskRef.get()
                            .addOnSuccessListener { saved ->
                                val parsed = parseTeacherTask(saved, normalizedCode)
                                if (parsed == null) {
                                    onFailure("Tugas tersimpan, tetapi data server tidak valid. Muat ulang daftar tugas.")
                                    return@addOnSuccessListener
                                }
                                onSuccess(parsed)
                            }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Tugas tersimpan, tetapi gagal memuat ulang data.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal menyimpan tugas ke server.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memverifikasi kepemilikan kelas.")
            }
    }

    /** Memperbarui tugas di Firestore setelah memvalidasi kepemilikan kelas. */
    fun updateTeacherTask(
        classCode: String,
        task: TeacherTask,
        onSuccess: (TeacherTask) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank() || task.id.isBlank()) {
            onFailure("Data tugas tidak valid.")
            return
        }
        if (task.title.isBlank()) {
            onFailure("Judul tugas wajib diisi.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(normalizedCode)
        val taskRef = classRef.collection("tugas").document(task.id)

        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan di server.")
                    return@addOnSuccessListener
                }
                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Anda tidak memiliki izin mengelola tugas kelas ini.")
                    return@addOnSuccessListener
                }

                taskRef.get()
                    .addOnSuccessListener { existing ->
                        if (!existing.exists()) {
                            onFailure("Tugas tidak ditemukan di server.")
                            return@addOnSuccessListener
                        }
                        val existingOwner = existing.getString("ownerUid").orEmpty()
                        val existingClass = existing.getString("classCode").orEmpty()
                        if (existingOwner.isNotBlank() && existingOwner != uid) {
                            onFailure("Anda tidak memiliki izin mengubah tugas ini.")
                            return@addOnSuccessListener
                        }
                        if (existingClass.isNotBlank() && !existingClass.equals(normalizedCode, ignoreCase = true)) {
                            onFailure("Data kelas tugas tidak konsisten.")
                            return@addOnSuccessListener
                        }

                        val createdAtValue: Any = existing.getTimestamp("createdAt")
                            ?: existing.getLong("createdAt")
                            ?: com.google.firebase.Timestamp(java.util.Date(task.createdAt))

                        val payload = taskToMap(
                            task.copy(classCode = normalizedCode, ownerUid = uid, createdAt = task.createdAt),
                            createdAtValue
                        )

                        taskRef.set(payload)
                            .addOnSuccessListener {
                                taskRef.get()
                                    .addOnSuccessListener { saved ->
                                        val parsed = parseTeacherTask(saved, normalizedCode)
                                        if (parsed == null) {
                                            onFailure("Tugas diperbarui, tetapi data server tidak valid. Muat ulang daftar tugas.")
                                            return@addOnSuccessListener
                                        }
                                        onSuccess(parsed)
                                    }
                                    .addOnFailureListener { error ->
                                        onFailure(error.message ?: "Tugas diperbarui, tetapi gagal memuat ulang data.")
                                    }
                            }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Gagal memperbarui tugas di server.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memeriksa tugas di server.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memverifikasi kepemilikan kelas.")
            }
    }

    /** Menghapus tugas di Firestore setelah memvalidasi kepemilikan kelas. */
    fun deleteTeacherTask(
        classCode: String,
        taskId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        val normalizedCode = classCode.trim().uppercase()
        val normalizedTaskId = taskId.trim()
        if (normalizedCode.isBlank() || normalizedTaskId.isBlank()) {
            onFailure("Data tugas tidak valid.")
            return
        }

        val classRef = db.collection("kelas_mandiri").document(normalizedCode)
        val taskRef = classRef.collection("tugas").document(normalizedTaskId)

        classRef.get()
            .addOnSuccessListener { classSnapshot ->
                if (!classSnapshot.exists()) {
                    onFailure("Kelas tidak ditemukan di server.")
                    return@addOnSuccessListener
                }
                if (classSnapshot.getString("ownerUid") != uid) {
                    onFailure("Anda tidak memiliki izin menghapus tugas kelas ini.")
                    return@addOnSuccessListener
                }

                taskRef.get()
                    .addOnSuccessListener { existing ->
                        if (!existing.exists()) {
                            // Dokumen sudah tidak ada; anggap sinkron.
                            onSuccess()
                            return@addOnSuccessListener
                        }
                        val existingOwner = existing.getString("ownerUid").orEmpty()
                        if (existingOwner.isNotBlank() && existingOwner != uid) {
                            onFailure("Anda tidak memiliki izin menghapus tugas ini.")
                            return@addOnSuccessListener
                        }
                        taskRef.delete()
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { error ->
                                onFailure(error.message ?: "Gagal menghapus tugas di server.")
                            }
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal memeriksa tugas di server.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal memverifikasi kepemilikan kelas.")
            }
    }

    /** Mengambil tugas satu kelas dari Firestore. */
    fun getTeacherTasks(
        classCode: String,
        onSuccess: (List<TeacherTask>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val normalizedCode = classCode.trim().uppercase()
        if (normalizedCode.isBlank()) {
            onFailure("Kode kelas tidak valid.")
            return
        }

        db.collection("kelas_mandiri")
            .document(normalizedCode)
            .collection("tugas")
            .get()
            .addOnSuccessListener { snapshot ->
                val tasks = snapshot.documents.mapNotNull { parseTeacherTask(it, normalizedCode) }
                    .sortedBy { it.createdAt }
                onSuccess(tasks)
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil tugas dari server.")
            }
    }

    /**
     * Mengambil semua tugas dari kelas Mandiri yang benar-benar diikuti pelajar login.
     * Sumber keanggotaan utama: pelajar_mandiri/{uid}/kelas_diikuti.
     */
    fun getJoinedClassTasks(
        onSuccess: (List<TeacherTask>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onFailure("Silakan login kembali.")
            return
        }

        db.collection("pelajar_mandiri")
            .document(uid)
            .collection("kelas_diikuti")
            .get()
            .addOnSuccessListener { snapshot ->
                val codes = snapshot.documents.mapNotNull { doc ->
                    (doc.getString("classCode") ?: doc.id).trim().uppercase().takeIf { it.isNotBlank() }
                }.distinct()

                if (codes.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }

                val taskFetches = codes.map { code ->
                    db.collection("kelas_mandiri")
                        .document(code)
                        .collection("tugas")
                        .get()
                }

                Tasks.whenAllSuccess<com.google.firebase.firestore.QuerySnapshot>(taskFetches)
                    .addOnSuccessListener { snapshots ->
                        val all = mutableListOf<TeacherTask>()
                        snapshots.forEachIndexed { index, qs ->
                            val code = codes[index]
                            qs.documents.mapNotNullTo(all) { parseTeacherTask(it, code) }
                        }
                        onSuccess(all.sortedBy { it.createdAt })
                    }
                    .addOnFailureListener { error ->
                        onFailure(error.message ?: "Gagal mengambil tugas kelas yang diikuti.")
                    }
            }
            .addOnFailureListener { error ->
                onFailure(error.message ?: "Gagal mengambil daftar kelas yang diikuti.")
            }
    }

    /**
     * Migrasi tugas lokal lama ke Firestore (idempoten, create-if-absent).
     * Tidak menghapus/menimpa cache lokal. Memanggil callback setelah semua diproses.
     */
    fun migrateLocalTasks(
        context: android.content.Context,
        onComplete: (TaskMigrationReport) -> Unit
    ) {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onComplete(TaskMigrationReport())
            return
        }

        val localTasks = TeacherClassStore.tasksForMigration(context)
        if (localTasks.isEmpty()) {
            onComplete(TaskMigrationReport())
            return
        }

        // Kelompokkan per kelas untuk verifikasi owner sekali per kelas.
        val byClass = localTasks.groupBy { it.classCode.trim().uppercase() }
        val classCodes = byClass.keys.toList()

        val ownerChecks = classCodes.map { code ->
            db.collection("kelas_mandiri").document(code).get()
        }

        Tasks.whenAllSuccess<DocumentSnapshot>(ownerChecks)
            .addOnSuccessListener { classSnapshots ->
                val ownerByCode = mutableMapOf<String, String?>()
                classSnapshots.forEachIndexed { index, snap ->
                    val code = classCodes[index]
                    ownerByCode[code] = if (snap.exists()) snap.getString("ownerUid") else null
                }

                // Siapkan daftar tugas yang lolos verifikasi kepemilikan.
                val toMigrate = mutableListOf<TeacherTask>()
                var unverified = 0
                for ((code, tasks) in byClass) {
                    val ownerUid = ownerByCode[code]
                    if (ownerUid.isNullOrBlank() || ownerUid != uid) {
                        unverified += tasks.size
                        continue
                    }
                    for (t in tasks) {
                        val normalized = t.copy(classCode = code, ownerUid = uid)
                        toMigrate.add(normalized)
                    }
                }

                if (toMigrate.isEmpty()) {
                    onComplete(TaskMigrationReport(unverified = unverified))
                    return@addOnSuccessListener
                }

                migrateTaskQueue(
                    tasks = toMigrate,
                    index = 0,
                    created = 0,
                    skipped = 0,
                    conflicts = 0,
                    unverified = unverified,
                    onComplete = onComplete
                )
            }
            .addOnFailureListener {
                // Gagal verifikasi kelas; jangan migrasi apapun.
                onComplete(TaskMigrationReport(unverified = localTasks.size))
            }
    }

    private fun migrateTaskQueue(
        tasks: List<TeacherTask>,
        index: Int,
        created: Int,
        skipped: Int,
        conflicts: Int,
        unverified: Int,
        onComplete: (TaskMigrationReport) -> Unit
    ) {
        if (index >= tasks.size) {
            onComplete(
                TaskMigrationReport(
                    created = created,
                    skipped = skipped,
                    conflicts = conflicts,
                    unverified = unverified
                )
            )
            return
        }

        val task = tasks[index]
        val taskRef = db.collection("kelas_mandiri")
            .document(task.classCode)
            .collection("tugas")
            .document(task.id)

        db.runTransaction { transaction ->
            val existing = transaction.get(taskRef)
            if (!existing.exists()) {
                val payload = taskToMap(task, com.google.firebase.Timestamp(java.util.Date(task.createdAt)))
                payload["migratedAt"] = FieldValue.serverTimestamp()
                transaction.set(taskRef, payload)
                "created"
            } else {
                val existingParsed = parseTeacherTask(existing, task.classCode)
                if (existingParsed != null && isTaskEquivalent(existingParsed, task)) {
                    "skipped"
                } else {
                    "conflict"
                }
            }
        }.addOnSuccessListener { result ->
            when (result) {
                "created" -> migrateTaskQueue(tasks, index + 1, created + 1, skipped, conflicts, unverified, onComplete)
                "skipped" -> migrateTaskQueue(tasks, index + 1, created, skipped + 1, conflicts, unverified, onComplete)
                else -> migrateTaskQueue(tasks, index + 1, created, skipped, conflicts + 1, unverified, onComplete)
            }
        }.addOnFailureListener {
            // Gagal pada satu tugas (mis. jaringan); jangan menimpa, lanjutkan sisanya sebagai konflik/tidak diproses aman.
            migrateTaskQueue(tasks, index + 1, created, skipped, conflicts + 1, unverified, onComplete)
        }
    }

}
