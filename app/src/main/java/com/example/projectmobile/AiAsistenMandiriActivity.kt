package com.example.projectmobile

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** AI Asisten untuk mode mandiri (pelajar dan pengajar), memakai konteks kelas dan pertemuan. */
class AiAsistenMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private lateinit var contexts: List<AiContext>
    private var selected = -1
    private lateinit var activeSessionId: String

    private lateinit var scroll: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var chipsRow: LinearLayout
    private lateinit var etMessage: EditText
    private lateinit var tvContext: TextView
    private lateinit var attachmentMenu: LinearLayout
    private lateinit var attachmentPreview: LinearLayout
    private lateinit var lampiran: AiLampiranMandiri
    private val pendingAttachments = mutableListOf<AiAttachment>()

    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    class Msg(
        val fromUser: Boolean,
        val text: String,
        val attachments: List<AiAttachment> = emptyList(),
        val time: Long = System.currentTimeMillis()
    )

    override fun finish() {
        super.finish()
        if (UiKit.isMandiriScreen(this)) UiKit.tabTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiKit.prepareTabScreen(this)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        contexts = buildContexts()
        val initialKey = if (savedInstanceState != null) {
            savedInstanceState.getString(STATE_KEY)
        } else {
            intent.getStringExtra(EXTRA_CONTEXT_KEY)
        }
        selected = initialKey?.let { key -> contexts.indexOfFirst { it.key == key } }
            ?.takeIf { it >= 0 } ?: -1

        val roleModeKey = "$role|$mode"
        val restoredId = savedInstanceState?.getString(STATE_SESSION_ID)
        activeSessionId = when {
            restoredId != null -> restoredId
            !initialKey.isNullOrBlank() -> AiChatHistoryStore.newSessionId(role, mode)
            else -> AiChatHistoryStore.lastSessionId(this, roleModeKey)
                ?: lastSessionByRoleMode.getOrPut(roleModeKey) { AiChatHistoryStore.newSessionId(role, mode) }
        }
        lastSessionByRoleMode[roleModeKey] = activeSessionId
        AiChatHistoryStore.rememberSession(this, roleModeKey, activeSessionId)

        // Tampilkan sesi terakhir lebih awal: lokal dibaca langsung, cloud dicampur sesudahnya.
        val localHistory = runCatching {
            AiChatHistoryStore.loadLocal(this).firstOrNull { it.id == activeSessionId }
        }.getOrNull()
        if (localHistory != null && localHistory.messages.isNotEmpty()) {
            memory[activeSessionId] = localHistory.messages.map {
                Msg(it.role == "user", it.text, it.attachments, it.time)
            }.toMutableList()
        }

        lampiran = AiLampiranMandiri(this) { attachment ->
            pendingAttachments.add(attachment)
            attachmentMenu.visibility = View.GONE
            renderAttachmentPreview()
        }
        setContentView(build())
        renderMessages()
        renderAttachmentPreview()

        // Cloud menyusul: hanya dipakai bila lebih baru dari versi lokal (jangan menimpa data baru).
        lifecycleScope.launch {
            val cloud = runCatching {
                AiChatHistoryStore.loadCloud().first().firstOrNull { it.id == activeSessionId }
            }.getOrNull()
            val merged = AiChatHistoryStore.latestSession(localHistory, cloud) ?: return@launch
            if (merged.id != activeSessionId || !isAlive()) return@launch
            if (merged.messages.isNotEmpty()) {
                memory[activeSessionId] = merged.messages.map {
                    Msg(it.role == "user", it.text, it.attachments, it.time)
                }.toMutableList()
                renderMessages()
            }
        }
    }

    private fun isAlive(): Boolean = !isFinishing && !isDestroyed

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_KEY, contexts.getOrNull(selected)?.key)
        outState.putString(STATE_SESSION_ID, activeSessionId)
    }

    override fun onDestroy() {
        pending?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun memoryKey(): String = activeSessionId

    private fun setActiveSession(id: String) {
        activeSessionId = id
        lastSessionByRoleMode["$role|$mode"] = id
        AiChatHistoryStore.rememberSession(this, "$role|$mode", id)
    }

    private fun messages(): MutableList<Msg> = memory.getOrPut(memoryKey()) {
        mutableListOf(
            Msg(
                false,
                if (role == PilihPeranActivity.ROLE_PENGAJAR) "Halo! Aku TemanStudi. Ada yang bisa kubantu untuk kelasmu hari ini?"
                else "Halo! Aku TemanStudi. Materi apa yang ingin kamu pelajari hari ini?"
            )
        )
    }

    // ------------------------------------------------------------------ Konteks

    private fun buildContexts(): List<AiContext> {
        val out = mutableListOf<AiContext>()
        if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            for (c in TeacherClassStore.all(this)) {
                out.add(AiContext("${c.code}|0", "${c.name}  •  Umum", c.code, c.name, c.topic, 0, null, "", ""))
                TeacherClassStore.materials(this, c.code).forEachIndexed { i, m ->
                    out.add(AiContext("${c.code}|${i + 1}", "${c.name}  •  Pertemuan ${i + 1}", c.code, c.name, c.topic, i + 1, m.title, m.description, m.fileName))
                }
            }
        } else {
            for (c in ClassStore.joined(this)) {
                out.add(AiContext("${c.code}|0", "${c.name}  •  Umum", c.code, c.name, c.field, 0, null, "", ""))
                for (m in ClassStore.meetings(this, c)) {
                    out.add(AiContext("${c.code}|${m.number}", "${c.name}  •  Pertemuan ${m.number}", c.code, c.name, c.field, m.number, m.title, m.description, m.fileName))
                }
            }
        }
        return out
    }

    private fun current(): AiContext = contexts.getOrNull(selected)
        ?: AiContext(UNSELECTED_CONTEXT_KEY, "Belum memilih materi", null, "", "", 0, null, "", "")

    private fun contextLabel(): String = contexts.getOrNull(selected)?.label ?: "Belum memilih materi"

    // ------------------------------------------------------------------ Tampilan

    private fun build(): View {
        val bg = color(R.color.inst_bg)
        val navy = color(R.color.inst_navy)
        val muted = color(R.color.inst_muted)
        val primary = color(R.color.inst_primary)
        val white = color(R.color.inst_white)
        val border = color(R.color.inst_border)
        val pastelBlue = color(R.color.inst_pastel_blue)

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Kelola AI Asisten") { finish() })

        // Baris atas: tombol kotak histori (kiri luar) + kartu header asisten (kanan)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val historyBtn = FrameLayout(this).apply {
            background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 12, border)
            contentDescription = "Riwayat obrolan"
            isClickable = true
            isFocusable = true
            setOnClickListener { showHistoryDialog() }
            addView(
                UiKit.icon(this@AiAsistenMandiriActivity, R.drawable.ic_history, 20, navy),
                FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER)
            )
        }
        headerRow.addView(historyBtn, LinearLayout.LayoutParams(px(44), px(44)))

        val header = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), px(14), px(14), px(14))
            background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 16, border)
        }
        val botBox = FrameLayout(this).apply {
            background = UiKit.rounded(this@AiAsistenMandiriActivity, pastelBlue, 14)
        }
        botBox.addView(
            UiKit.icon(this, R.drawable.ic_nav_robot, 26, primary),
            FrameLayout.LayoutParams(px(26), px(26), Gravity.CENTER)
        )
        header.addView(botBox, LinearLayout.LayoutParams(px(48), px(48)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, "TemanStudi AI Assistant", 16f, navy, true))
        col.addView(
            UiKit.tv(this, "Asisten belajar pribadi kamu", 13f, muted),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        header.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        headerRow.addView(header, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        root.addView(headerRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 20, end = 20, top = 4))

        // Kartu Konteks Belajar (selebar penuh di bawah baris header)
        val ctxCard = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), px(10), px(14), px(10))
            background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 14, border)
            isClickable = true
            isFocusable = true
            setOnClickListener { pickContext() }
        }
        val ctxCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ctxCol.addView(UiKit.tv(this, "Konteks Belajar", 11f, muted))
        tvContext = UiKit.tv(this, contextLabel(), 13f, navy, true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        ctxCol.addView(tvContext, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2))
        ctxCard.addView(ctxCol, UiKit.params(this, 0, UiKit.WRAP, weight = 1f, end = 8))
        ctxCard.addView(
            UiKit.icon(this, R.drawable.ic_chevron_down, 18, muted),
            LinearLayout.LayoutParams(px(18), px(18))
        )
        root.addView(ctxCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 20, end = 20, top = 10))

        // Percakapan
        scroll = ScrollView(this).apply { isFillViewport = true }
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(8), px(16), px(8))
        }
        scroll.addView(list, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        root.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // Saran cepat (horizontal, di atas input)
        val chipsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(px(16), px(4), px(16), px(8))
            setBackgroundColor(bg)
        }
        chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chipsScroll.addView(chipsRow)

        attachmentMenu = lampiran.buildPopover { attachmentMenu.visibility = View.GONE }
        root.addView(attachmentMenu, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 16, end = 16, bottom = 8))
        root.addView(chipsScroll)
        attachmentPreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        root.addView(attachmentPreview, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 16, end = 16, bottom = 8))

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val attachButton = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Lampirkan file"
            setOnClickListener {
                attachmentMenu.visibility = if (attachmentMenu.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            addView(
                UiKit.icon(this@AiAsistenMandiriActivity, R.drawable.ic_attach, 24, muted),
                FrameLayout.LayoutParams(px(24), px(24), Gravity.CENTER)
            )
        }
        inputRow.addView(attachButton, LinearLayout.LayoutParams(px(40), px(44)))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 18, border)
            setPadding(px(10), px(6), px(10), px(6))
        }
        inputRow.addView(bar, UiKit.params(this, 0, UiKit.WRAP, weight = 1f, start = 8))
        etMessage = EditText(this).apply {
            hint = "Tanyakan sesuatu..."
            textSize = 14f
            setTextColor(navy)
            setHintTextColor(color(R.color.inst_hint_input))
            background = null
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 4
            setPadding(px(12), px(10), px(12), px(10))
        }
        bar.addView(etMessage, UiKit.params(this, 0, UiKit.WRAP, weight = 1f, start = 4, end = 4))
        val sendButton = FrameLayout(this).apply {
            background = UiKit.rounded(this@AiAsistenMandiriActivity, primary, 20)
            isClickable = true
            isFocusable = true
            contentDescription = "Kirim pesan"
            setOnClickListener { sendFromField() }
            addView(
                UiKit.icon(this@AiAsistenMandiriActivity, R.drawable.ic_send, 20, white),
                FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER)
            )
        }
        bar.addView(sendButton, LinearLayout.LayoutParams(px(40), px(40)))
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(white)
            setPadding(px(16), px(8), px(16), px(12))
        }
        wrap.addView(inputRow, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        wrap.addView(
            UiKit.tv(this, "Periksa kembali jawaban AI untuk memastikan keakuratannya.", 10f, muted)
                .apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        root.addView(wrap, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        root.addView(UiKit.bottomNav(this, "AI", role, UiKit.modeOf(intent)))
        return root
    }

    private fun showHistoryDialog() {
        AiHistorySheet.show(
            activity = this,
            role = role,
            mode = mode,
            onNewChat = { newChat() }
        ) { picked ->
            pending?.let { handler.removeCallbacks(it) }
            pending = null
            setActiveSession(picked.id)
            if (picked.contextKey.isNotBlank()) {
                selected = contexts.indexOfFirst { it.key == picked.contextKey }
                    .takeIf { it >= 0 } ?: -1
                tvContext.text = contextLabel()
            }
            val msgs = picked.messages.map { m ->
                Msg(m.role == "user", m.text, m.attachments, m.time)
            }.toMutableList()
            if (msgs.isEmpty()) {
                memory.remove(activeSessionId)
            } else {
                memory[activeSessionId] = msgs
            }
            renderMessages()
            UiKit.toast(this, "Riwayat dimuat: ${picked.title}")
        }
    }

    private fun bubble(m: Msg): View {
        val primary = color(R.color.inst_primary)
        val white = color(R.color.inst_white)
        val navy = color(R.color.inst_navy)
        val border = color(R.color.inst_border)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (m.fromUser) Gravity.END else Gravity.START
        }
        if (m.fromUser) {
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = UiKit.rounded(this@AiAsistenMandiriActivity, primary, 16)
                setPadding(px(14), px(10), px(14), px(10))
            }
            if (m.text.isNotBlank()) {
                content.addView(UiKit.tv(this, m.text, 14f, white).apply { maxWidth = px(270) })
            }
            m.attachments.forEach { content.addView(attachmentChip(it, white, deletable = false)) }
            row.addView(content)
        } else {
            val avatar = FrameLayout(this).apply {
                background = UiKit.rounded(this@AiAsistenMandiriActivity, primary, 20)
            }
            avatar.addView(
                UiKit.icon(this, R.drawable.ic_nav_robot, 20, white),
                FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER)
            )
            row.addView(avatar, LinearLayout.LayoutParams(px(40), px(40)))
            row.addView(
                UiKit.tv(this, m.text, 14f, navy).apply {
                    maxWidth = px(280)
                    background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 16, border)
                    setPadding(px(14), px(10), px(14), px(10))
                },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 8)
            )
        }
        return row
    }

    private fun renderMessages(typing: Boolean = false) {
        list.removeAllViews()
        val conversation = messages()
        for (m in conversation) list.addView(bubble(m), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        renderChips(
            show = conversation.size == 1 && !conversation[0].fromUser && !typing
        )
        if (typing) list.addView(bubble(Msg(false, "Sedang menyusun jawaban...")), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun renderChips(show: Boolean) {
        chipsRow.removeAllViews()
        if (!show) return
        val primary = color(R.color.inst_primary)
        val white = color(R.color.inst_white)
        AiConfig.suggestions(role).forEachIndexed { index, suggestion ->
            val chip = UiKit.tv(this@AiAsistenMandiriActivity, suggestion, 12f, primary).apply {
                maxLines = 1
                background = UiKit.rounded(this@AiAsistenMandiriActivity, white, 18, primary)
                setPadding(px(14), px(8), px(14), px(8))
                isClickable = true
                isFocusable = true
                setOnClickListener { ask(suggestion) }
            }
            chipsRow.addView(chip)
            if (index < AiConfig.suggestions(role).lastIndex) {
                chipsRow.addView(View(this), LinearLayout.LayoutParams(px(8), px(1)))
            }
        }
    }

    private fun renderAttachmentPreview() {
        attachmentPreview.removeAllViews()
        attachmentPreview.visibility = if (pendingAttachments.isEmpty()) View.GONE else View.VISIBLE
        pendingAttachments.forEachIndexed { index, attachment ->
            attachmentPreview.addView(
                attachmentChip(attachment, color(R.color.inst_navy), deletable = true) {
                    pendingAttachments.removeAt(index)
                    renderAttachmentPreview()
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 6)
            )
        }
    }

    private fun attachmentChip(
        attachment: AiAttachment,
        textColor: Int,
        deletable: Boolean,
        onRemove: (() -> Unit)? = null
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(px(10), px(7), px(10), px(7))
        val chipWhite = color(R.color.inst_white)
        val chipBorder = color(R.color.inst_border)
        val chipMuted = color(R.color.inst_muted)
        background = UiKit.rounded(
            this@AiAsistenMandiriActivity,
            if (deletable) chipWhite else Color.TRANSPARENT,
            12,
            if (deletable) chipBorder else Color.TRANSPARENT
        )
        val iconRes = when (attachment.kind) {
            "foto" -> R.drawable.ic_image
            "video" -> R.drawable.ic_video
            "dokumen" -> R.drawable.ic_description
            else -> R.drawable.ic_folder
        }
        addView(
            UiKit.icon(this@AiAsistenMandiriActivity, iconRes, 18, textColor),
            LinearLayout.LayoutParams(px(18), px(18))
        )
        addView(
            UiKit.tv(this@AiAsistenMandiriActivity, attachment.name.ifBlank { "Lampiran" }, 12f, textColor).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
            },
            UiKit.params(this@AiAsistenMandiriActivity, 0, UiKit.WRAP, start = 8, weight = 1f)
        )
        if (deletable && onRemove != null) {
            val closeIcon = ImageView(this@AiAsistenMandiriActivity).apply {
                setImageResource(R.drawable.ic_close)
                setColorFilter(chipMuted)
                contentDescription = "Hapus lampiran"
                isClickable = true
                isFocusable = true
                setOnClickListener { onRemove() }
            }
            addView(closeIcon, LinearLayout.LayoutParams(px(28), px(28)))
        }
    }

    // ------------------------------------------------------------------ Aksi

    private fun pickContext() {
        if (contexts.isEmpty()) {
            UiKit.toast(this, "Belum ada materi yang bisa dipilih")
            return
        }
        ClassActionSheet.show(
            this,
            "Pilih Konteks Belajar",
            contexts.map { context ->
                ClassActionSheet.Row(
                    iconRes = R.drawable.ic_description,
                    label = context.label,
                    checked = contexts.getOrNull(selected)?.key == context.key
                ) {
                    selected = contexts.indexOfFirst { it.key == context.key }
                    tvContext.text = contextLabel()
                    renderMessages()
                }
            }
        )
    }

    private fun newChat() {
        pending?.let { handler.removeCallbacks(it) }
        pending = null
        setActiveSession(AiChatHistoryStore.newSessionId(role, mode))
        pendingAttachments.clear()
        attachmentMenu.visibility = View.GONE
        renderAttachmentPreview()
        renderMessages()
        UiKit.toast(this, "Percakapan baru dimulai")
    }

    private fun sendFromField() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty() && pendingAttachments.isEmpty()) return
        val attachments = pendingAttachments.toList()
        if (!ask(text, attachments)) return
        etMessage.setText("")
        pendingAttachments.clear()
        renderAttachmentPreview()
    }

    private fun ask(text: String, attachments: List<AiAttachment> = emptyList()): Boolean {
        if (pending != null) return false
        val key = memoryKey()
        val c = current()
        messages().add(Msg(true, text, attachments))
        renderMessages(typing = true)
        val task = Runnable {
            pending = null
            val answer = AiConfig.engine.reply(this, c, role, text, attachments)
            val conv = memory.getOrPut(key) { mutableListOf() }
            conv.add(Msg(false, answer))
            val firstUser = conv.firstOrNull { it.fromUser }
            val historyTitle = firstUser?.text?.takeIf { it.isNotBlank() }
                ?: firstUser?.attachments?.firstOrNull()?.name?.takeIf { it.isNotBlank() }
                ?: text.ifBlank { "Obrolan" }
            val msgs = conv.map { m ->
                AiChatMessage(if (m.fromUser) "user" else "bot", m.text, m.time, m.attachments)
            }
            val history = AiChatHistory(
                id = key,
                title = historyTitle.take(40),
                messages = msgs,
                timestamp = System.currentTimeMillis(),
                role = role,
                mode = mode,
                contextKey = c.key,
                contextLabel = c.label
            )
            AiChatHistoryStore.saveLocal(this, history)
            lifecycleScope.launch {
                AiChatHistoryStore.saveCloud(history)
            }
            if (!isFinishing && memoryKey() == key) {
                renderMessages()
            }
        }
        pending = task
        handler.postDelayed(task, 600L)
        return true
    }

    private fun color(resId: Int): Int = ContextCompat.getColor(this, resId)

    companion object {
        const val EXTRA_CONTEXT_KEY = "extra_ai_context_key"
        private const val STATE_KEY = "state_ai_context"
        private const val STATE_SESSION_ID = "state_ai_session_id"
        private const val UNSELECTED_CONTEXT_KEY = "belum-memilih-materi"
        private val memory = mutableMapOf<String, MutableList<Msg>>()
        private val lastSessionByRoleMode = mutableMapOf<String, String>()
    }
}
