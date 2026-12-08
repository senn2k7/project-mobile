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

}
