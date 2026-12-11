package com.example.projectmobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

data class ClassInfo(
    val code: String,
    val name: String,
    val teacher: String,
    val field: String,
    val participants: Int,
    val type: String,
    val description: String,
    val iconRes: Int,
    val nextMeeting: String,
    val schedule: String
)

data class Meeting(
    val number: Int,
    val title: String,
    val materials: Int,
    val date: String,
    val description: String = "",
    val fileName: String = "",
    val custom: Boolean = false,
    val materialId: String = "",
    val filePath: String = "",
    val mimeType: String = "",
    val fileSize: Long = 0L
)

/**
 * Data kelas untuk pelajar.
 * Daftar kelas di bawah masih DATA CONTOH sampai terhubung ke server.
 * Kelas mandiri yang diikuti disimpan di perangkat.
 */
object ClassStore {

    const val TYPE_INSTITUSI = "Institusi"
    const val TYPE_MANDIRI = "Mandiri"

    private const val PREFS = "class_prefs"
    private const val KEY_JOINED = "joined_codes"
    private const val KEY_DONE = "done_meetings"
    private const val KEY_CLOUD_MEETINGS_PREFIX = "cloud_meetings_"

    private val institusiClasses = listOf(
        ClassInfo(
            "PM-2025-ABC1", "Pemrograman Mobile", "Dr. Budi Santoso", "Teknologi Informasi", 32,
            TYPE_INSTITUSI,
            "Mata kuliah ini membahas konsep dasar pemrograman mobile menggunakan Android Studio, mulai dari pengenalan hingga pembuatan aplikasi sederhana.",
            R.drawable.ic_code, "Pertemuan 2: UI Android", "Besok, 10:00"
        ),
        ClassInfo(
            "SC-2025-ABC2", "Sistem Cerdas", "Dr. Rina Wati", "Informatika", 28,
            TYPE_INSTITUSI,
            "Mata kuliah ini memperkenalkan konsep kecerdasan buatan, representasi pengetahuan, dan penerapannya pada sistem cerdas.",
            R.drawable.ic_chip, "Pertemuan 1: Pengenalan AI", "Jumat, 08:00"
        ),
        ClassInfo(
            "BD-2025-ABC3", "Basis Data", "Dr. Ahmad Fauzi", "Sistem Informasi", 26,
            TYPE_INSTITUSI,
            "Mata kuliah ini membahas perancangan basis data relasional, normalisasi, dan penggunaan SQL.",
            R.drawable.ic_database, "Pertemuan 3: Normalisasi", "Sabtu, 10:00"
        )
    )

    // Kelas yang bisa diikuti lewat kode (contoh). Kode contoh: PM-2025-AB31
    private val joinable = listOf(
        ClassInfo(
            "PM-2025-AB31", "Pemrograman Mobile", "Budi Santoso", "Pemrograman Mobile", 28,
            TYPE_MANDIRI,
            "Kelas mandiri untuk belajar dasar pemrograman mobile menggunakan Android Studio bersama pengajar.",
            R.drawable.ic_code, "Pertemuan 1: Pengenalan Android Studio", "Belum dijadwalkan"
        )
    )

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

    private fun cloudMeetingsKey(code: String): String =
        KEY_CLOUD_MEETINGS_PREFIX + code.trim().uppercase()

    /** Mencari kelas dari kode. TODO: ganti dengan permintaan ke server. */
    fun find(code: String): ClassInfo? =
        joinable.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }

    fun joined(ctx: Context): List<ClassInfo> {
        val codes = (sp(ctx).getStringSet(KEY_JOINED, emptySet()) ?: emptySet())
            .map { it.trim().uppercase() }
            .toSet()

        val sample = joinable.filter { it.code.uppercase() in codes }
        val own = TeacherClassStore.all(ctx)
            .filter { it.code.uppercase() in codes }
            .map { fromTeacher(ctx, it) }
        val cached = JoinedClassStore.all(ctx)
            .filter { it.code.uppercase() in codes }

        // Data Firestore diprioritaskan daripada salinan kelas lokal.
        return (sample + cached + own)
            .distinctBy { it.code.uppercase() }
            .sortedBy { it.name }
    }

    fun isJoined(ctx: Context, code: String): Boolean =
        joined(ctx).any { it.code.equals(code.trim(), ignoreCase = true) }

    fun join(ctx: Context, code: String) {
        val set = (sp(ctx).getStringSet(KEY_JOINED, emptySet()) ?: emptySet()).toMutableSet()
        set.add(code.trim().uppercase())
        sp(ctx).edit().putStringSet(KEY_JOINED, set).apply()
    }

    fun join(ctx: Context, info: ClassInfo) {
        JoinedClassStore.save(ctx, info)
        join(ctx, info.code)
    }

    /**
     * Menyamakan daftar kelas mandiri lokal dengan keanggotaan dari Firestore.
     */
    fun syncCloudJoined(ctx: Context, classes: List<ClassInfo>) {
        JoinedClassStore.replaceCloud(ctx, classes)

        val currentCodes = (
            sp(ctx).getStringSet(KEY_JOINED, emptySet()) ?: emptySet()
        )

        // Pertahankan kelas contoh yang masih diikuti.
        val sampleCodes = currentCodes.filter {
            find(it) != null
        }

        // Pertahankan kelas lokal yang sebelumnya sudah diikuti.
        val localTeacherCodes = currentCodes.filter {
            TeacherClassStore.byCode(ctx, it) != null
        }

        // Tambahkan keanggotaan terbaru dari Firestore.
        val cloudCodes = classes.map {
            it.code.trim().uppercase()
        }

        val updatedCodes = (
            sampleCodes + localTeacherCodes + cloudCodes
        ).map { it.trim().uppercase() }.filter { it.isNotBlank() }.toSet()

        sp(ctx).edit()
            .putStringSet(KEY_JOINED, updatedCodes)
            .apply()

        currentCodes
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() && it !in updatedCodes }
            .forEach { clearCloudMeetings(ctx, it) }

        sp(ctx).all.keys
            .filter { it.startsWith(KEY_CLOUD_MEETINGS_PREFIX) }
            .forEach { key ->
                val cachedCode = key.removePrefix(KEY_CLOUD_MEETINGS_PREFIX).trim().uppercase()
                if (cachedCode.isBlank() || cachedCode !in updatedCodes) {
                    clearCloudMeetings(ctx, cachedCode)
                }
            }
    }

    /**
     * Menyimpan daftar pertemuan/materi hasil sinkronisasi Firestore untuk suatu kelas.
     */
    fun syncCloudMeetings(ctx: Context, code: String, meetings: List<Meeting>) {
        val normalizedCode = code.trim().uppercase()
        if (normalizedCode.isBlank()) return

        val arr = JSONArray()
        for (m in meetings.sortedBy { it.number }) {
            arr.put(
                JSONObject().apply {
                    put("number", m.number)
                    put("title", m.title)
                    put("materials", m.materials)
                    put("date", m.date)
                    put("description", m.description)
                    put("fileName", m.fileName)
                    put("custom", m.custom)
                    put("materialId", m.materialId)
                    put("filePath", m.filePath)
                    put("mimeType", m.mimeType)
                    put("fileSize", m.fileSize)
                }
            )
        }

        sp(ctx).edit()
            .putString(cloudMeetingsKey(normalizedCode), arr.toString())
            .apply()
    }

    private fun hasCloudMeetingsCache(ctx: Context, code: String): Boolean {
        val normalizedCode = code.trim().uppercase()
        if (normalizedCode.isBlank()) return false
        return sp(ctx).contains(cloudMeetingsKey(normalizedCode))
    }

    private fun cloudMeetings(ctx: Context, code: String): List<Meeting> {
        val normalizedCode = code.trim().uppercase()
        if (normalizedCode.isBlank()) return emptyList()

        val raw = sp(ctx).getString(cloudMeetingsKey(normalizedCode), null) ?: return emptyList()
        val out = mutableListOf<Meeting>()

        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val number = o.optInt("number", 0)
                val title = o.optString("title", "")
                if (number <= 0 || title.isBlank()) continue

                out.add(
                    Meeting(
                        number = number,
                        title = title,
                        materials = o.optInt("materials", 1).coerceAtLeast(1),
                        date = o.optString("date", ""),
                        description = o.optString("description", ""),
                        fileName = o.optString("fileName", ""),
                        custom = o.optBoolean("custom", true),
                        materialId = o.optString("materialId", ""),
                        filePath = o.optString("filePath", ""),
                        mimeType = o.optString("mimeType", ""),
                        fileSize = o.optLong("fileSize", 0L)
                    )
                )
            }
        } catch (_: Exception) {
            // Cache rusak: abaikan.
        }

        return out.sortedBy { it.number }
    }

    private fun clearCloudMeetings(ctx: Context, code: String) {
        val normalizedCode = code.trim().uppercase()
        if (normalizedCode.isBlank()) return
        sp(ctx).edit().remove(cloudMeetingsKey(normalizedCode)).apply()
    }

    /**
     * Menyinkronkan daftar kelas mandiri yang diikuti pelajar sekaligus daftar pertemuan/materi
     * tiap kelas dari Firestore ke cache lokal ClassStore secara paralel.
     */
    fun syncJoinedClassesWithMaterials(
        ctx: Context,
        onClassesSynced: (List<ClassInfo>) -> Unit = {},
        onComplete: (List<ClassInfo>) -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val appCtx = ctx.applicationContext

        FirebaseManager.getJoinedTeacherClasses(
            onSuccess = { classes ->
                syncCloudJoined(appCtx, classes)
                onClassesSynced(classes)

                if (classes.isEmpty()) {
                    onComplete(classes)
                    return@getJoinedTeacherClasses
                }

                val remaining = AtomicInteger(classes.size * 2)
                for (info in classes) {
                val finishOne = {
                if (remaining.decrementAndGet() == 0) onComplete(classes)
                }
                val loadTasks = {
                FirebaseManager.getClassTasks(
                classCode = info.code,
                onSuccess = { tasks ->
                TaskStore.syncCloudTasks(appCtx, info.code, tasks)
                finishOne()
                },
                onFailure = { finishOne() }
                )
                Unit
                }
                val loadQuizzes = {
                FirebaseManager.getClassQuizzes(
                classCode = info.code,
                onSuccess = { quizzes ->
                QuizStore.replaceQuizzesWithCloud(appCtx, info.code, quizzes)
                finishOne()
                },
                onFailure = { finishOne() }
                )
                Unit
                }
                FirebaseManager.getClassMaterials(
                classCode = info.code,
                onSuccess = { meetings ->
                syncCloudMeetings(appCtx, info.code, meetings)
                loadTasks()
                loadQuizzes()
                },
                onFailure = {
                // Pertahankan cache lokal kelas ini jika pemuatan materi gagal.
                loadTasks()
                loadQuizzes()
                }
                )
                }
            },
            onFailure = { message ->
                onFailure(message)
            }
        )
    }

    fun leave(ctx: Context, code: String) {
        val normalizedCode = code.trim()
        val set = (sp(ctx).getStringSet(KEY_JOINED, emptySet()) ?: emptySet())
            .filterNot { it.equals(normalizedCode, ignoreCase = true) }
            .toMutableSet()

        sp(ctx).edit().putStringSet(KEY_JOINED, set).apply()
        JoinedClassStore.remove(ctx, normalizedCode)
        clearCloudMeetings(ctx, normalizedCode)
        TaskStore.clearCloudTasks(ctx, normalizedCode)
    }

    /** Kelas yang ditampilkan sesuai mode pembelajaran. */
    fun classesFor(ctx: Context, mode: String): List<ClassInfo> =
        if (mode == ModePembelajaranActivity.MODE_INSTITUSI) institusiClasses else joined(ctx)

    fun byCode(code: String): ClassInfo? =
        (institusiClasses + joinable).firstOrNull { it.code == code }

    // ------------------------------------------------- Kelas buatan pengajar

    /** Kelas mandiri buatan pengajar (di perangkat ini) dalam bentuk ClassInfo. */
    private fun fromTeacher(ctx: Context, t: TeacherClass): ClassInfo {
        val first = TeacherClassStore.materials(ctx, t.code).firstOrNull()
        return ClassInfo(
            code = t.code,
            name = t.name,
            teacher = ProfileStore.get(ctx, PilihPeranActivity.ROLE_PENGAJAR, ModePembelajaranActivity.MODE_MANDIRI, ProfileStore.NAMA),
            field = t.topic,
            participants = 1,
            type = TYPE_MANDIRI,
            description = t.description.ifBlank { "Kelas mandiri ${t.name}." },
            iconRes = TeacherClassStore.iconFor(t.topic),
            nextMeeting = if (first != null) "Pertemuan 1: ${first.title}" else "Belum ada materi",
            schedule = "Belum dijadwalkan"
        )
    }

    /** Mencari kelas dari kode, termasuk kelas buatan pengajar di perangkat ini. */
    fun find(ctx: Context, code: String): ClassInfo? =
        find(code)
            ?: JoinedClassStore.byCode(ctx, code)
            ?: TeacherClassStore.byCode(ctx, code.trim())?.let { fromTeacher(ctx, it) }

    fun byCode(ctx: Context, code: String): ClassInfo? =
        JoinedClassStore.byCode(ctx, code)
            ?: byCode(code)
            ?: TeacherClassStore.byCode(ctx, code.trim())?.let { fromTeacher(ctx, it) }

    fun meetings(ctx: Context, info: ClassInfo): List<Meeting> {
        if (info.type == TYPE_MANDIRI) {
            if (joinable.any { it.code.equals(info.code, ignoreCase = true) }) {
                return sampleMeetings(info)
            }
            if (hasCloudMeetingsCache(ctx, info.code)) {
                return cloudMeetings(ctx, info.code)
            }
            val own = TeacherClassStore.byCode(ctx, info.code)
            if (own != null) {
                return TeacherClassStore.materials(ctx, own.code).mapIndexed { i, m ->
                    Meeting(i + 1, m.title, 1, TeacherClassStore.formatDate(m.createdAt), m.description, m.fileName, true)
                }
            }
            return emptyList()
        }

        val own = TeacherClassStore.byCode(ctx, info.code)
        if (own != null) {
            return TeacherClassStore.materials(ctx, own.code).mapIndexed { i, m ->
                Meeting(i + 1, m.title, 1, TeacherClassStore.formatDate(m.createdAt), m.description, m.fileName, true)
            }
        }
        return meetings(info)
    }

    fun totalMaterials(ctx: Context, info: ClassInfo): Int = meetings(ctx, info).sumOf { it.materials }

    // ----------------------------------------------------------- Pertemuan

    fun meetings(info: ClassInfo): List<Meeting> {
        // Kelas mandiri dari server belum punya pertemuan di perangkat pelajar: jangan tampilkan data contoh.
        if (info.type == TYPE_MANDIRI && joinable.none { it.code.equals(info.code, ignoreCase = true) }) {
            return emptyList()
        }
        return sampleMeetings(info)
    }

    private fun sampleMeetings(info: ClassInfo): List<Meeting> = when (info.name) {
        "Sistem Cerdas" -> listOf(
            Meeting(1, "Pengenalan AI", 3, "13 Mei 2025"),
            Meeting(2, "Representasi Pengetahuan", 4, "20 Mei 2025"),
            Meeting(3, "Pencarian dan Heuristik", 3, "27 Mei 2025")
        )
        "Basis Data" -> listOf(
            Meeting(1, "Konsep Basis Data", 3, "14 Mei 2025"),
            Meeting(2, "Model ER", 4, "21 Mei 2025"),
            Meeting(3, "Normalisasi", 3, "28 Mei 2025")
        )
        else -> listOf(
            Meeting(1, "Pengenalan Android Studio", 3, "12 Mei 2025"),
            Meeting(2, "UI/UX Android", 4, "19 Mei 2025"),
            Meeting(3, "Activity dan Intent", 3, "26 Mei 2025")
        )
    }

    fun totalMaterials(info: ClassInfo): Int = meetings(info).sumOf { it.materials }

    // ----------------------------------------------------------- Progres

    private fun doneKey(code: String, number: Int) = "${code.trim().uppercase()}|$number"

    fun isDone(ctx: Context, code: String, number: Int): Boolean {
        val set = sp(ctx).getStringSet(KEY_DONE, emptySet()) ?: emptySet()
        return doneKey(code, number) in set || "$code|$number" in set
    }

    fun setDone(ctx: Context, code: String, number: Int, done: Boolean) {
        val set = (sp(ctx).getStringSet(KEY_DONE, emptySet()) ?: emptySet()).toMutableSet()
        val normalizedKey = doneKey(code, number)
        val rawKey = "$code|$number"
        if (done) {
            set.add(normalizedKey)
        } else {
            set.remove(normalizedKey)
            set.remove(rawKey)
        }
        sp(ctx).edit().putStringSet(KEY_DONE, set).apply()
    }

    fun progress(ctx: Context, info: ClassInfo): Int {
        val list = meetings(ctx, info)
        if (list.isEmpty()) return 0
        val done = list.count { isDone(ctx, info.code, it.number) }
        return done * 100 / list.size
    }

    /** "Selesai", "Sedang" (pertemuan pertama yang belum selesai), atau "Belum". */
    fun statusOf(ctx: Context, info: ClassInfo, meeting: Meeting): String {
        if (isDone(ctx, info.code, meeting.number)) return "Selesai"
        val firstOpen = meetings(ctx, info).firstOrNull { !isDone(ctx, info.code, it.number) }
        return if (firstOpen?.number == meeting.number) "Sedang" else "Belum"
    }
}
