package com.example.projectmobile

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** AI Asisten untuk mode mandiri (pelajar dan pengajar), memakai konteks kelas dan pertemuan. */
class AiAsistenMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var contexts: List<AiContext>
    private var selected = -1

    private lateinit var scroll: ScrollView
    private lateinit var list: LinearLayout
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
        val attachments: List<AiAttachment> = emptyList()
    )

    override fun finish() {
        super.finish()
        if (UiKit.isMandiriScreen(this)) UiKit.tabTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiKit.prepareTabScreen(this)
        role = UiKit.roleOf(intent)
        contexts = buildContexts()
        val initialKey = if (savedInstanceState != null) {
            savedInstanceState.getString(STATE_KEY)
        } else {
            intent.getStringExtra(EXTRA_CONTEXT_KEY)
        }
        selected = initialKey?.let { key -> contexts.indexOfFirst { it.key == key } }
            ?.takeIf { it >= 0 } ?: -1
        lampiran = AiLampiranMandiri(this) { attachment ->
            pendingAttachments.add(attachment)
            attachmentMenu.visibility = View.GONE
            renderAttachmentPreview()
        }
        setContentView(build())
        renderMessages()
        renderAttachmentPreview()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_KEY, contexts.getOrNull(selected)?.key)
    }

    override fun onDestroy() {
        pending?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun memoryKey(): String = "$role|${current().key}"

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
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Kelola AI Asisten") { finish() })

        // Header asisten
        val header = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(16), px(14), px(16), px(14))
        }
        header.addView(UiKit.circleIcon(this, R.drawable.ic_bot, UiKit.PRIMARY, UiKit.SOFT, 52, 30))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, "TemanStudi AI Assistant", 16f, UiKit.NAVY, true))
        col.addView(
            UiKit.tv(this, "Asisten belajar pribadi kamu", 12.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        header.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        header.addView(
            UiKit.tv(this, "+", 28f, UiKit.PRIMARY, true).apply {
                gravity = Gravity.CENTER
                setPadding(px(8), 0, px(4), 0)
                isClickable = true
                isFocusable = true
                setOnClickListener { newChat() }
            }
        )
        root.addView(header, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 20, end = 20, top = 4))

        // Konteks belajar
        val ctxCard = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(16), px(12), px(16), px(12))
            isClickable = true
            isFocusable = true
            setOnClickListener { pickContext() }
        }
        val ctxCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ctxCol.addView(UiKit.tv(this, "Konteks Belajar", 12f, UiKit.MUTED))
        tvContext = UiKit.tv(this, contextLabel(), 14f, UiKit.NAVY, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        ctxCol.addView(tvContext, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2))
        ctxCard.addView(
            UiKit.icon(this, R.drawable.ic_description, 24, UiKit.PRIMARY),
            UiKit.params(this, px(24), px(24), end = 12)
        )
        ctxCard.addView(ctxCol, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        ctxCard.addView(UiKit.icon(this, R.drawable.ic_chevron_down, 22, UiKit.MUTED))
        root.addView(ctxCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 20, end = 20, top = 10))

        // Percakapan
        scroll = ScrollView(this).apply { isFillViewport = true }
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(8), px(16), px(8))
        }
        scroll.addView(list, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        root.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        attachmentMenu = lampiran.buildPopover { attachmentMenu.visibility = View.GONE }
        root.addView(attachmentMenu, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 16, end = 16, bottom = 8))
        attachmentPreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        root.addView(attachmentPreview, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 16, end = 16, bottom = 8))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@AiAsistenMandiriActivity, Color.WHITE, 18, UiKit.BORDER)
            setPadding(px(10), px(6), px(10), px(6))
        }
        val attachButton = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Lampirkan file"
            setOnClickListener {
                attachmentMenu.visibility = if (attachmentMenu.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            addView(
                UiKit.icon(this@AiAsistenMandiriActivity, R.drawable.ic_attach, 22, UiKit.MUTED),
                FrameLayout.LayoutParams(px(22), px(22), Gravity.CENTER)
            )
        }
        bar.addView(attachButton, LinearLayout.LayoutParams(px(44), px(48)))
        etMessage = EditText(this).apply {
            hint = "Tanyakan sesuatu..."
            textSize = 15f
            setTextColor(UiKit.NAVY)
            setHintTextColor(Color.parseColor("#9AABC4"))
            background = UiKit.rounded(this@AiAsistenMandiriActivity, Color.WHITE, 24)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 3
            setPadding(px(14), px(10), px(14), px(10))
        }
        bar.addView(etMessage, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        bar.addView(
            UiKit.circleIcon(this, R.drawable.ic_arrow_up_right, Color.WHITE, UiKit.PRIMARY, 48, 22).apply {
                isClickable = true
                isFocusable = true
                setOnClickListener { sendFromField() }
            },
            UiKit.params(this, px(48), px(48), start = 10)
        )
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(bar, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        wrap.addView(
            UiKit.tv(this, "Periksa kembali jawaban AI untuk memastikan keakuratannya.", 11f, UiKit.MUTED)
                .apply { gravity = Gravity.CENTER; setBackgroundColor(Color.WHITE); setPadding(px(16), 0, px(16), px(10)) },
            LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP)
        )
        root.addView(wrap, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        return root
    }

    private fun bubble(m: Msg): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (m.fromUser) Gravity.END else Gravity.START
        }
        if (m.fromUser) {
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = UiKit.rounded(this@AiAsistenMandiriActivity, UiKit.PRIMARY, 16)
                setPadding(px(14), px(10), px(14), px(10))
            }
            if (m.text.isNotBlank()) {
                content.addView(UiKit.tv(this, m.text, 14.5f, Color.WHITE).apply { maxWidth = px(270) })
            }
            m.attachments.forEach { content.addView(attachmentChip(it, Color.WHITE, deletable = false)) }
            row.addView(content)
        } else {
            row.addView(UiKit.circleIcon(this, R.drawable.ic_bot, UiKit.PRIMARY, UiKit.SOFT, 36, 20))
            row.addView(
                UiKit.tv(this, m.text, 14.5f, UiKit.NAVY).apply {
                    maxWidth = px(280)
                    background = UiKit.rounded(this@AiAsistenMandiriActivity, Color.WHITE, 16, UiKit.BORDER)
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
        if (conversation.size == 1 && !conversation[0].fromUser) {
            list.addView(quickPrompts(), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 44, top = 8))
        }
        if (typing) list.addView(bubble(Msg(false, "Sedang menyusun jawaban...")), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun quickPrompts(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        AiConfig.suggestions(role).forEach { suggestion ->
            val chip = UiKit.tv(this@AiAsistenMandiriActivity, suggestion, 13f, UiKit.PRIMARY).apply {
                background = UiKit.rounded(this@AiAsistenMandiriActivity, Color.WHITE, 18, UiKit.PRIMARY)
                setPadding(px(12), px(7), px(12), px(7))
                isClickable = true
                isFocusable = true
                setOnClickListener { ask(suggestion) }
            }
            addView(chip, UiKit.params(this@AiAsistenMandiriActivity, UiKit.WRAP, UiKit.WRAP, bottom = 6))
        }
    }

    private fun renderAttachmentPreview() {
        attachmentPreview.removeAllViews()
        attachmentPreview.visibility = if (pendingAttachments.isEmpty()) View.GONE else View.VISIBLE
        pendingAttachments.forEachIndexed { index, attachment ->
            attachmentPreview.addView(
                attachmentChip(attachment, UiKit.NAVY, deletable = true) {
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
        background = UiKit.rounded(
            this@AiAsistenMandiriActivity,
            if (deletable) Color.WHITE else Color.TRANSPARENT,
            12,
            if (deletable) UiKit.BORDER else Color.TRANSPARENT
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
            UiKit.tv(this@AiAsistenMandiriActivity, attachment.name.ifBlank { "Lampiran" }, 12.5f, textColor).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
            },
            UiKit.params(this@AiAsistenMandiriActivity, 0, UiKit.WRAP, start = 8, weight = 1f)
        )
        if (deletable && onRemove != null) {
            addView(
                UiKit.tv(this@AiAsistenMandiriActivity, "×", 20f, UiKit.MUTED).apply {
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { onRemove() }
                },
                LinearLayout.LayoutParams(px(28), px(28))
            )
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
        memory.remove(memoryKey())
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
            memory.getOrPut(key) { mutableListOf() }.add(Msg(false, answer))
            if (!isFinishing && memoryKey() == key) renderMessages()
        }
        pending = task
        handler.postDelayed(task, 600L)
        return true
    }

    companion object {
        const val EXTRA_CONTEXT_KEY = "extra_ai_context_key"
        private const val STATE_KEY = "state_ai_context"
        private const val UNSELECTED_CONTEXT_KEY = "belum-memilih-materi"
        private val memory = mutableMapOf<String, MutableList<Msg>>()
    }
}
