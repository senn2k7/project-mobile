package com.example.projectmobile

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class TeacherMaterial(
    val id: String,
    val classCode: String,
    val title: String,
    val description: String,
    val fileName: String,
    val createdAt: Long,
    val meeting: Int = 0,
    val filePath: String = "",
    val mimeType: String = "",
    val fileSize: Long = 0L,
    /** Jadwal pertemuan dalam milidetik epoch; 0 = belum diatur. */
    val jadwalKelas: Long = 0L,
    val jadwalSelesai: Long = 0L
)

data class TeacherTask(
    val id: String,
    val classCode: String,
    val title: String,
    val instructions: String,
    val deadlineMillis: Long,
    val createdAt: Long,
    /** 0 = tugas umum, selain itu nomor pertemuan terkait. */
    val meeting: Int = 0,
    val attachmentName: String = ""
)

data class TeacherClass(
    val code: String,
    val name: String,
    val description: String,
    val topic: String,
    val category: String,
    val level: String,
    val capacity: Int,
    /** Ruang/kelas yang diisi manual pengajar saat membuat kelas. */
    val ruang: String = "",
    val createdAt: Long,
    val ownerUid: String = "",
    val participantCount: Int = 0,
    /** Hari pertemuan (0=Senin...6=Minggu, modulo 7). */ val hari: Int = 0,
    /** Tanggal pertemuan pertama dalam milidetik epoch. */ val tanggal: Long = 0L,
    /** Jam mulai format HH:mm. */ val jamMulai: String = "",
    /** Jam selesai format HH:mm. */ val jamSelesai: String = ""
)

/**
 * Kelas mandiri yang dibuat pengajar.
 * Disimpan di perangkat (SharedPreferences) sampai terhubung ke server.
 */
object TeacherClassStore {

    val TOPICS = listOf("Pemrograman", "Matematika", "Sains", "Bahasa", "Desain", "Bisnis", "Lainnya")
    val CATEGORIES = listOf("Akademik", "Keterampilan", "Persiapan Ujian", "Hobi", "Lainnya")
    val LEVELS = listOf("SMA", "SMK", "D1", "D2", "D3", "D4", "S1", "S2", "S3")
    const val MAX_DESC = 300

    private const val PREFS = "teacher_class_prefs"
    private const val KEY = "classes"

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

    /** Nama hari, indeksnya sama dengan konvensi pertemuan: 0=Senin ... 6=Minggu. */
    val HARI_NAMA = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    /**
     * Tanggal berikutnya (atau hari ini) yang jadwalnya cocok dengan [hari].
     * Maju dengan modulo 7: kalau hari itu sudah lewat relatif [dari], hasilnya masuk
     * minggu depan, tidak mundur.
     */
    fun tanggalUntukHari(hari: Int, dari: Long): Long {
        if (hari !in 0..6) return dari
        val cal = Calendar.getInstance()
        cal.timeInMillis = dari
        // Calendar.DAY_OF_WEEK: 1=Minggu ... 7=Sabtu -> ubah ke 0=Senin
        val current = (cal.get(Calendar.DAY_OF_WEEK) - 2 + 7) % 7
        cal.add(Calendar.DAY_OF_MONTH, (hari - current + 7) % 7)
        return cal.timeInMillis
    }

    fun iconFor(topic: String): Int = when (topic) {
        "Pemrograman" -> R.drawable.ic_code
        "Sains" -> R.drawable.ic_chip
        "Desain" -> R.drawable.ic_pencil
        "Bisnis" -> R.drawable.ic_briefcase
        "Bahasa" -> R.drawable.ic_globe
        else -> R.drawable.ic_book
    }

    private fun read(ctx: Context): MutableList<TeacherClass> {
        val raw = sp(ctx).getString(KEY, null) ?: return mutableListOf()
        val out = mutableListOf<TeacherClass>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    TeacherClass(
                        code = o.getString("code"),
                        name = o.getString("name"),
                        description = o.optString("description"),
                        topic = o.optString("topic"),
                        category = o.optString("category"),
                        level = o.optString("level"),
                        capacity = o.optInt("capacity", 30),
                        ruang = o.optString("ruang"),
                        createdAt = o.optLong("createdAt"),
                        ownerUid = o.optString("ownerUid"),
                        participantCount = o.optInt("participantCount", 0),
                        hari = o.optInt("hari", 0),
                        tanggal = o.optLong("tanggal", 0L),
                        jamMulai = o.optString("jamMulai"),
                        jamSelesai = o.optString("jamSelesai")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun write(ctx: Context, list: List<TeacherClass>) {
        val arr = JSONArray()
        for (c in list) {
            arr.put(
                JSONObject().apply {
                    put("code", c.code)
                    put("name", c.name)
                    put("description", c.description)
                    put("topic", c.topic)
                    put("category", c.category)
                    put("level", c.level)
                    put("capacity", c.capacity)
                    put("ruang", c.ruang)
                    put("createdAt", c.createdAt)
                    put("ownerUid", c.ownerUid)
                    put("participantCount", c.participantCount)
                    put("hari", c.hari)
                    put("tanggal", c.tanggal)
                    put("jamMulai", c.jamMulai)
                    put("jamSelesai", c.jamSelesai)
                }
            )
        }
        sp(ctx).edit().putString(KEY, arr.toString()).apply()
    }

    /**
     * Mengganti cache kelas lokal dengan daftar terbaru dari Firestore.
     * Hanya dipanggil setelah pengambilan data server berhasil.
     */
    fun replaceWithCloud(ctx: Context, classes: List<TeacherClass>) {
        write(ctx, classes.distinctBy { it.code.uppercase() })
    }

    /** Kelas terbaru di urutan pertama. */
    fun all(ctx: Context): List<TeacherClass> = read(ctx).sortedByDescending { it.createdAt }

    fun byCode(ctx: Context, code: String): TeacherClass? =
        read(ctx).firstOrNull { it.code.equals(code, ignoreCase = true) }

    /**
     * Huruf dan angka yang mudah dibedakan: tanpa I, L, O, 0, 1 supaya tidak salah baca
     * saat kode diketik ulang oleh pelajar.
     */
    private const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private const val CODE_LENGTH = 6
    private val codeRandom = SecureRandom()

    /**
     * Kode kelas acak 6 karakter (sekitar 887 juta kemungkinan), tidak lagi berasal dari
     * nama kelas dan tahun, jadi tidak mudah ditebak dan jarang bentrok antar pengajar.
     * Parameter [name] dipertahankan agar pemanggil lama tidak perlu diubah.
     */
    @Suppress("UNUSED_PARAMETER")
    private fun generateCode(ctx: Context, name: String): String {
        val existing = read(ctx).map { it.code.uppercase() }.toSet()
        var code: String
        do {
            code = buildString(CODE_LENGTH) {
                repeat(CODE_LENGTH) { append(CODE_ALPHABET[codeRandom.nextInt(CODE_ALPHABET.length)]) }
            }
        } while (code in existing)
        return code
    }

    /**
     * Menyiapkan data kelas baru tanpa menyimpannya ke penyimpanan lokal.
     * Data akan dicache setelah Firestore mengonfirmasi penyimpanan berhasil.
     */
    fun createPending(
        ctx: Context,
        name: String,
        description: String,
        topic: String,
        category: String,
        level: String,
        capacity: Int,
        ownerUid: String,
        ruang: String = "",
        hari: Int = 0,
        tanggal: Long = 0L,
        jamMulai: String = "",
        jamSelesai: String = ""
    ): TeacherClass {
        require(ownerUid.isNotBlank()) { "UID pemilik kelas wajib tersedia." }

        return TeacherClass(
            code = generateCode(ctx, name),
            name = name.trim(),
            description = description.trim(),
            topic = topic,
            category = category,
            level = level,
            capacity = capacity,
            ruang = ruang.trim(),
            createdAt = System.currentTimeMillis(),
            ownerUid = ownerUid,
            hari = hari,
            tanggal = tanggal,
            jamMulai = jamMulai,
            jamSelesai = jamSelesai
        )
    }

    /** Menyimpan salinan lokal setelah kelas berhasil disimpan ke Firestore. */
    fun cacheCreated(ctx: Context, created: TeacherClass) {
        val list = read(ctx)
        if (list.any { it.code.equals(created.code, ignoreCase = true) }) {
            return
        }
        list.add(created)
        write(ctx, list)
    }

    /**
     * Penyimpanan lokal lama dipertahankan untuk kompatibilitas pemanggil lain.
     */
    fun create(
        ctx: Context,
        name: String,
        description: String,
        topic: String,
        category: String,
        level: String,
        capacity: Int
    ): TeacherClass {
        val created = TeacherClass(
            code = generateCode(ctx, name),
            name = name.trim(),
            description = description.trim(),
            topic = topic,
            category = category,
            level = level,
            capacity = capacity,
            createdAt = System.currentTimeMillis(),
            ownerUid = ""
        )
        cacheCreated(ctx, created)
        return created
    }

    fun update(ctx: Context, updated: TeacherClass) {
        val list = read(ctx)
        val idx = list.indexOfFirst { it.code == updated.code }
        if (idx >= 0) {
            list[idx] = updated
            write(ctx, list)
        }
    }

    fun count(ctx: Context): Int = read(ctx).size

    fun formatDate(millis: Long): String =
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(millis))

    /** Format jadwal pertemuan: hari, tanggal, bulan, tahun, dan jam. */
    fun formatJadwal(millis: Long): String {
        if (millis <= 0L) return ""
        val day = SimpleDateFormat("EEEE", Locale("id", "ID")).format(Date(millis))
        val date = formatDate(millis)
        val time = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(millis))
        return "$day, $date, $time"
    }

    fun formatJadwalRentang(mulai: Long, selesai: Long): String {
        if (mulai <= 0L) return ""
        val day = SimpleDateFormat("EEEE", Locale("id", "ID")).format(Date(mulai))
        val date = formatDate(mulai)
        val timeMulai = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(mulai))
        val timeSelesai = if (selesai > mulai) SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(selesai)) else ""
        return if (timeSelesai.isNotBlank()) "$day, $date, $timeMulai - $timeSelesai" else "$day, $date, $timeMulai"
    }

    fun copyCode(ctx: Context, c: TeacherClass) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Kode kelas", c.code))
        UiKit.toast(ctx, "Kode kelas disalin")
    }

    fun share(activity: Activity, c: TeacherClass) {
        val text = "Gabung ke kelas \"${c.name}\" di TemanStudi dengan kode: ${c.code}"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activity.startActivity(Intent.createChooser(send, "Bagikan kode kelas"))
    }

    /** Nilai kapasitas khusus: 0 berarti jumlah peserta tidak dibatasi. */
    const val CAPACITY_UNLIMITED = 0

    /**
     * Kapasitas bawaan kelas baru. Pengajar tidak lagi mengisi kapasitas; nilai 200 adalah batas
     * tertinggi yang diterima Firestore Rules saat ini, sehingga praktis tanpa batas.
     */
    const val CAPACITY_DEFAULT = 200

    /** Dianggap "tanpa batas": nilai 0, atau sama dengan/ di atas kapasitas bawaan. */
    fun isUnlimited(capacity: Int): Boolean = capacity == CAPACITY_UNLIMITED || capacity >= CAPACITY_DEFAULT

    fun capacityLabel(capacity: Int): String =
        if (isUnlimited(capacity)) "Tanpa Batas" else "$capacity"

    // ------------------------------------------------------------ Materi & Tugas

    private const val KEY_MATERIALS = "materials"
    private const val KEY_TASKS = "tasks"

    private fun readMaterials(ctx: Context): MutableList<TeacherMaterial> {
        val raw = sp(ctx).getString(KEY_MATERIALS, null) ?: return mutableListOf()
        val out = mutableListOf<TeacherMaterial>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    TeacherMaterial(
                        id = o.getString("id"),
                        classCode = o.getString("classCode"),
                        title = o.getString("title"),
                        description = o.optString("description"),
                        fileName = o.optString("fileName"),
                        createdAt = o.optLong("createdAt"),
                        meeting = o.optInt("meeting", 0),
                        filePath = o.optString("filePath"),
                        mimeType = o.optString("mimeType"),
                        fileSize = o.optLong("fileSize", 0L),
                        jadwalKelas = o.optLong("jadwalKelas", 0L),
                        jadwalSelesai = o.optLong("jadwalSelesai", 0L)
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeMaterials(ctx: Context, list: List<TeacherMaterial>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("classCode", m.classCode)
                    put("title", m.title)
                    put("description", m.description)
                    put("fileName", m.fileName)
                    put("createdAt", m.createdAt)
                    put("meeting", m.meeting)
                    put("filePath", m.filePath)
                    put("mimeType", m.mimeType)
                    put("fileSize", m.fileSize)
                    put("jadwalKelas", m.jadwalKelas)
                    put("jadwalSelesai", m.jadwalSelesai)
                }
            )
        }
        sp(ctx).edit().putString(KEY_MATERIALS, arr.toString()).apply()
    }

    private fun readTasks(ctx: Context): MutableList<TeacherTask> {
        val raw = sp(ctx).getString(KEY_TASKS, null) ?: return mutableListOf()
        val out = mutableListOf<TeacherTask>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    TeacherTask(
                        id = o.getString("id"),
                        classCode = o.getString("classCode"),
                        title = o.getString("title"),
                        instructions = o.optString("instructions"),
                        deadlineMillis = o.optLong("deadlineMillis"),
                        createdAt = o.optLong("createdAt"),
                        meeting = o.optInt("meeting", 0),
                        attachmentName = o.optString("attachmentName")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeTasks(ctx: Context, list: List<TeacherTask>) {
        val arr = JSONArray()
        for (t in list) {
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("classCode", t.classCode)
                    put("title", t.title)
                    put("instructions", t.instructions)
                    put("deadlineMillis", t.deadlineMillis)
                    put("createdAt", t.createdAt)
                    put("meeting", t.meeting)
                    put("attachmentName", t.attachmentName)
                }
            )
        }
        sp(ctx).edit().putString(KEY_TASKS, arr.toString()).apply()
    }

    /** Materi sebuah kelas, yang paling lama di urutan pertama (Pertemuan 1). */
    fun materials(ctx: Context, classCode: String): List<TeacherMaterial> =
        readMaterials(ctx).filter { it.classCode == classCode }.sortedBy { it.createdAt }

    /** Mengganti cache materi satu kelas berdasarkan data terbaru dari Firestore. */
    fun replaceMaterialsWithCloud(
        ctx: Context,
        classCode: String,
        materials: List<TeacherMaterial>
    ) {
        val normalizedCode = classCode.trim().uppercase()
        val otherClasses = readMaterials(ctx).filter {
            !it.classCode.equals(normalizedCode, ignoreCase = true)
        }
        val cloudMaterials = materials
            .filter { it.classCode.equals(normalizedCode, ignoreCase = true) }
            .distinctBy { it.id }

        writeMaterials(ctx, otherClasses + cloudMaterials)
    }

    fun addMaterial(
        ctx: Context,
        classCode: String,
        title: String,
        description: String,
        fileName: String,
        meeting: Int = 0,
        filePath: String = "",
        mimeType: String = "",
        fileSize: Long = 0L,
        id: String? = null,
        jadwalKelas: Long = 0L,
        jadwalSelesai: Long = 0L
    ): TeacherMaterial {
        val list = readMaterials(ctx)
        val now = System.currentTimeMillis()
        val material = TeacherMaterial(
            id = id ?: "M$now",
            classCode = classCode,
            title = title,
            description = description,
            fileName = fileName,
            createdAt = now,
            meeting = meeting,
            filePath = filePath,
            mimeType = mimeType,
            fileSize = fileSize,
            jadwalKelas = jadwalKelas,
            jadwalSelesai = jadwalSelesai
        )
        list.add(material)
        writeMaterials(ctx, list)
        return material
    }

    /** Menambah materi dari objek lengkap (dipakai saat sinkronisasi dengan Firestore). */
    fun addMaterial(ctx: Context, material: TeacherMaterial): TeacherMaterial {
        val cleaned = readMaterials(ctx).filterNot { it.id == material.id }.toMutableList()
        cleaned.add(material)
        writeMaterials(ctx, cleaned)
        return material
    }

    fun deleteMaterial(ctx: Context, id: String) {
        writeMaterials(ctx, readMaterials(ctx).filter { it.id != id })
    }

    fun tasks(ctx: Context, classCode: String): List<TeacherTask> =
        readTasks(ctx).filter { it.classCode == classCode }.sortedBy { it.createdAt }

    /** Mengganti cache tugas satu kelas berdasarkan data terbaru dari Firestore. */
    fun replaceTasksWithCloud(
        ctx: Context,
        classCode: String,
        tasks: List<TeacherTask>
    ) {
        val normalizedCode = classCode.trim().uppercase()

        val otherClasses = readTasks(ctx).filter {
            !it.classCode.equals(normalizedCode, ignoreCase = true)
        }

        val cloudTasks = tasks
            .filter { it.classCode.equals(normalizedCode, ignoreCase = true) }
            .distinctBy { it.id }

        writeTasks(ctx, otherClasses + cloudTasks)
    }

    fun addTask(
        ctx: Context,
        classCode: String,
        title: String,
        instructions: String,
        deadlineMillis: Long,
        meeting: Int = 0,
        attachmentName: String = ""
    ): TeacherTask {
        val list = readTasks(ctx)
        val now = System.currentTimeMillis()
        val t = TeacherTask("T$now", classCode, title, instructions, deadlineMillis, now, meeting, attachmentName)
        list.add(t)
        writeTasks(ctx, list)
        return t
    }

    fun updateTask(ctx: Context, updated: TeacherTask) {
        writeTasks(ctx, readTasks(ctx).map { if (it.id == updated.id) updated else it })
    }

    fun updateMaterial(ctx: Context, updated: TeacherMaterial) {
        writeMaterials(
            ctx,
            readMaterials(ctx).map { if (it.id == updated.id) updated else it }
        )
    }

    fun deleteTask(ctx: Context, id: String) {
        writeTasks(ctx, readTasks(ctx).filter { it.id != id })
    }

    // ------------------------------------------------------------ Peserta & hapus kelas

    /** Jumlah pelajar yang bergabung di perangkat ini (0 atau 1 sampai ada server). */
    fun participantCount(ctx: Context, code: String): Int =
        if (ClassStore.isJoined(ctx, code)) 1 else 0

    /** Menghapus kelas beserta materi, tugas, dan kuisnya. */
    fun deleteClass(ctx: Context, code: String) {
        write(ctx, read(ctx).filter { it.code != code })
        writeMaterials(ctx, readMaterials(ctx).filter { it.classCode != code })
        writeTasks(ctx, readTasks(ctx).filter { it.classCode != code })
        for (z in QuizStore.quizzes(ctx, code)) QuizStore.delete(ctx, z.id)
        AttendanceStore.clearClass(ctx, code)
        ClassStore.leave(ctx, code)
    }
}
