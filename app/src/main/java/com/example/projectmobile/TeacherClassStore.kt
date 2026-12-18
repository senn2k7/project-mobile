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

data class PertemuanJadwal(
 val ke: Int,
 val mulai: Long,
 val selesai: Long,
 val topik: String = "",
 val lampiranNama: String = "",
 val lampiranUrl: String = "",
 val sudahPresensi: Boolean = false
)

fun generatePertemuan(mulai: Long, selesai: Long, jumlah: Int): List<PertemuanJadwal> {
    require(jumlah in 1..100) { "Jumlah pertemuan harus 1 sampai 100." }
    require(mulai > 0 && selesai > mulai) { "Jadwal pertemuan tidak valid." }
    val durasi = selesai - mulai
    return (1..jumlah).map { i ->
        val cal = Calendar.getInstance().apply {
            timeInMillis = mulai
            add(Calendar.DAY_OF_YEAR, (i - 1) * 7)
        }
        val start = cal.timeInMillis
        PertemuanJadwal(ke = i, mulai = start, selesai = start + durasi)
    }
}

/**
 * Susun daftar pertemuan yang ditampilkan di Detail Kelas (2 jalur database):
 * 1) cloud Firestore, 2) cache lokal SharedPreferences, 3) regenerate dari jadwal kelas.
 */
fun susunPertemuanTampil(
     jumlah: Int,
     cloud: List<PertemuanJadwal>,
     lokal: List<PertemuanJadwal>,
     jadwalMulai: Long,
     jadwalSelesai: Long
 ): List<PertemuanJadwal> {
     fun rapikan(list: List<PertemuanJadwal>) = list
         .filter { it.ke in 1..jumlah && it.selesai > it.mulai }
         .distinctBy { it.ke }
         .sortedBy { it.ke }
     // Prioritize cloud data terlepas dari nilai jumlah (perbaikan: jika cloud punya data, gunakan meskipun jumlah=0)
     val dariCloud = rapikan(cloud)
     if (dariCloud.isNotEmpty()) return dariCloud
     if (jumlah <= 0) return emptyList()
     if (dariCloud.size == jumlah) return dariCloud
     val dariLokal = rapikan(lokal)
     if (dariLokal.size == jumlah) return dariLokal
     if (jadwalMulai > 0 && jadwalSelesai > jadwalMulai) {
         return generatePertemuan(jadwalMulai, jadwalSelesai, jumlah)
     }
     return (1..jumlah).map { PertemuanJadwal(ke = it, mulai = 0L, selesai = 0L) }
 }

data class TeacherClass(
 val code: String,
 val name: String,
 val description: String,
 val topic: String,
 val category: String,
 val level: String,
 val capacity: Int,
 val createdAt: Long,
 val ownerUid: String = "",
 val participantCount: Int = 0,
 /** "SMA", "SMP", "SD", "TK", "Lainnya". Kosong untuk kelas mandiri. */
 val jenjang: String = "",
 /** Nama ruang kelas. Kosong untuk kelas mandiri. */
 val ruang: String = "",
 /** Prodi atau fakultas (kelas institusi; kosong untuk mandiri). */
 val prodi: String = "",
 /** Nama mata kuliah (kelas institusi; kosong untuk mandiri). */
 val mataKulih: String = "",
 /** "MANDIRI" atau "INSTITUSI". Default "MANDIRI" agar pemanggil lama tidak pecah. */
 val mode: String = "MANDIRI",
 /** Jumlah pertemuan otomatis (0 untuk mandiri). */
 val jumlahPertemuan: Int = 0,
 /** Daftar nomor pertemuan 1..N. */
 val pertemuan: List<String> = emptyList(),
 /** Epoch millis mulai & selesai jadwal (0 untuk mandiri). */
 val jadwalMulai: Long = 0,
 val jadwalSelesai: Long = 0,
 /** Daftar pertemuan jadwal institusi. */
 val pertemuanJadwal: List<PertemuanJadwal> = emptyList()
)

/**
 * Kelas mandiri yang dibuat pengajar.
 * Disimpan di perangkat (SharedPreferences) sampai terhubung ke server.
 */
object TeacherClassStore {

    val TOPICS = listOf("Pemrograman", "Matematika", "Sains", "Bahasa", "Desain", "Bisnis", "Lainnya")
    val CATEGORIES = listOf("Akademik", "Keterampilan", "Persiapan Ujian", "Hobi", "Lainnya")
    val LEVELS = listOf("Pemula", "Menengah", "Lanjutan")
    const val MAX_DESC = 300

    private const val PREFS = "teacher_class_prefs"
    private const val KEY = "classes"

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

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
                        createdAt = o.optLong("createdAt"),
                        ownerUid = o.optString("ownerUid"),
                        participantCount = o.optInt("participantCount", 0),
                        jenjang = o.optString("jenjang"),
                        ruang = o.optString("ruang"),
                        prodi = o.optString("prodi"),
                        mataKulih = o.optString("mataKulih"),
                        mode = o.optString("mode", "MANDIRI"),
                        jumlahPertemuan = o.optInt("jumlahPertemuan", 0),
                        pertemuan = o.optJSONArray("pertemuan")?.let { arr ->
                            (0 until arr.length()).map { arr.optString(it) }
                        } ?: emptyList(),
                        pertemuanJadwal = o.optJSONArray("pertemuanJadwal")?.let { arr ->
                            (0 until arr.length()).map {
                                val item = arr.getJSONObject(it)
                                PertemuanJadwal(
                                    ke = item.optInt("ke", 1),
                                    mulai = item.optLong("mulai", 0L),
                                    selesai = item.optLong("selesai", 0L),
                                    topik = item.optString("topik", ""),
                                    lampiranNama = item.optString("lampiranNama", ""),
                                    lampiranUrl = item.optString("lampiranUrl", ""),
                                    sudahPresensi = item.optBoolean("sudahPresensi", false)
                                )
                            }
                        } ?: emptyList(),
                        jadwalMulai = o.optLong("jadwalMulai", 0),
                        jadwalSelesai = o.optLong("jadwalSelesai", 0)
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
                    put("createdAt", c.createdAt)
                    put("ownerUid", c.ownerUid)
                    put("participantCount", c.participantCount)
                    put("jenjang", c.jenjang)
                    put("ruang", c.ruang)
                    put("prodi", c.prodi)
                    put("mataKulih", c.mataKulih)
                    put("mode", c.mode)
                    put("jumlahPertemuan", c.jumlahPertemuan)
                    put("pertemuan", JSONArray(c.pertemuan))
                    put("jadwalMulai", c.jadwalMulai)
                    put("jadwalSelesai", c.jadwalSelesai)
                    val pertemuanJadwalArr = JSONArray()
                    for (p in c.pertemuanJadwal) {
                        pertemuanJadwalArr.put(
                            JSONObject().apply {
                                put("ke", p.ke)
                                put("mulai", p.mulai)
                                put("selesai", p.selesai)
                                put("topik", p.topik)
                                put("lampiranNama", p.lampiranNama)
                                put("lampiranUrl", p.lampiranUrl)
                                put("sudahPresensi", p.sudahPresensi)
                            }
                        )
                    }
                    put("pertemuanJadwal", pertemuanJadwalArr)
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

    /**
     * Mengganti cache untuk [mode] tertentu; kelas milik mode lain dipertahankan
     * sehingga cache kelas mandiri tidak terhapus saat memuat kelas institusi.
     */
    fun replaceWithCloud(ctx: Context, classes: List<TeacherClass>, mode: String) {
        val target = normalizeMode(mode)
        val existing = read(ctx).filter { normalizeMode(it.mode) != target }
        write(ctx, (existing + classes).distinctBy { it.code.uppercase() })
    }

    private fun normalizeMode(mode: String): String =
        if (mode.trim().uppercase() == "INSTITUSI") "INSTITUSI" else "MANDIRI"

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
        ownerUid: String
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
            createdAt = System.currentTimeMillis(),
            ownerUid = ownerUid
        )
    }

    /**
     * Menyiapkan data kelas institusi baru (kapasitas dikunci 30, ada jenjang & ruang, mode INSTITUSI).
     */
    fun createInstitusiPending(
        ctx: Context,
        name: String,
        description: String,
        jenjang: String,
        ruang: String,
        prodi: String,
        jumlahPertemuan: Int,
        jadwalMulai: Long,
        jadwalSelesai: Long,
        ownerUid: String,
        mataKulih: String = ""
    ): TeacherClass {
        require(ownerUid.isNotBlank()) { "UID pemilik kelas wajib tersedia." }
        require(jenjang.isNotBlank()) { "Jenjang wajib dipilih." }
        require(ruang.isNotBlank()) { "Ruang kelas wajib diisi." }
        require(name.isNotBlank()) { "Nama kelas wajib diisi." }
        require(prodi.isNotBlank()) { "Prodi atau fakultas wajib diisi." }
        require(jumlahPertemuan in 1..100) { "Jumlah pertemuan harus 1 sampai 100." }
        require(jadwalMulai > System.currentTimeMillis()) { "Waktu jadwal mulai harus di masa depan." }
        require(jadwalSelesai > jadwalMulai) { "Waktu selesai harus setelah waktu mulai." }

        val pertemuan = (1..jumlahPertemuan).map { "P$it" }
val pertemuanJadwal = generatePertemuan(jadwalMulai, jadwalSelesai, jumlahPertemuan)

        return TeacherClass(
            code = generateCode(ctx, name),
            name = name.trim(),
            description = description.trim(),
            topic = jenjang, // mapping kompatibilitas,
            mataKulih = mataKulih,
            category = "Institusi",
            level = "Reguler",
            capacity = 30, // terkunci 30
            createdAt = System.currentTimeMillis(),
            ownerUid = ownerUid,
            participantCount = 0,
            jenjang = jenjang,
            ruang = ruang.trim(),
            prodi = prodi.trim(),
            mode = "INSTITUSI",
            jumlahPertemuan = jumlahPertemuan,
            pertemuan = pertemuan,
            pertemuanJadwal = pertemuanJadwal,
            jadwalMulai = jadwalMulai,
            jadwalSelesai = jadwalSelesai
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
        share(activity, c.code, c.name)
    }

    /** Varian untuk kelas institusi yang hanya punya kode & nama (tanpa objek [TeacherClass]). */
    fun copyCode(ctx: Context, kode: String, nama: String = kode) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Kode kelas", kode))
        UiKit.toast(ctx, "Kode kelas disalin")
    }

    fun share(activity: Activity, kode: String, nama: String = kode) {
        val text = "Gabung ke kelas \"$nama\" di TemanStudi dengan kode: $kode"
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
