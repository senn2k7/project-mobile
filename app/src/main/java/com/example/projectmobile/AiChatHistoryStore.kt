package com.example.projectmobile

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AiChatMessage(
    val role: String,
    val text: String,
    val time: Long = System.currentTimeMillis(),
    val attachments: List<AiAttachment> = emptyList()
)

data class AiChatHistory(
    val id: String,
    val title: String,
    val messages: List<AiChatMessage>,
    val timestamp: Long = System.currentTimeMillis(),
    val role: String = "",
    val mode: String = "",
    val contextKey: String = "",
    val contextLabel: String = ""
) {
    fun toJson(): JSONObject {
        val m = JSONArray()
        messages.forEach { msg ->
            val attArr = JSONArray()
            msg.attachments.forEach { a ->
                attArr.put(JSONObject().apply {
                    put("uri", a.uri)
                    put("name", a.name)
                    put("kind", a.kind)
                    put("mimeType", a.mimeType)
                })
            }
            m.put(JSONObject().apply {
                put("role", msg.role)
                put("text", msg.text)
                put("time", msg.time)
                if (msg.attachments.isNotEmpty()) put("attachments", attArr)
            })
        }
        return JSONObject().apply {
            put("id", id)
            put("title", title)
            put("timestamp", timestamp)
            put("role", role)
            put("mode", mode)
            put("contextKey", contextKey)
            put("contextLabel", contextLabel)
            put("messages", m)
        }
    }

    companion object {
        fun fromJson(o: JSONObject): AiChatHistory {
            val arr = o.optJSONArray("messages") ?: JSONArray()
            val list = mutableListOf<AiChatMessage>()
            for (i in 0 until arr.length()) {
                val it = arr.optJSONObject(i) ?: continue
                val attArr = it.optJSONArray("attachments")
                val atts = mutableListOf<AiAttachment>()
                if (attArr != null) {
                    for (j in 0 until attArr.length()) {
                        val a = attArr.optJSONObject(j) ?: continue
                        atts.add(
                            AiAttachment(
                                uri = a.optString("uri", ""),
                                name = a.optString("name", ""),
                                kind = a.optString("kind", "file"),
                                mimeType = a.optString("mimeType", "")
                            )
                        )
                    }
                }
                list.add(
                    AiChatMessage(
                        role = it.optString("role", "user"),
                        text = it.optString("text", ""),
                        time = it.optLong("time", 0L),
                        attachments = atts
                    )
                )
            }
            return AiChatHistory(
                id = o.optString("id"),
                title = o.optString("title"),
                messages = list,
                timestamp = o.optLong("timestamp", 0L),
                role = o.optString("role", ""),
                mode = o.optString("mode", ""),
                contextKey = o.optString("contextKey", ""),
                contextLabel = o.optString("contextLabel", "")
            )
        }
    }
}

object AiChatHistoryStore {
    private const val PREF_NAME = "temanstudi_ai_chat_history"
    private const val MAX_LOCAL = 50

    fun newSessionId(role: String, mode: String): String =
        "${mode.ifBlank { "umum" }}_${role.ifBlank { "user" }}_${System.currentTimeMillis()}"

    /** Id percakapan terakhir per scope (mis. institusi|pengajar|kelasX) agar obrolan tersambung lagi. */
    fun lastSessionId(ctx: Context, scope: String): String? =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString("last_$scope", null)

    fun rememberSession(ctx: Context, scope: String, id: String) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString("last_$scope", id).apply()
    }

    internal fun historiesToJson(list: List<AiChatHistory>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    internal fun jsonToHistories(json: String?): List<AiChatHistory> {
        if (json.isNullOrBlank()) return emptyList()
        val arr = JSONArray(json)
        val out = mutableListOf<AiChatHistory>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(AiChatHistory.fromJson(o))
        }
        return out
    }

    fun mergeHistories(
        local: List<AiChatHistory>,
        cloud: List<AiChatHistory>,
        limit: Int = MAX_LOCAL
    ): List<AiChatHistory> {
        val byId = LinkedHashMap<String, AiChatHistory>()
        for (item in local + cloud) {
            if (item.id.isBlank()) continue
            val existing = byId[item.id]
            if (existing == null ||
                item.timestamp > existing.timestamp ||
                (item.timestamp == existing.timestamp && item.messages.size > existing.messages.size)
            ) {
                byId[item.id] = item
            }
        }
        return byId.values.sortedByDescending { it.timestamp }.take(limit)
    }

    fun filterHistories(
        list: List<AiChatHistory>,
        role: String = "",
        mode: String = ""
    ): List<AiChatHistory> {
        return list.filter { h ->
            val roleOk = if (role.isBlank()) true else {
                h.role == role ||
                    (h.role.isBlank() && (h.id.startsWith("$role|") || h.id.startsWith("institusi|$role|")))
            }
            val modeOk = if (mode.isBlank()) true else {
                when {
                    h.mode.isNotBlank() -> h.mode == mode
                    mode == ModePembelajaranActivity.MODE_INSTITUSI -> h.id.startsWith("institusi|")
                    else -> !h.id.startsWith("institusi|")
                }
            }
            roleOk && modeOk
        }
    }

    // ---- Local (jalur 1: cepat, langsung tampil) ----
    @Volatile
    private var lastPreloadAt = 0L
    @Volatile
    private var lastPreloadUid = ""
    private const val PRELOAD_COOLDOWN_MS = 60_000L

    fun saveLocal(ctx: Context, history: AiChatHistory) = synchronized(this) {
        val list = loadLocal(ctx).toMutableList()
        val idx = list.indexOfFirst { it.id == history.id }
        if (idx >= 0) list[idx] = history else list.add(history)
        list.sortByDescending { it.timestamp }
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString("histories", historiesToJson(list.take(MAX_LOCAL))).apply()
    }

    fun loadLocal(ctx: Context): List<AiChatHistory> = try {
        val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        jsonToHistories(sp.getString("histories", null))
    } catch (_: Exception) { emptyList() }

    fun deleteLocal(ctx: Context, id: String) = synchronized(this) {
        val list = loadLocal(ctx).filterNot { it.id == id }
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString("histories", historiesToJson(list)).apply()
    }

    internal fun inferScope(h: AiChatHistory): String? = when {
        h.mode == ModePembelajaranActivity.MODE_INSTITUSI && h.contextKey.isNotBlank() -> h.contextKey
        h.mode == ModePembelajaranActivity.MODE_MANDIRI && h.role.isNotBlank() -> "${h.role}|${h.mode}"
        else -> null
    }

    internal fun mergeIntoLocal(ctx: Context, cloud: List<AiChatHistory>) = synchronized(this) {
        if (cloud.isEmpty()) return@synchronized
        val merged = mergeHistories(loadLocal(ctx), cloud)
        val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val editor = sp.edit().putString("histories", historiesToJson(merged))
        // Pulihkan sesi terakhir per scope bila lokal belum punya (mis. setelah reinstall/ganti HP)
        val restoredScopes = HashSet<String>()
        for (h in merged) {
            val scope = inferScope(h) ?: continue
            if (restoredScopes.add(scope) && sp.getString("last_$scope", null).isNullOrBlank()) {
                editor.putString("last_$scope", h.id)
            }
        }
        editor.apply()
    }

    /**
     * Pra-muat seluruh history AI dari Firestore ke cache lokal saat user masuk ke aplikasi.
     * Ketika user membuka fitur AI (Institusi maupun Mandiri), riwayat langsung tersedia instan.
     */
    fun preloadCloud(ctx: Context) {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return
        val now = System.currentTimeMillis()
        if (uid == lastPreloadUid && now - lastPreloadAt < PRELOAD_COOLDOWN_MS) return
        lastPreloadUid = uid
        lastPreloadAt = now
        val app = ctx.applicationContext
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("ai_chat_history").document(uid)
            .collection("histories")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(MAX_LOCAL.toLong())
            .get()
            .addOnSuccessListener { snap ->
                val list = snap.documents.mapNotNull { parseCloudDoc(it) }
                mergeIntoLocal(app, list)
            }
    }

    private fun parseCloudDoc(doc: com.google.firebase.firestore.DocumentSnapshot): AiChatHistory? = try {
        val msgsJson = doc.getString("messages") ?: "[]"
        val o = JSONObject().apply {
            put("id", doc.getString("id") ?: doc.id)
            put("title", doc.getString("title") ?: "Tanpa judul")
            put("timestamp", doc.getLong("timestamp") ?: 0L)
            put("role", doc.getString("role") ?: "")
            put("mode", doc.getString("mode") ?: "")
            put("contextKey", doc.getString("contextKey") ?: "")
            put("contextLabel", doc.getString("contextLabel") ?: "")
            put("messages", JSONArray(msgsJson))
        }
        AiChatHistory.fromJson(o)
    } catch (_: Exception) { null }

    // ---- Cloud (jalur 2: Firestore, real-time snapshot) ----
    suspend fun saveCloud(history: AiChatHistory): Result<Unit> = try {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            ?: return Result.failure(Exception("Belum login"))
        val msgsJson = history.toJson().optJSONArray("messages")?.toString() ?: "[]"
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        db.collection("ai_chat_history").document(uid)
            .collection("histories").document(history.id)
            .set(mapOf(
                "id" to history.id,
                "title" to history.title,
                "timestamp" to history.timestamp,
                "role" to history.role,
                "mode" to history.mode,
                "contextKey" to history.contextKey,
                "contextLabel" to history.contextLabel,
                "messages" to msgsJson
            )).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun deleteCloud(id: String): Result<Unit> = try {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            ?: return Result.failure(Exception("Belum login"))
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("ai_chat_history").document(uid)
            .collection("histories").document(id)
            .delete().await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    fun loadCloud(): Flow<List<AiChatHistory>> = callbackFlow {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { close(); return@callbackFlow }
        val reg = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("ai_chat_history").document(uid)
            .collection("histories").orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { parseCloudDoc(it) }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // ---- Gabungan (lokal dulu agar cepat, lalu merge lokal + cloud real-time) ----
    /** Pilih versi terbaru untuk satu sesi: lokal atau cloud; jika sama, yang lebih banyak pesan menang. */
    internal fun latestSession(local: AiChatHistory?, cloud: AiChatHistory?): AiChatHistory? = when {
        local == null -> cloud
        cloud == null -> local
        cloud.timestamp > local.timestamp -> cloud
        local.timestamp > cloud.timestamp -> local
        else -> if (cloud.messages.size >= local.messages.size) cloud else local
    }

    /** Baca satu sesi: lokal dulu (instan), lalu cloud; pemilik data terbaru menang. */
    suspend fun loadSession(ctx: Context, id: String): AiChatHistory? {
        val local = loadLocal(ctx).firstOrNull { it.id == id }
        val cloud = try {
            loadCloud().first().firstOrNull { it.id == id }
        } catch (_: Exception) {
            null
        }
        return latestSession(local, cloud)
    }

    fun loadMerged(
        ctx: Context,
        role: String = "",
        mode: String = ""
    ): Flow<List<AiChatHistory>> = flow {
        val initialLocal = filterHistories(loadLocal(ctx), role, mode)
        emit(initialLocal)
        try {
            emitAll(
                loadCloud().map { cloud ->
                    filterHistories(mergeHistories(loadLocal(ctx), cloud), role, mode)
                }
            )
        } catch (_: Exception) { /* offline: lokal saja */ }
    }
}

// Extension: Coroutine Task -> await
suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T =
    suspendCancellableCoroutine { cont ->
        addOnSuccessListener { if (cont.isActive) cont.resume(it) }
        addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
    }