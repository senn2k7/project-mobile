package com.example.projectmobile

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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
        onSelect: ((AiChatHistory, Boolean) -> Unit)? = null
    ) {
        val white = ContextCompat.getColor(activity, R.color.inst_white)
        val navy = ContextCompat.getColor(activity, R.color.inst_navy)
        val muted = ContextCompat.getColor(activity, R.color.inst_muted)
        val primary = ContextCompat.getColor(activity, R.color.inst_primary)
        val pastelBlue = ContextCompat.getColor(activity, R.color.inst_pastel_blue)
        val border = ContextCompat.getColor(activity, R.color.inst_border)

        // 1. Buat root LinearLayout vertical yang akan dijadiin drawer/overlay
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            // background putih, full height, lebar ~80% center
            setBackgroundColor(white)
        }

        // 2. Header: "TemanStudi AI" + "Asisten belajar kamu" + ikon kaca pembesar
        val headerView = LayoutInflater.from(activity).inflate(
            R.layout.history_sheet_header,
            root,
            false
        )
        root.addView(headerView,
            LinearLayout.LayoutParams(activity.px(320), activity.px(140)) // lebar 320dp konstan, tinggi header
        )

        // 3. Garis pemisah horizontal tipis di bawah header
        val divider = View(activity).apply {
            setBackgroundColor(border)
            setLayoutParams(
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    activity.px(1) // ketebalan 1dp
                )
            )
        }
        root.addView(divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                activity.px(1)
            ).apply { topMargin = activity.px(4) }  // jarak ke item bawah
        )

        // 4. Daftar riwayat (Scroll)
        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                activity.px(16), activity.px(4), activity.px(16), activity.px(4)
            )
        }
        val scroll = ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            addView(list,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f // bobot 1 untuk mengisi sisa ruang
                )
            )
        }
        root.addView(scroll)

        // 5. Footer: kapsul "Obrolan Baru" (biru solid, teks putih, ikon pensil)
        val footerBar = LayoutInflater.from(activity).inflate(
            R.layout.history_sheet_footer,
            root,
            false
        )
        root.addView(footerBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                activity.px(80) // tinggi tetap footer
            ).apply { topMargin = activity.px(8) }  // jarak ke atas footer
        )

        // 6. Bangun AlertDialog dengan root kustom tapi full-width di layar (bukan center)
        val dialog = AlertDialog.Builder(activity, R.style.AppCompatDialog).create()
        // Set view root dengan lebar penuh - kita pakai match_parent tapi dikurangi scrim
        dialog.setView(root,
            activity.px(0), 0,
            activity.px(0), 0
        )

        // 7. Load riwayat: lokal dulu (instant), lalu real-time dari cloud
        val job = activity.lifecycleScope.launch {
            AiChatHistoryStore.loadMerged(activity, role, mode).collect { histories ->
                if (dialog.isShowing) render(histories)
            }
        }

        // 8. Saat dialog ditutup (via scrim atau swipe), batalkan job
        dialog.setOnDismissListener { job.cancel() }

        // 9. Tampilkan dialog
        dialog.show()

        // 10. Render fungsi bantu
        fun render(histories: List<AiChatHistory>) {
            list.removeAllViews()

            // Filter per role/mode
            val filtered = when {
                role.isBlank() && mode.isBlank() -> histories
                role.isNotBlank() && mode.isBlank() -> histories.filter { h -> h.role == role }
                role.isBlank() && mode.isNotBlank() -> histories.filter { h -> h.mode == mode }
                else -> histories.filter { h -> h.role == role && h.mode == mode }
            }

            if (filtered.isEmpty()) {
                list.addView(
                    UiKit.txt(activity, "Belum ada riwayat obrolan", 13f, muted),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { margin = activity.px(16) }
                )
                return
            }

            // Ambil limit terbaru
            val visible = if (filtered.size > VISIBLE_LIMIT) filtered.take(VISIBLE_LIMIT) else filtered

            for (h in visible) {
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(
                        activity.px(8), activity.px(6),
                        activity.px(8), activity.px(6)
                    )
                    // Deteksi long-press untuk hapus
                    setOnLongClickListener {
                        showDeleteConfirmation(activity, h, dialog)
                        true
                    }
                    setOnClickListener {
                        // Jika ada onSelect callback, beri tau item dipilih (false = bukan long-press)
                        onSelect?.invoke(h, false)
                        dialog.dismiss()
                    }
                }

                // Baris footer untuk Obrolan Baru yang paling bawah (jika diklik)
                if (onNewChat != null) {
                    footerBar.setOnClickListener {
                        dialog.dismiss()
                        onNewChat()
                    }
                }

                // Ikon topi toga (navy)
                val iconView = ImageView(activity).apply {
                    setImageResource(R.drawable.ic_book) // placeholder, bisa diganti ic_topic_navy jika ada
                    setColorFilter(navy)
                    layoutParams = LinearLayout.LayoutParams(
                        activity.px(24), activity.px(24)
                    )
                }
                row.addView(iconView)

                // Kolom teks
                val textCol = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(activity.px(8), 0, 0, 0)
                }
                // Judul riwayat
                val titleTv = UiKit.txt(activity, h.title.ifBlank { "Obrolan" }, 13f, navy).apply {
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                }
                textCol.addView(titleTv)

                // Context label opsional
                if (h.contextLabel.isNotBlank() && h.contextLabel != "Belum memilih materi") {
                    val ctxTv = UiKit.txt(activity, h.contextLabel, 11f, muted).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }
                    textCol.addView(ctxTv)
                }

                row.addView(textCol,
                    LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f // bobot mengambil sisa lebar
                    )
                )

                // Tombol hapus kecil (hanya muncul saat long-press, disembunyikan biasa)
                // Untuk saat ini kita hanya pakai long-press dialog, jadi biarkan kosong atau icon minimal
                // Jika mau tampil ikon hapus tetap: gambar di-design gambar belum ada ikon delete di baris

                list.addView(row,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = activity.px(6) }
                )
            }

            // Tambat "Tampilkan lebih banyak" jika ada riwayat lebih dari limit
            if (filtered.size > VISIBLE_LIMIT) {
                val moreTv = UiKit.txt(activity, "Tampilkan lebih banyak", 12f, primary).apply {
                    gravity = android.view.Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    setPadding(0, activity.px(6), 0, activity.px(4))
                    setOnClickListener {
                        // toggle show all / limit (sederhana: sekarang kita hanya tampilkan limit)
                        // bisa dikembangkan jika butuh fitur show all
                    }
                }
                list.addView(moreTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = activity.px(4) }
                )
            }
        }
    }

    /** Menampilkan konfirmasi hapus riwayat via dialog. */
    private fun showDeleteConfirmation(
        activity: AppCompatActivity,
        h: AiChatHistory,
        dialog: AlertDialog
    ) {
        val white = ContextCompat.getColor(activity, R.color.inst_white)
        val navy = ContextCompat.getColor(activity, R.color.inst_navy)
        val primary = ContextCompat.getColor(activity, R.color.inst_primary)
        val muted = ContextCompat.getColor(activity, R.color.inst_muted)

        // Dialog konfirmasi sederhana
        val confirmDialog = AlertDialog.Builder(activity, R.style.AppCompatDialog).create()
        confirmDialog.setTitle("Hapus riwayat")
        confirmDialog.setMessage("Apakah Anda yakin menghapus riwayat ini?")
        confirmDialog.setCancelable(true)

        confirmDialog.setPositiveButton("Hapus") {
            dialog.dismiss() // tutup panel riwayat utama
            // Hapus lokal
            activity.lifecycleScope.launch {
                AiChatHistoryStore.deleteLocal(activity, h.id)
                // Hapus cloud
                AiChatHistoryStore.deleteCloud(h.id)
                // Refresh daftar (dialog utama akan render ulang karena collect lagi)
                // catatan: dialog utama mungkin sudah dismiss, maka kita coba render ulang jika masih ada referensi
            }
            // Refresh daftar riwayat di panel utama dengan cara dismiss dan recreate
            // Untuk kasus ini, kita tutup dialog utama lalu membuka kembali dengan data baru
            // Cari yang lebih sederhana: tutup dan beri tau user
            confirmDialog.dismiss()
        }
        confirmDialog.setNegativeButton("Batal") {
            confirmDialog.dismiss()
            // Kembalikan panel riwayat
        }

        confirmDialog.show()
    }

    /** Helper untuk mendapatkan Context dari activity (receiver lambda). */
    private fun requireContext(activity: AppCompatActivity): Context = activity.applicationContext
}

