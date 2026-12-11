package com.example.projectmobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.gms.tasks.Tasks

data class DiscussionMessage(
    val id: String,
    val classCode: String,
    val role: String,
    val sender: String,
    val text: String,
    val at: Long,
    val senderUid: String = ""
)

/**
 * Pesan diskusi per kelas mandiri. Disimpan di perangkat (SharedPreferences)
 * sampai terhubung ke server, jadi pengajar dan pelajar baru saling melihat
 * pesan kalau memakai perangkat yang sama.
 */
object DiscussionStore {

    private const val PREFS = "discussion_prefs"
    private const val KEY = "messages"
    const val MAX_LENGTH = 1000

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

    private fun read(ctx: Context): MutableList<DiscussionMessage> {
        val raw = sp(ctx).getString(KEY, null) ?: return mutableListOf()
        val out = mutableListOf<DiscussionMessage>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    DiscussionMessage(
                        id = o.getString("id"),
                        classCode = o.getString("classCode"),
                        role = o.optString("role"),
                        sender = o.optString("sender"),
                        text = o.optString("text"),
                        at = o.optLong("at"),
                        senderUid = o.optString("senderUid")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun write(ctx: Context, list: List<DiscussionMessage>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("classCode", m.classCode)
                    put("role", m.role)
                    put("sender", m.sender)
                    put("text", m.text)
                    put("at", m.at)
                    if (m.senderUid.isNotBlank()) put("senderUid", m.senderUid)
                }
            )
        }
        sp(ctx).edit().putString(KEY, arr.toString()).apply()
    }

    /** Pesan sebuah kelas, yang paling lama di atas. */
    fun messages(ctx: Context, classCode: String): List<DiscussionMessage> =
        read(ctx).filter { it.classCode == classCode }.sortedBy { it.at }

    fun count(ctx: Context, classCode: String): Int = read(ctx).count { it.classCode == classCode }

    /**
     * Gabungkan pesan dari cloud ke cache lokal.
     * Pesan dengan id sama ditimpa; pesan lokal yang belum ada di cloud
     * (belum terkirim atau gagal sinkron) tetap dipertahankan.
     */
    fun mergeClassMessages(ctx: Context, classCode: String, incoming: List<DiscussionMessage>) {
        val others = read(ctx).filter { it.classCode != classCode }
        val merged = LinkedHashMap<String, DiscussionMessage>()
        read(ctx).filter { it.classCode == classCode }.forEach { merged[it.id] = it }
        incoming.forEach { merged[it.id] = it }
        write(ctx, others + merged.values.toList())
    }

    fun removeMessage(ctx: Context, classCode: String, messageId: String) {
        val list = read(ctx)
        val filtered = list.filter { !(it.classCode == classCode && it.id == messageId) }
        write(ctx, filtered)
    }

    fun send(
        ctx: Context,
        classCode: String,
        role: String,
        mode: String,
        text: String,
        senderUid: String = "",
        senderName: String = ""
    ): DiscussionMessage {
        val clean = text.trim().take(MAX_LENGTH)
        val name = senderName.trim().ifBlank {
            ProfileStore.get(ctx, role, mode, ProfileStore.NAMA).ifBlank {
                if (role == PilihPeranActivity.ROLE_PENGAJAR) "Pengajar" else "Pelajar"
            }
        }
        val list = read(ctx)
        val now = System.currentTimeMillis()
        val suffix = if (senderUid.isBlank()) "" else "_${senderUid.take(8)}"
        val m = DiscussionMessage("D$now$suffix", classCode, role, name, clean, now, senderUid)
        list.add(m)
        write(ctx, list)
        return m
    }
}
