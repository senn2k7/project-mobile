package com.example.projectmobile

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.example.projectmobile.ui.pengajar.institusi.PesanChatAi
import com.example.projectmobile.ui.pengajar.institusi.PengajarBottomNavHelper
class AiAssistantActivity : AppCompatActivity() {

    private var isAttachmentPopupVisible = false
    private lateinit var attachmentPopupContainer: LinearLayout
    private lateinit var role: String
    private lateinit var mode: String

    private lateinit var scrollViewField: ScrollView
    private lateinit var messageColumn: LinearLayout
    private lateinit var etMessageField: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bgColor = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        val scope = AiChatInstitusi.scopeKey(role)
        AiChatInstitusi.hydrate(this, scope, role)
        setContentView(createScreen())

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AiChatInstitusi.observable(scope, role).collectLatest { pesanList ->
                    renderMessages(pesanList)
                }
            }
        }
    }

    private fun createScreen(): View {
        val bgColor = color(R.color.inst_bg)
        val navy = color(R.color.inst_navy)
        val muted = color(R.color.inst_muted)
        val primary = color(R.color.inst_primary)
        val white = color(R.color.inst_white)
        val border = color(R.color.inst_border)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Header Top (Back button, Title "Kelola AI Asisten")
        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(bgColor)
            elevation = dp(2).toFloat()
        }

        val backButton = ImageView(this).apply {
            setImageResource(R.drawable.ic_back)
            setColorFilter(navy)
            contentDescription = null
            isClickable = true
            isFocusable = true
            setOnClickListener { finish() }
        }
        headerLayout.addView(backButton, LinearLayout.LayoutParams(dp(28), dp(28)))

        val headerTitle = TextView(this).apply {
            text = "Kelola AI Asisten"
            textSize = 18f
            setTextColor(navy)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(12), 0, 0, 0)
        }
        headerLayout.addView(headerTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        rootLayout.addView(headerLayout)

        // 2. Main Scrollable Chat & Banner Area
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(bgColor)
            isFillViewport = true
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(bgColor)
        }

        // Baris atas: tombol histori (kiri luar) + banner kartu (kanan)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val historyBtn = FrameLayout(this).apply {
            background = UiKit.rounded(this@AiAssistantActivity, white, 12, border)
            contentDescription = "Riwayat obrolan"
            isClickable = true
            isFocusable = true
            setOnClickListener { showHistoryDialog() }
            addView(
                UiKit.icon(this@AiAssistantActivity, R.drawable.ic_history, 20, navy),
                FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER)
            )
        }
        headerRow.addView(historyBtn, LinearLayout.LayoutParams(dp(44), dp(44)))

        // Assistant Banner Card
        val bannerCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = roundedBackground(white, 16, border, 1)
            elevation = dp(1).toFloat()
        }

        val botIconBox = FrameLayout(this).apply {
            background = roundedBackground(color(R.color.inst_pastel_blue), 14)
        }
        val botIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_nav_robot)
            setColorFilter(primary)
            contentDescription = null
        }
        botIconBox.addView(botIcon, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        bannerCard.addView(botIconBox, LinearLayout.LayoutParams(dp(48), dp(48)))

        val bannerTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        val bannerTitle = TextView(this).apply {
            text = "TemanStudi AI Assistant"
            textSize = 16f
            setTextColor(navy)
            setTypeface(null, Typeface.BOLD)
        }
        bannerTextCol.addView(bannerTitle)

        val bannerSub = TextView(this).apply {
            text = "Asisten belajar pribadi kamu"
            textSize = 13f
            setTextColor(muted)
        }
        val bsParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
        }
        bannerTextCol.addView(bannerSub, bsParams)

        bannerCard.addView(bannerTextCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        // Sejarah obrolan tombol sudah dipindah ke headerRow kiri luar
        // Banner sisa sisi kanan tetap kosong

        val bannerParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(10)
        }
        headerRow.addView(bannerCard, bannerParams)
        contentLayout.addView(headerRow)

        // Context Selector Card ("Konteks Belajar")
        val contextCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = roundedBackground(white, 16, border, 1)
            elevation = dp(1).toFloat()
        }
        val ccParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        }

        val contextTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val contextLabel = TextView(this).apply {
            text = "Konteks Belajar"
            textSize = 11f
            setTextColor(muted)
        }
        contextTextCol.addView(contextLabel)

        val contextVal = TextView(this).apply {
            text = contextLabel()
            textSize = 14f
            setTextColor(navy)
            setTypeface(null, Typeface.BOLD)
        }
        val cvParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
        }
        contextTextCol.addView(contextVal, cvParams)

        contextCard.addView(contextTextCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val arrowDown = ImageView(this).apply {
            setImageResource(R.drawable.ic_chevron_down)
            setColorFilter(muted)
            contentDescription = null
        }
        contextCard.addView(arrowDown, LinearLayout.LayoutParams(dp(20), dp(20)))

        contentLayout.addView(contextCard, ccParams)

        // Chat Message Container (messages render here, refreshed on session change)
        val chatContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
        }
        val chatParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(20)
        }
        messageColumn = chatContainer
        contentLayout.addView(chatContainer, chatParams)

        scrollViewField = scrollView
        scrollView.addView(contentLayout)
        rootLayout.addView(scrollView)

        // Suggestion Chips (horizontal, above input)
        val chipsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(16), dp(4), dp(16), dp(8))
            setBackgroundColor(bgColor)
        }
        val chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val suggestions = if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            listOf(
                "Ringkas perkembangan kelas",
                "Buatkan ide aktivitas belajar",
                "Bantu susun materi pengajaran",
                "Buatkan pertanyaan diskusi"
            )
        } else {
            listOf(
                "Jelaskan materi dengan sederhana",
                "Buatkan rangkuman",
                "Berikan contoh soal",
                "Bantu aku memahami kode program"
            )
        }
        suggestions.forEachIndexed { index, text ->
            chipsRow.addView(createSuggestionChip(text, primary, white))
            if (index < suggestions.lastIndex) {
                val spacer = View(this)
                chipsRow.addView(spacer, LinearLayout.LayoutParams(dp(8), dp(1)))
            }
        }
        chipsScroll.addView(chipsRow)

        // 3. Attachment Popup Menu Container (Above input bar)
        attachmentPopupContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(8))
            background = roundedBackground(white, 16, border, 1)
            elevation = dp(4).toFloat()
            visibility = View.GONE
        }

        // Options row (Foto, Dokumen, Ambil Foto)
        val popupOptionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        popupOptionsRow.addView(createPopupOption("Foto", R.drawable.ic_image, color(R.color.inst_primary), color(R.color.inst_pastel_blue)), createPopupOptionParams())
        popupOptionsRow.addView(createPopupOption("Dokumen", R.drawable.ic_description, color(R.color.inst_success), color(R.color.inst_pastel_green)), createPopupOptionParams())
        popupOptionsRow.addView(createPopupOption("Ambil Foto", R.drawable.ic_camera, color(R.color.inst_orange), color(R.color.inst_pastel_orange)), createPopupOptionParams())

        attachmentPopupContainer.addView(popupOptionsRow)

        // Divider
        val div = View(this).apply {
            setBackgroundColor(color(R.color.inst_disabled))
        }
        val divParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(14)
            bottomMargin = dp(4)
        }
        attachmentPopupContainer.addView(div, divParams)

        // "Pilih dari perangkat" row
        val deviceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(10), dp(4), dp(10))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                Toast.makeText(this@AiAssistantActivity, "Memilih dari perangkat...", Toast.LENGTH_SHORT).show()
                toggleAttachmentPopup()
            }
        }
        val folderIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_folder)
            setColorFilter(muted)
            contentDescription = null
        }
        deviceRow.addView(folderIcon, LinearLayout.LayoutParams(dp(22), dp(22)))

        val deviceText = TextView(this).apply {
            text = "Pilih dari perangkat"
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(12), 0, 0, 0)
        }
        deviceRow.addView(deviceText)
        attachmentPopupContainer.addView(deviceRow)

        val popupWrapperParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(16)
            marginEnd = dp(16)
            bottomMargin = dp(8)
        }
        rootLayout.addView(attachmentPopupContainer, popupWrapperParams)
        rootLayout.addView(chipsScroll)

        // 4. Bottom Message Input Bar & Footer
        val bottomBarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(12))
            setBackgroundColor(white)
            elevation = dp(0).toFloat()
        }

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val attachIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_attach)
            setColorFilter(muted)
            contentDescription = null
            isClickable = true
            isFocusable = true
            setOnClickListener {
                toggleAttachmentPopup()
            }
        }
        inputRow.addView(attachIcon, LinearLayout.LayoutParams(dp(28), dp(28)))

        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = roundedBackground(white, 18, border, 1)
        }
        val inputBarParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(8)
        }
        inputRow.addView(inputBar, inputBarParams)

        // Inside createScreen:
        // Update send button click to use AiChatInstitusi.send
        val etMessage = EditText(this).apply {
            etMessageField = this
            hint = "Tanyakan sesuatu tentang akademik..."
            textSize = 14f
            setTextColor(navy)
            setHintTextColor(color(R.color.inst_hint_input))
            background = null
            setPadding(dp(14), dp(10), dp(14), dp(10))
            maxLines = 4
        }
        val etParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(8)
            marginEnd = dp(8)
        }
        inputBar.addView(etMessage, etParams)

        val sendButton = FrameLayout(this).apply {
            background = roundedBackground(primary, 20)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val text = etMessageField.text.toString().trim()
                if (text.isNotBlank()) {
                    val result = AiChatInstitusi.send(this@AiAssistantActivity, AiChatInstitusi.scopeKey(role), role, text)
                    if (result.isSuccess) {
                        etMessageField.setText("")
                    } else {
                        Toast.makeText(this@AiAssistantActivity, "Gagal mengirim pesan", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        val sendIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_send)
            setColorFilter(white)
            contentDescription = null
        }
        sendButton.addView(sendIcon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        inputBar.addView(sendButton, LinearLayout.LayoutParams(dp(40), dp(40)))

        bottomBarContainer.addView(inputRow)

        val footerTv = TextView(this).apply {
            text = "Periksa kembali jawaban AI untuk memastikan keakuratannya."
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        val fParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        }
        bottomBarContainer.addView(footerTv, fParams)

        rootLayout.addView(bottomBarContainer)

        // Bottom navbar (Pengajar Institusi) — samakan dengan halaman lain
        rootLayout.addView(PengajarBottomNavHelper.create(this, "AI"))

        return rootLayout
    }

    private fun toggleAttachmentPopup() {
        isAttachmentPopupVisible = !isAttachmentPopupVisible
        attachmentPopupContainer.visibility = if (isAttachmentPopupVisible) View.VISIBLE else View.GONE
    }

    private fun createSuggestionChip(chipText: String, primary: Int, white: Int): View {
        return TextView(this).apply {
            text = chipText
            textSize = 12f
            setTextColor(primary)
            background = roundedBackground(white, 18, primary, 1)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            maxLines = 1
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val result = AiChatInstitusi.send(this@AiAssistantActivity, AiChatInstitusi.scopeKey(role), role, chipText)
                if (result.isFailure) {
                    Toast.makeText(this@AiAssistantActivity, "Gagal mengirim pesan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun createPopupOption(label: String, iconRes: Int, iconTint: Int, bgColor: Int): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener {
                Toast.makeText(this@AiAssistantActivity, "Memilih: $label", Toast.LENGTH_SHORT).show()
                toggleAttachmentPopup()
            }
        }

        val circle = FrameLayout(this).apply {
            background = roundedBackground(bgColor, 28)
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(iconTint)
            contentDescription = label
        }
        circle.addView(icon, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        col.addView(circle, LinearLayout.LayoutParams(dp(56), dp(56)))

        val tv = TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(color(R.color.inst_navy))
            gravity = Gravity.CENTER
        }
        val tParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        }
        col.addView(tv, tParams)

        return col
    }

    private fun createPopupOptionParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    private fun roundedBackground(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeWidthDp: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) {
                setStroke(dp(strokeWidthDp), strokeColor)
            }
        }
    }

    private fun color(resId: Int): Int = ContextCompat.getColor(this, resId)

    private fun renderMessages(pesanList: List<PesanChatAi>) {
        messageColumn.removeAllViews()
        val navy = color(R.color.inst_navy)
        val white = color(R.color.inst_white)
        val border = color(R.color.inst_border)
        val primary = color(R.color.inst_primary)

        for (m in pesanList) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = if (m.isDariUser) Gravity.END else Gravity.START
            }
            if (m.isDariUser) {
                val bubble = TextView(this).apply {
                    text = m.teks
                    textSize = 14f
                    setTextColor(white)
                    background = roundedBackground(primary, 16)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    maxWidth = dp(270)
                }
                row.addView(bubble)
            } else {
                val avatar = FrameLayout(this).apply {
                    background = roundedBackground(primary, 20)
                }
                val icon = ImageView(this).apply {
                    setImageResource(R.drawable.ic_nav_robot)
                    setColorFilter(white)
                }
                avatar.addView(icon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
                row.addView(avatar, LinearLayout.LayoutParams(dp(40), dp(40)))

                val bubble = TextView(this).apply {
                    text = m.teks
                    textSize = 14f
                    setTextColor(navy)
                    background = roundedBackground(white, 16, border, 1)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    maxWidth = dp(280)
                }
                val bp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(12)
                }
                row.addView(bubble, bp)
            }
            val rp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
            }
            messageColumn.addView(row, rp)
        }
        scrollViewField.post { scrollViewField.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showHistoryDialog() {
        AiHistorySheet.show(
            activity = this,
            role = role,
            mode = mode,
            onNewChat = {
                AiChatInstitusi.reset(this, AiChatInstitusi.scopeKey(role), role)
            }
        ) { picked ->
            val pesan = picked.messages.map { m ->
                PesanChatAi(m.time.toString(), m.text, m.role == "user", m.time)
            }
            val scope = AiChatInstitusi.scopeKey(role)
            AiChatInstitusi.useSession(this, scope, picked.id)
            AiChatInstitusi.replace(this, scope, pesan, role)
            Toast.makeText(this, "Riwayat dimuat: ${picked.title}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    /** Label konteks belajar dari sesi aktif, bukan hardcode. */
    private fun contextLabel(): String {
        val scope = AiChatInstitusi.scopeKey(role)
        val id = AiChatHistoryStore.lastSessionId(this, scope) ?: return "Belum memilih materi"
        val h = runCatching { AiChatHistoryStore.loadLocal(this).firstOrNull { it.id == id } }.getOrNull()
        return h?.contextLabel?.takeIf { it.isNotBlank() && it != "Belum memilih materi" } ?: "Belum memilih materi"
    }
}
