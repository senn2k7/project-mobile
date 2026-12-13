package com.example.projectmobile

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Panel riwayat obrolan: drawer kiri penuh, header, daftar item, footer.
 *  Sumber: lokal dulu (cepat), lalu merge real-time dari cloud.
 *  Long-press item → tampilkan konfirmasi hapus.
 */
object AiHistorySheet {
    private const val VISIBLE_LIMIT = 10

    fun show(
        activity: AppCompatActivity,
        role: String = "",
        mode: String = "",
        onNewChat: (() -> Unit)? = null,
        onSelect: ((AiChatHistory) -> Unit)? = null
    ) {
        val white = ContextCompat.getColor(activity, R.color.inst_white)
        val navy = ContextCompat.getColor(activity, R.color.inst_navy)
        val muted = ContextCompat.getColor(activity, R.color.inst_muted)
        val primary = ContextCompat.getColor(activity, R.color.inst_primary)
        val pastelBlue = ContextCompat.getColor(activity, R.color.inst_pastel_blue)
        val border = ContextCompat.getColor(activity, R.color.inst_border)

        // Root: FrameLayout penuh layar — scrim gelap di kanan + panel kiri ~70%
        val root = FrameLayout(activity)

        // Panel kiri (isi drawer) — adaptif ~70% lebar layar (dibatasi maks 320dp di layar lebar)
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(white)
            setPadding(activity.px(16), activity.px(16), activity.px(16), activity.px(16))
        }
        val screenWidth = activity.resources.displayMetrics.widthPixels
        val drawerWidth = (screenWidth * 0.70f).toInt().coerceAtMost(activity.px(320))
        root.addView(panel, FrameLayout.LayoutParams(
            drawerWidth, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.START
        ))

        // 2. Header: "TemanStudi AI" + "Asisten belajar kamu" + ikon kaca pembesar
        val headerView = LayoutInflater.from(activity).inflate(
            R.layout.history_sheet_header,
            panel,
            false
        )
        panel.addView(headerView)

        // Kolom pencarian (muncul saat ikon kaca ditekan)
        val searchBox = EditText(activity).apply {
            hint = "Cari riwayat obrolan"
            textSize = 13f
            setTextColor(navy)
            setHintTextColor(muted)
            background = UiKit.rounded(activity, UiKit.SOFT, 12)
            setPadding(activity.px(12), activity.px(10), activity.px(12), activity.px(10))
            visibility = View.GONE
        }
        panel.addView(searchBox, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP).apply {
            topMargin = activity.px(10)
        })

        // Kapsul "Obrolan Baru" atas (biru muda)
        val newTop = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(activity.px(12), activity.px(8), activity.px(12), activity.px(8))
            background = UiKit.rounded(activity, pastelBlue, 20)
            isClickable = true
        }
        newTop.addView(UiKit.icon(activity, R.drawable.ic_forum, 18, primary))
        newTop.addView(UiKit.tv(activity, "Obrolan Baru", 13f, primary, true),
            LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP).apply { marginStart = activity.px(8) })
        panel.addView(newTop, LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP).apply {
            topMargin = activity.px(12)
        })

        // 3. Garis pemisah horizontal tipis di bawah header
        val divider = View(activity).apply {
            setBackgroundColor(border)
        }
        panel.addView(divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                activity.px(1)
            ).apply { topMargin = activity.px(10) }
        )

        // 4. Daftar riwayat (Scroll)
        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, activity.px(6), 0, activity.px(6))
        }
        val scroll = ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            addView(list)
        }
        panel.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // 5. Footer: kapsul "Obrolan Baru" (biru solid, teks putih, ikon pensil)
        val footerBar = LayoutInflater.from(activity).inflate(
            R.layout.history_sheet_footer,
            panel,
            false
        )
        panel.addView(footerBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = activity.px(8) }
        )

        // 6. Dialog custom full-height dan kiri
        val dialog = Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar)
        val scrim = View(activity).apply {
            setBackgroundColor(Color.parseColor("#66000000"))
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(scrim, 0, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        panel.bringToFront()
        
        var downX = 0f
        panel.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> downX = ev.x
                MotionEvent.ACTION_UP -> if (downX - ev.x > activity.px(80)) dialog.dismiss()
            }
            false
        }
        dialog.setContentView(root)
        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setLayout(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            WindowCompat.setDecorFitsSystemWindows(w, false)
            @Suppress("DEPRECATION")
            w.clearFlags(
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                    WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
            )
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            w.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            w.navigationBarColor = Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                w.attributes = w.attributes.apply {
                    layoutInDisplayCutoutMode =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        else
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                w.isStatusBarContrastEnforced = false
                w.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(w, w.decorView).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
            ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
                val bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
                panel.setPadding(
                    activity.px(16),
                    bars.top + activity.px(16),
                    activity.px(16),
                    bars.bottom + activity.px(16)
                )
                insets
            }
            ViewCompat.requestApplyInsets(root)
        }
        dialog.setCanceledOnTouchOutside(true)

        fun startNew() { dialog.dismiss(); onNewChat?.invoke() }
        newTop.setOnClickListener { startNew() }
        footerBar.setOnClickListener { startNew() }

        // Render fungsi bantu dideklarasikan di sini agar terpanggil aman
        var query = ""
        var current: List<AiChatHistory> = emptyList()

        fun render(histories: List<AiChatHistory>) {
            list.removeAllViews()

            val filteredByRole = when {
                role.isBlank() && mode.isBlank() -> histories
                role.isNotBlank() && mode.isBlank() -> histories.filter { h -> h.role == role }
                role.isBlank() && mode.isNotBlank() -> histories.filter { h -> h.mode == mode }
                else -> histories.filter { h -> h.role == role && h.mode == mode }
            }

            val filtered = if (query.isBlank()) filteredByRole else filteredByRole.filter {
                it.title.contains(query, true) || it.contextLabel.contains(query, true)
            }

            if (filtered.isEmpty()) {
                val emptyTv = UiKit.tv(activity, "Belum ada riwayat obrolan", 13f, muted).apply {
                    gravity = Gravity.CENTER
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, activity.px(24), 0, 0)
                list.addView(emptyTv, lp)
                return
            }

            val visible = if (filtered.size > VISIBLE_LIMIT) filtered.take(VISIBLE_LIMIT) else filtered

            for (h in visible) {
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(activity.px(8), activity.px(8), activity.px(8), activity.px(8))
                    background = UiKit.rounded(activity, Color.TRANSPARENT, 8)
                    setOnLongClickListener {
                        showDeleteConfirmation(activity, h, dialog)
                        true
                    }
                    setOnClickListener {
                        onSelect?.invoke(h)
                        dialog.dismiss()
                    }
                }

                val iconView = ImageView(activity).apply {
                    setImageResource(R.drawable.ic_book)
                    setColorFilter(navy)
                    layoutParams = LinearLayout.LayoutParams(activity.px(24), activity.px(24))
                }
                row.addView(iconView)

                val textCol = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(activity.px(8), 0, 0, 0)
                }
                val titleTv = UiKit.tv(activity, h.title.ifBlank { "Obrolan" }, 13f, navy).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
                textCol.addView(titleTv)

                if (h.contextLabel.isNotBlank() && h.contextLabel != "Belum memilih materi") {
                    val ctxTv = UiKit.tv(activity, h.contextLabel, 11f, muted).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }
                    textCol.addView(ctxTv)
                }

                row.addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

                list.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = activity.px(4) })
            }
        }

        // Pencarian: ikon kaca di header
        fun findSearchIcon(v: View): ImageView? {
            if (v is ImageView) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) {
                findSearchIcon(v.getChildAt(i))?.let { return it }
            }
            return null
        }
        findSearchIcon(headerView)?.setOnClickListener {
            val opening = searchBox.visibility == View.GONE
            searchBox.visibility = if (opening) View.VISIBLE else View.GONE
            if (!opening) { query = ""; searchBox.text.clear(); render(current) }
        }
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                query = s?.toString().orEmpty()
                if (dialog.isShowing) render(current)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Load riwayat
        val job = activity.lifecycleScope.launch {
            AiChatHistoryStore.loadMerged(activity, role, mode).collect { histories ->
                current = histories
                if (dialog.isShowing) render(histories)
            }
        }

        dialog.setOnDismissListener { job.cancel() }
        dialog.show()
    }

    private fun showDeleteConfirmation(
        activity: AppCompatActivity,
        h: AiChatHistory,
        dialog: Dialog
    ) {
        val confirmDialog = AlertDialog.Builder(activity).create()
        confirmDialog.setTitle("Hapus riwayat")
        confirmDialog.setMessage("Apakah Anda yakin menghapus riwayat ini?")
        confirmDialog.setCancelable(true)

        confirmDialog.setButton(AlertDialog.BUTTON_POSITIVE, "Hapus") { _, _ ->
            dialog.dismiss()
            activity.lifecycleScope.launch {
                AiChatHistoryStore.deleteLocal(activity, h.id)
                AiChatHistoryStore.deleteCloud(h.id)
            }
            confirmDialog.dismiss()
        }
        confirmDialog.setButton(AlertDialog.BUTTON_NEGATIVE, "Batal") { _, _ ->
            confirmDialog.dismiss()
        }

        confirmDialog.show()
        confirmDialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(activity, R.color.inst_danger))
    }
}
