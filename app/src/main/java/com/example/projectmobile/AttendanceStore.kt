package com.example.projectmobile

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class AttendanceSession(
    val classCode: String,
    val materialId: String,
    val code: String,
    val open: Boolean,
    val openedAt: Long
)

data class AttendanceRecord(val classCode: String, val materialId: String, val at: Long)

/** Pelajar dalam daftar presensi manual yang dibuat pengajar. */
data class RosterStudent(val id: String, val name: String)

/**
 * Presensi per pertemuan (satu materi = satu pertemuan) untuk kelas mandiri.
 * Pengajar membuka sesi dan mendapat kode, pelajar memasukkan kode itu.
 * Disimpan di perangkat (SharedPreferences) sampai terhubung ke server.
 */
object AttendanceStore {

    private const val PREFS = "attendance_prefs"
    private const val KEY_SESSIONS = "sessions"
    private const val KEY_RECORDS = "records"
    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 6

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

    private fun readSessions(ctx: Context): MutableList<AttendanceSession> {
        val raw = sp(ctx).getString(KEY_SESSIONS, null) ?: return mutableListOf()
        val out = mutableListOf<AttendanceSession>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    AttendanceSession(
                        classCode = o.getString("classCode"),
                        materialId = o.getString("materialId"),
                        code = o.getString("code"),
                        open = o.optBoolean("open"),
                        openedAt = o.optLong("openedAt")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeSessions(ctx: Context, list: List<AttendanceSession>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(
                JSONObject().apply {
                    put("classCode", s.classCode)
                    put("materialId", s.materialId)
                    put("code", s.code)
                    put("open", s.open)
                    put("openedAt", s.openedAt)
                }
            )
        }
        sp(ctx).edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    private fun readRecords(ctx: Context): MutableList<AttendanceRecord> {
        val raw = sp(ctx).getString(KEY_RECORDS, null) ?: return mutableListOf()
        val out = mutableListOf<AttendanceRecord>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(AttendanceRecord(o.getString("classCode"), o.getString("materialId"), o.optLong("at")))
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeRecords(ctx: Context, list: List<AttendanceRecord>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject().apply {
                    put("classCode", r.classCode)
                    put("materialId", r.materialId)
                    put("at", r.at)
                }
            )
        }
        sp(ctx).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    private fun newCode(): String = (1..CODE_LENGTH).map { CODE_CHARS.random() }.joinToString("")

    fun session(ctx: Context, classCode: String, materialId: String): AttendanceSession? =
        readSessions(ctx).firstOrNull { it.classCode == classCode && it.materialId == materialId }

    /** Membuka presensi dengan kode baru (membuka ulang menghasilkan kode baru). */
    fun open(ctx: Context, classCode: String, materialId: String): AttendanceSession {
        val list = readSessions(ctx).filter { !(it.classCode == classCode && it.materialId == materialId) }.toMutableList()
        val s = AttendanceSession(classCode, materialId, newCode(), true, System.currentTimeMillis())
        list.add(s)
        writeSessions(ctx, list)
        return s
    }

    fun close(ctx: Context, classCode: String, materialId: String) {
        val list = readSessions(ctx).map {
            if (it.classCode == classCode && it.materialId == materialId) it.copy(open = false) else it
        }
        writeSessions(ctx, list)
    }

    fun record(ctx: Context, classCode: String, materialId: String): AttendanceRecord? =
        readRecords(ctx).firstOrNull { it.classCode == classCode && it.materialId == materialId }

    fun attendedCount(ctx: Context, classCode: String, materialId: String): Int =
        readRecords(ctx).count { it.classCode == classCode && it.materialId == materialId }

    /** Mengembalikan null bila berhasil, atau pesan kesalahan bila gagal. */
    fun submit(ctx: Context, classCode: String, materialId: String, input: String): String? {
        val s = session(ctx, classCode, materialId) ?: return "Pengajar belum membuka presensi."
        if (!s.open) return "Presensi sudah ditutup."
        if (!isActive(s)) return "Kode presensi sudah kedaluwarsa. Minta pengajar membukanya kembali."
        if (record(ctx, classCode, materialId) != null) return "Kamu sudah melakukan presensi."
        if (!s.code.equals(input.trim(), ignoreCase = true)) return "Kode presensi salah."
        val list = readRecords(ctx)
        list.add(AttendanceRecord(classCode, materialId, System.currentTimeMillis()))
        writeRecords(ctx, list)
        return null
    }

    fun formatTime(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(millis))

    // ------------------------------------------------------------------ Masa berlaku kode / QR

    /** Kode presensi (kode atau QR) berlaku 15 menit sejak dibuka. */
    const val VALID_MS = 15 * 60 * 1000L

    fun isActive(s: AttendanceSession?): Boolean =
        s != null && s.open && System.currentTimeMillis() < s.openedAt + VALID_MS

    fun remainingMs(s: AttendanceSession?): Long =
        if (s == null || !s.open) 0L
        else (s.openedAt + VALID_MS - System.currentTimeMillis()).coerceAtLeast(0L)

    fun formatRemaining(ms: Long): String {
        val total = (ms / 1000L).toInt()
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    // ------------------------------------------------------------------ Presensi manual

    const val HADIR = "H"
    const val IZIN = "I"
    const val SAKIT = "S"
    const val ALPHA = "A"

    private const val KEY_ROSTER = "roster"
    private const val KEY_MARKS = "manual_marks"

    private data class RosterEntry(val classCode: String, val id: String, val name: String)
    private data class MarkEntry(val classCode: String, val materialId: String, val studentId: String, val status: String)

    private fun readRoster(ctx: Context): MutableList<RosterEntry> {
        val raw = sp(ctx).getString(KEY_ROSTER, null) ?: return mutableListOf()
        val out = mutableListOf<RosterEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(RosterEntry(o.getString("classCode"), o.getString("id"), o.getString("name")))
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeRoster(ctx: Context, list: List<RosterEntry>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject().apply {
                    put("classCode", r.classCode)
                    put("id", r.id)
                    put("name", r.name)
                }
            )
        }
        sp(ctx).edit().putString(KEY_ROSTER, arr.toString()).apply()
    }

    private fun readMarks(ctx: Context): MutableList<MarkEntry> {
        val raw = sp(ctx).getString(KEY_MARKS, null) ?: return mutableListOf()
        val out = mutableListOf<MarkEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    MarkEntry(
                        o.getString("classCode"), o.getString("materialId"),
                        o.getString("studentId"), o.getString("status")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeMarks(ctx: Context, list: List<MarkEntry>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject().apply {
                    put("classCode", m.classCode)
                    put("materialId", m.materialId)
                    put("studentId", m.studentId)
                    put("status", m.status)
                }
            )
        }
        sp(ctx).edit().putString(KEY_MARKS, arr.toString()).apply()
    }

    fun roster(ctx: Context, classCode: String): List<RosterStudent> =
        readRoster(ctx).filter { it.classCode == classCode }.map { RosterStudent(it.id, it.name) }

    /** Mengembalikan false bila nama kosong atau sudah ada di daftar kelas ini. */
    fun addStudent(ctx: Context, classCode: String, rawName: String): Boolean {
        val name = rawName.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return false
        val list = readRoster(ctx)
        if (list.any { it.classCode == classCode && it.name.equals(name, ignoreCase = true) }) return false
        list.add(RosterEntry(classCode, "S" + System.nanoTime(), name))
        writeRoster(ctx, list)
        return true
    }

    fun removeStudent(ctx: Context, classCode: String, studentId: String) {
        writeRoster(ctx, readRoster(ctx).filter { !(it.classCode == classCode && it.id == studentId) })
        writeMarks(ctx, readMarks(ctx).filter { !(it.classCode == classCode && it.studentId == studentId) })
    }

    /** Status H/I/S/A pelajar pada sebuah pertemuan, atau string kosong bila belum ditandai. */
    fun manualStatus(ctx: Context, classCode: String, materialId: String, studentId: String): String =
        readMarks(ctx).firstOrNull {
            it.classCode == classCode && it.materialId == materialId && it.studentId == studentId
        }?.status ?: ""

    /** Status kosong menghapus tanda. */
    fun setManualStatus(ctx: Context, classCode: String, materialId: String, studentId: String, status: String) {
        val list = readMarks(ctx).filter {
            !(it.classCode == classCode && it.materialId == materialId && it.studentId == studentId)
        }.toMutableList()
        if (status.isNotEmpty()) list.add(MarkEntry(classCode, materialId, studentId, status))
        writeMarks(ctx, list)
    }

    fun manualCounts(ctx: Context, classCode: String, materialId: String): Map<String, Int> {
        // Daftar pelajar kini id-nya UID dari database, jadi tidak difilter roster lokal.
        return readMarks(ctx)
            .filter { it.classCode == classCode && it.materialId == materialId }
            .groupingBy { it.status }
            .eachCount()
    }

    /** Semua tanda manual untuk pertemuan ini: studentId -> status (H/I/S/A). */
    fun manualEntries(ctx: Context, classCode: String, materialId: String): List<Pair<String, String>> =
        readMarks(ctx)
            .filter { it.classCode == classCode && it.materialId == materialId }
            .map { it.studentId to it.status }

    /** Menghapus daftar pelajar, tanda presensi, dan sesi sebuah kelas (dipakai saat kelas dihapus). */
    fun clearClass(ctx: Context, classCode: String) {
        writeRoster(ctx, readRoster(ctx).filter { it.classCode != classCode })
        writeMarks(ctx, readMarks(ctx).filter { it.classCode != classCode })
        writeSessions(ctx, readSessions(ctx).filter { it.classCode != classCode })
        writeRecords(ctx, readRecords(ctx).filter { it.classCode != classCode })
    }
}