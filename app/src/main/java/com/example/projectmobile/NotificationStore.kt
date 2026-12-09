package com.example.projectmobile

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NotifikasiItem(
    val id: String,
    val kategori: String,
    val judul: String,
    val deskripsi: String,
    val waktuMillis: Long,
    val sudahDibaca: Boolean = false,
    val targetId: String = "",
    val classCode: String = "",
    val meetingNumber: Int = 0
)

object NotificationStore {
    private const val PREFS = "notif_inbox"
    private fun key(role: String, mode: String) = "read_${role}_$mode"
    private fun readIds(ctx: Context, role: String, mode: String) =
        UserPrefs.of(ctx, PREFS).getStringSet(key(role, mode), emptySet())?.toSet() ?: emptySet()

    fun build(ctx: Context, role: String, mode: String): List<NotifikasiItem> {
        val notificationPrefs = ctx.getSharedPreferences("notif_prefs", Context.MODE_PRIVATE)
        val raw = mutableListOf<NotifikasiItem>()
        val teacher = ProfileStore.isTeacher(role)
        if (teacher) {
            TeacherClassStore.all(ctx).forEach { c ->
                raw += NotifikasiItem("kelas:${c.code}", "info", classTitle(c.name), "Kelas siap dikelola", c.createdAt, targetId = c.code, classCode = c.code)
                TeacherClassStore.materials(ctx, c.code).forEach { m -> raw += NotifikasiItem("materi:${m.id}", "materi", "Materi: ${m.title}", c.name, m.createdAt, targetId = c.code, classCode = c.code, meetingNumber = m.meeting) }
                TeacherClassStore.tasks(ctx, c.code).forEach { t -> raw += NotifikasiItem("tugas:${t.id}", "tugas", "Tugas: ${t.title}", c.name, t.createdAt, targetId = t.id, classCode = c.code) }
            }
            TeacherClassStore.all(ctx).forEach { c ->
                TaskStore.tasks(ctx).filter { it.classCode.equals(c.code, true) }.forEach { task ->
                    val sub = TaskStore.submission(ctx, task.id)
                    if (sub != null && sub.score == null) raw += NotifikasiItem("dinilai:${task.id}", "nilai", "Pengumpulan perlu dinilai", task.title, sub.submittedAt, targetId = c.code, classCode = c.code)
                }
            }
        } else {
            ClassStore.joined(ctx).forEach { c ->
                raw += NotifikasiItem("kelas:${c.code}", "info", classTitle(c.name), "Kelas yang Anda ikuti", 0L, targetId = c.code, classCode = c.code)
                val nextMeeting = c.nextMeeting.trim()
                val schedule = c.schedule.trim()
                if (nextMeeting.isNotBlank() && !nextMeeting.equals("Belum dijadwalkan", ignoreCase = true)) {
                    raw += NotifikasiItem("jadwal:${c.code}", "jadwal", nextMeeting, schedule.ifBlank { c.name }, 0L, targetId = c.code, classCode = c.code)
                }
                TeacherClassStore.materials(ctx, c.code).forEach { m -> raw += NotifikasiItem("materi:${m.id}", "materi", "Materi baru: ${m.title}", c.name, m.createdAt, targetId = c.code, classCode = c.code, meetingNumber = m.meeting) }
                QuizStore.quizzes(ctx, c.code).forEach { q -> raw += NotifikasiItem("kuis:${q.id}", "deadline", "Kuis: ${q.title}", c.name, q.createdAt, targetId = q.id, classCode = c.code) }
            }
            TaskStore.tasks(ctx).forEach { t -> raw += NotifikasiItem("tugas:${t.id}", "tugas", "Tugas: ${t.title}", t.className, t.deadlineMillis, targetId = t.id, classCode = t.classCode) }
            AgendaStore.upcoming(ctx, 100).filter { it.kind == AgendaStore.KIND_PRESENSI }.forEach { a -> raw += NotifikasiItem("presensi:${a.refId}", "presensi", a.title, a.subtitle, 0L, targetId = a.refId, classCode = a.classCode, meetingNumber = a.number) }
        }
        val enabled = raw.filter { item ->
            val prefKey = when (item.kategori) {
                "info", "materi" -> "pengumuman"
                "jadwal" -> "jadwal"
                "presensi" -> "presensi"
                "tugas" -> "tugas_baru"
                "deadline" -> "deadline"
                "nilai" -> "nilai"
                "update" -> "update"
                "akun" -> "akun"
                else -> null
            }
            prefKey == null || notificationPrefs.getBoolean(prefKey, true)
        }
        val read = readIds(ctx, role, mode)
        return enabled.distinctBy { it.id }.map { it.copy(sudahDibaca = it.id in read) }.sortedByDescending { it.waktuMillis }
    }

    fun markRead(ctx: Context, role: String, mode: String, id: String) = update(ctx, role, mode) { it + id }
    fun markAllRead(ctx: Context, role: String, mode: String, ids: Collection<String>) = update(ctx, role, mode) { it + ids }
    private fun update(ctx: Context, role: String, mode: String, transform: (Set<String>) -> Set<String>) {
        val prefs = UserPrefs.of(ctx, PREFS)
        prefs.edit().putStringSet(key(role, mode), transform(prefs.getStringSet(key(role, mode), emptySet())?.toSet() ?: emptySet())).apply()
    }

    fun relativeTime(millis: Long): String {
        if (millis <= 0L) return "Aktivitas kelas"
        val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
        return when {
            diff < 60_000 -> "Baru saja"
            diff < 3_600_000 -> "${diff / 60_000} menit lalu"
            diff < 86_400_000 -> "${diff / 3_600_000} jam lalu"
            diff < 172_800_000 -> "Kemarin"
            diff < 604_800_000 -> "${diff / 86_400_000} hari lalu"
            else -> SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(millis))
        }
    }

    private fun classTitle(name: String): String =
        if (name.trim().startsWith("Kelas", ignoreCase = true)) name.trim() else "Kelas ${name.trim()}"
}
