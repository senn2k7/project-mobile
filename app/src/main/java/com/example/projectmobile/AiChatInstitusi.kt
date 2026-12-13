package com.example.projectmobile

import android.content.Context
import com.example.projectmobile.ui.pengajar.institusi.PesanChatAi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Sesi obrolan AI untuk mode institusi (pelajar & pengajar).
 * Satu sumber untuk dua layar; riwayat disimpan lokal (instan) lalu cloud (real-time).
 */
object AiChatInstitusi {

    private val sessions = mutableMapOf<String, MutableStateFlow<List<PesanChatAi>>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeSession = mutableMapOf<String, String>()
    private val sessionVersion = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observable(scope: String, role: String): Flow<List<PesanChatAi>> =
        sessionVersion.flatMapLatest { session(currentSessionId(scope), role) }

    fun greeting(role: String): String =
        if (role == PilihPeranActivity.ROLE_PENGAJAR) "Halo! Aku TemanStudi. Ada yang bisa kubantu untuk kelasmu hari ini?"
        else "Halo! Aku TemanStudi. Materi apa yang ingin kamu pelajari hari ini?"

    /** Kunci "scope" sesi per role+ruang (mis. kelas), bukan per percakapan. */
    fun scopeKey(role: String, extra: String = ""): String =
        "institusi|$role|${extra.ifBlank { "pengajar" }}"

    /** Id percakapan aktif; dipakai agar tiap obrolan tersimpan terpisah. */
    fun currentSessionId(scope: String): String =
        activeSession.getOrPut(scope) { AiChatHistoryStore.newSessionId(roleOfScope(scope), "institusi") }

    fun useSession(ctx: Context, scope: String, historyId: String) {
        activeSession[scope] = historyId
        AiChatHistoryStore.rememberSession(ctx.applicationContext, scope, historyId)
        sessionVersion.value = sessionVersion.value + 1
    }

    private fun roleOfScope(scope: String): String = scope.split("|").getOrNull(1).orEmpty()

    fun session(id: String, role: String): MutableStateFlow<List<PesanChatAi>> =
        sessions.getOrPut(id) {
            MutableStateFlow(
                listOf(PesanChatAi("sapaan_awal", greeting(role), false, System.currentTimeMillis() - 60_000L))
            )
        }

    fun send(ctx: Context, scope: String, role: String, text: String): Result<Unit> {
        val t = text.trim()
        if (t.isBlank()) return Result.failure(Exception("Pesan tidak boleh kosong"))
        val now = System.currentTimeMillis()
        val id = currentSessionId(scope)
        val flow = session(id, role)
        val answer = AiConfig.engine.reply(ctx, contextFor(scope), role, t)
        flow.value = flow.value +
            PesanChatAi("user_$now", t, true, now) +
            PesanChatAi("bot_${now + 1}", answer, false, now + 1)
        persist(ctx, scope, id, flow.value)
        return Result.success(Unit)
    }

    fun replace(ctx: Context, scope: String, messages: List<PesanChatAi>, role: String) {
        if (messages.isEmpty()) return
        val id = currentSessionId(scope)
        session(id, role).value = messages
        persist(ctx, scope, id, messages)
    }

    fun reset(ctx: Context, scope: String, role: String) {
        val id = AiChatHistoryStore.newSessionId(role, "institusi")
        activeSession[scope] = id
        AiChatHistoryStore.rememberSession(ctx.applicationContext, scope, id)
        session(id, role).value = listOf(
            PesanChatAi("sapaan_awal", greeting(role), false, System.currentTimeMillis())
        )
        sessionVersion.value = sessionVersion.value + 1
    }

    /** Muat riwayat: lokal dulu (cepat), lalu cloud bila ada versi lebih baru. */
    fun hydrate(ctx: Context, scope: String, role: String) {
        val app = ctx.applicationContext
        val id = activeSession.getOrPut(scope) {
            AiChatHistoryStore.lastSessionId(app, scope)
                ?: AiChatHistoryStore.newSessionId(role, "institusi")
        }
        val local = runCatching { AiChatHistoryStore.loadLocal(app).firstOrNull { it.id == id } }.getOrNull()
        if (local != null && local.messages.isNotEmpty()) applyHistory(id, local.messages)
        this.scope.launch {
            val cloud = runCatching {
                AiChatHistoryStore.loadCloud().first().firstOrNull { it.id == id }
            }.getOrNull()
            val merged = AiChatHistoryStore.latestSession(local, cloud) ?: return@launch
            applyHistory(id, merged.messages)
        }
    }

    private fun applyHistory(id: String, msgs: List<AiChatMessage>) {
        val mapped = msgs.map { PesanChatAi(it.time.toString(), it.text, it.role == "user", it.time) }
        if (mapped.isEmpty()) return
        sessions.getOrPut(id) { MutableStateFlow(mapped) }.value = mapped
    }

    private fun persist(ctx: Context, scope: String, id: String, list: List<PesanChatAi>) {
        val app = ctx.applicationContext
        val firstUser = list.firstOrNull { it.isDariUser }
        val history = AiChatHistory(
            id = id,
            title = (firstUser?.teks?.takeIf { t -> t.isNotBlank() } ?: "Obrolan baru").take(40),
            messages = list.map { AiChatMessage(if (it.isDariUser) "user" else "bot", it.teks, it.waktu) },
            timestamp = System.currentTimeMillis(),
            role = roleOfScope(scope),
            mode = ModePembelajaranActivity.MODE_INSTITUSI,
            contextKey = scope,
            contextLabel = scope.substringAfterLast("|")
        )
        AiChatHistoryStore.rememberSession(app, scope, id)
        runCatching { AiChatHistoryStore.saveLocal(app, history) }
        this.scope.launch { runCatching { AiChatHistoryStore.saveCloud(history) } }
    }

    private fun contextFor(scope: String) = AiContext(scope, scope, null, "", "", 0, null, "", "")
}
