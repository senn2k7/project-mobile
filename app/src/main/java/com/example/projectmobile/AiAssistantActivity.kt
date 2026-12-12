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
import com.example.projectmobile.ui.pengajar.institusi.PengajarBottomNavHelper
class AiAssistantActivity : AppCompatActivity() {

    private var isAttachmentPopupVisible = false
    private lateinit var attachmentPopupContainer: LinearLayout
    private lateinit var role: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgColor = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        role = UiKit.roleOf(intent)

        setContentView(createScreen())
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

        val plusBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_add)
            setColorFilter(primary)
            contentDescription = null
        }
        bannerCard.addView(plusBtn, LinearLayout.LayoutParams(dp(28), dp(28)))

        contentLayout.addView(bannerCard)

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
            text = "Pemrograman Mobile — Pertemuan 1"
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

        // Chat Message Container & Bot Greeting
        val chatContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val chatParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(20)
        }

        val botAvatar = FrameLayout(this).apply {
            background = roundedBackground(primary, 20)
        }
        val botAvatarIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_nav_robot)
            setColorFilter(white)
            contentDescription = null
        }
        botAvatar.addView(botAvatarIcon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        chatContainer.addView(botAvatar, LinearLayout.LayoutParams(dp(40), dp(40)))

        val greeting = if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            "Halo! Aku TemanStudi. Ada yang bisa kubantu untuk kelasmu hari ini?"
        } else {
            "Halo! Aku TemanStudi. Materi apa yang ingin kamu pelajari hari ini?"
        }
        val bubble = TextView(this).apply {
            text = greeting
            textSize = 14f
            setTextColor(navy)
            background = roundedBackground(white, 16, border, 1)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        val bubbleParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(12)
        }
        chatContainer.addView(bubble, bubbleParams)

        contentLayout.addView(chatContainer, chatParams)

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

        val etMessage = EditText(this).apply {
            hint = "Tanyakan sesuatu..."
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
                Toast.makeText(this@AiAssistantActivity, "Mengirim pesan ke AI...", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this@AiAssistantActivity, "Memilih: $chipText", Toast.LENGTH_SHORT).show()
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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
