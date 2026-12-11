package com.example.projectmobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TaskAttachment(val name: String, val size: String, val color: Int)

data class TaskInfo(
    val id: String,
    val classCode: String,
    val className: String,
    val title: String,
    val deadlineMillis: Long,
    val instructions: List<String>,
    val attachments: List<TaskAttachment>
)

data class Submission(
    val answer: String,
    val files: List<String>,
    val submittedAt: Long,
    val score: Int?,
    val feedback: String = ""
)

/** Data tugas pelajar kelas mandiri. Pengumpulan cloud dicache lokal untuk tampilan cepat. */
object TaskStore {

    const val STATUS_BELUM = "Belum Dikerjakan"
    const val STATUS_MENUNGGU = "Menunggu Penilaian"
    const val STATUS_DINILAI = "Dinilai"
    const val STATUS_TERLAMBAT = "Terlambat"

    private const val PREFS = "task_prefs"
    private const val KEY_BASE = "task_base_time"
    private const val KEY_SUB = "submission_"
    private const val KEY_CLOUD_TASKS_PREFIX = "cloud_tasks_"

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

    private fun cloudTasksKey(classCode: String): String =
        KEY_CLOUD_TASKS_PREFIX + classCode.trim().uppercase()

    /** Menyimpan tugas hasil sinkronisasi Firestore untuk satu kelas. */
    fun syncCloudTasks(ctx: Context, classCode: String, tasks: List<TeacherTask>) {
        val code = classCode.trim().uppercase()
        if (code.isBlank()) return

        val arr = JSONArray()
        for (t in tasks) {
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("instructions", t.instructions)
                    put("deadlineMillis", t.deadlineMillis)
                    put("createdAt", t.createdAt)
                    put("meeting", t.meeting)
                    put("attachmentName", t.attachmentName)
                }
            )
        }
        sp(ctx).edit().putString(cloudTasksKey(code), arr.toString()).apply()
    }

    /** True bila kelas ini sudah pernah disinkronkan (termasuk hasil kosong). */
    fun hasCloudTasks(ctx: Context, classCode: String): Boolean =
        sp(ctx).contains(cloudTasksKey(classCode))

    fun clearCloudTasks(ctx: Context, classCode: String) {
        val code = classCode.trim().uppercase()
        if (code.isBlank()) return
        sp(ctx).edit().remove(cloudTasksKey(code)).apply()
    }

    private fun cloudTasks(ctx: Context, classCode: String): List<TeacherTask> {
        val raw = sp(ctx).getString(cloudTasksKey(classCode), null) ?: return emptyList()
        val out = mutableListOf<TeacherTask>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "")
                if (title.isBlank()) continue
                out.add(
                    TeacherTask(
                        id = o.optString("id", ""),
                        classCode = classCode.trim().uppercase(),
                        title = title,
                        instructions = o.optString("instructions", ""),
                        deadlineMillis = o.optLong("deadlineMillis", 0L),
                        createdAt = o.optLong("createdAt", 0L),
                        meeting = o.optInt("meeting", 0),
                        attachmentName = o.optString("attachmentName", "")
                    )
                )
            }
        } catch (_: Exception) {
            // Cache rusak: abaikan.
        }
        return out.sortedBy { it.createdAt }
    }

    private fun TaskInfo_of(c: ClassInfo, t: TeacherTask): TaskInfo = TaskInfo(
        id = t.id,
        classCode = c.code,
        className = c.name,
        title = t.title,
        deadlineMillis = t.deadlineMillis,
        instructions = t.instructions.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
        attachments = if (t.attachmentName.isBlank()) emptyList()
        else listOf(TaskAttachment(t.attachmentName, "", 0xFF1D5EFF.toInt()))
    )


    private fun baseTime(ctx: Context): Long {
        val saved = sp(ctx).getLong(KEY_BASE, 0L)
        if (saved != 0L) return saved
        val now = System.currentTimeMillis()
        sp(ctx).edit().putLong(KEY_BASE, now).apply()
        return now
    }

    private fun deadline(ctx: Context, plusDays: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = baseTime(ctx)
        cal.add(Calendar.DAY_OF_YEAR, plusDays)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    fun tasks(ctx: Context, classCode: String? = null): List<TaskInfo> {
        val list = mutableListOf<TaskInfo>()
        for (c in ClassStore.joined(ctx)) {
            if (classCode != null && !c.code.equals(classCode.trim(), ignoreCase = true)) continue
            // Tugas dari Firestore untuk kelas yang diikuti pelajar (sumber utama).
            if (hasCloudTasks(ctx, c.code)) {
                for (t in cloudTasks(ctx, c.code)) {
                    list.add(TaskInfo_of(c, t))
                }
                continue
            }
            // Kelas lokal buatan pengajar di perangkat ini.
            if (TeacherClassStore.byCode(ctx, c.code) != null) {
                for (t in TeacherClassStore.tasks(ctx, c.code)) {
                    list.add(TaskInfo_of(c, t))
                }
                continue
            }
            // Kelas dari server: tugas belum tersinkron, jadi tanpa data contoh.
            if (ClassStore.find(c.code) == null) continue
            list.add(
                TaskInfo(
                    id = "${c.code}-T1",
                    classCode = c.code,
                    className = c.name,
                    title = "Membuat UI Login Android",
                    deadlineMillis = deadline(ctx, 7),
                    instructions = listOf(
                        "Buat tampilan UI Login sesuai dengan desain.",
                        "Gunakan Kotlin dan XML/Jetpack Compose.",
                        "Sertakan validasi input dan error message."
                    ),
                    attachments = listOf(
                        TaskAttachment("Desain UI Login.pdf", "1.2 MB", 0xFFFF6B7A.toInt()),
                        TaskAttachment("Contoh Kode.zip", "2.4 MB", 0xFF1D5EFF.toInt())
                    )
                )
            )
            list.add(
                TaskInfo(
                    id = "${c.code}-T2",
                    classCode = c.code,
                    className = c.name,
                    title = "Latihan Activity dan Intent",
                    deadlineMillis = deadline(ctx, 14),
                    instructions = listOf(
                        "Buat dua Activity yang saling berpindah menggunakan Intent.",
                        "Kirim data sederhana dari Activity pertama ke kedua.",
                        "Lampirkan tangkapan layar hasil aplikasi."
                    ),
                    attachments = listOf(
                        TaskAttachment("Panduan Intent.pdf", "0.9 MB", 0xFFFF6B7A.toInt())
                    )
                )
            )
        }
        return list
    }

    fun byId(ctx: Context, id: String): TaskInfo? = tasks(ctx).firstOrNull { it.id == id }

    // ------------------------------------------------------------ Pengumpulan

    fun submission(ctx: Context, taskId: String): Submission? {
        val raw = sp(ctx).getString(KEY_SUB + taskId, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val files = mutableListOf<String>()
            val arr = o.optJSONArray("files") ?: JSONArray()
            for (i in 0 until arr.length()) files.add(arr.getString(i))
            Submission(
                answer = o.optString("answer", ""),
                files = files,
                submittedAt = o.optLong("at", 0L),
                score = if (o.has("score")) o.getInt("score") else null,
                feedback = o.optString("feedback", "")
            )
        } catch (e: Exception) {
            null
        }
    }

    fun submit(ctx: Context, taskId: String, answer: String, files: List<String>): Long {
        val now = System.currentTimeMillis()
        val o = JSONObject()
            .put("answer", answer)
            .put("files", JSONArray(files))
            .put("at", now)
        sp(ctx).edit().putString(KEY_SUB + taskId, o.toString()).apply()
        return now
    }

    /** Memperbarui cache lokal dari dokumen pengumpulan Firestore. */
    fun cacheCloudSubmission(
        ctx: Context,
        taskId: String,
        answer: String,
        fileNames: List<String>,
        submittedAt: Long,
        score: Int?,
        feedback: String
    ) {
        val o = JSONObject()
            .put("answer", answer)
            .put("files", JSONArray(fileNames))
            .put("at", submittedAt)
        if (score != null) o.put("score", score)
        o.put("feedback", feedback)
        sp(ctx).edit().putString(KEY_SUB + taskId, o.toString()).apply()
    }

    /** Menyimpan semua pengumpulan dari Firestore ke cache lokal. Gunakan saat membuka halaman daftar tugas pelajar. */
    fun syncAllSubmissionsFromCloud(ctx: Context, submissions: List<StudentSubmissionDto>) {
        val editor = sp(ctx).edit()
        for (sub in submissions) {
            cacheCloudSubmission(
                ctx, sub.taskId, sub.answer, 
                sub.fileNames.ifEmpty { sub.files.map { it.substringAfterLast('/') } },
                sub.submittedAt, sub.score, sub.feedback
            )
        }
        editor.apply()
    }

    /** Pengajar memberi nilai (0-100) dan catatan pada pengumpulan yang ada. */
    fun grade(ctx: Context, taskId: String, score: Int, feedback: String): Boolean {
        val raw = sp(ctx).getString(KEY_SUB + taskId, null) ?: return false
        return try {
            val o = JSONObject(raw)
            o.put("score", score.coerceIn(0, 100))
            o.put("feedback", feedback)
            sp(ctx).edit().putString(KEY_SUB + taskId, o.toString()).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun cancel(ctx: Context, taskId: String) {
        sp(ctx).edit().remove(KEY_SUB + taskId).apply()
    }

    // ------------------------------------------------------------ Status

    fun statusOf(ctx: Context, task: TaskInfo): String {
        val sub = submission(ctx, task.id)
        if (sub != null) return if (sub.score != null) STATUS_DINILAI else STATUS_MENUNGGU
        return if (System.currentTimeMillis() > task.deadlineMillis) STATUS_TERLAMBAT else STATUS_BELUM
    }

    fun isDone(ctx: Context, task: TaskInfo) = submission(ctx, task.id) != null

    /** Jumlah tugas yang belum dikumpulkan (semua kelas). */
    fun pendingCount(ctx: Context): Int = tasks(ctx).count { !isDone(ctx, it) }

    /** Jumlah tugas di satu kelas. */
    fun countFor(ctx: Context, classCode: String): Int = tasks(ctx, classCode).size
 
    /** Jumlah tugas yang belum dikumpulkan di dalam kelas tertentu. */
    fun pendingCountFor(ctx: Context, classCode: String): Int =
        tasks(ctx, classCode).count { !isDone(ctx, it) }

    fun format(millis: Long): String =
        SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(millis))
}
