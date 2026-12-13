package com.example.projectmobile

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class PusatNotifikasiActivity : AppCompatActivity() {
    private lateinit var role: String
    private lateinit var mode: String
    private lateinit var adapter: PusatNotifikasiAdapter
    private lateinit var list: RecyclerView
    private lateinit var empty: View
    private lateinit var allChip: TextView
    private lateinit var unreadChip: TextView
    private lateinit var markAll: TextView
    private var unreadOnly = false
    private var items: List<NotifikasiItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent); mode = UiKit.modeOf(intent)
        unreadOnly = savedInstanceState?.getBoolean(STATE_FILTER) ?: false
        window.statusBarColor = androidx.core.content.ContextCompat.getColor(this, R.color.inst_bg)
        window.navigationBarColor = androidx.core.content.ContextCompat.getColor(this, R.color.inst_bg)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(R.layout.activity_pusat_notifikasi)
        list = findViewById(R.id.rvNotifikasi); empty = findViewById(R.id.layoutEmpty)
        allChip = findViewById(R.id.chipSemua); unreadChip = findViewById(R.id.chipBelumDibaca)
        markAll = findViewById(R.id.tvTandaiSemua)
        adapter = PusatNotifikasiAdapter(::openItem)
        list.layoutManager = LinearLayoutManager(this); list.adapter = adapter
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnPengaturan).setOnClickListener { UiKit.open(this, NotifikasiActivity::class.java, role, mode) }
        allChip.setOnClickListener { unreadOnly = false; refresh() }
        unreadChip.setOnClickListener { unreadOnly = true; refresh() }
        markAll.setOnClickListener { NotificationStore.markAllRead(this, role, mode, items.map { it.id }); refresh() }
    }

    override fun onResume() { super.onResume(); refresh() }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_FILTER, unreadOnly)
        super.onSaveInstanceState(outState)
    }

    private fun refresh() {
        items = NotificationStore.build(this, role, mode)
        val shown = if (unreadOnly) items.filterNot { it.sudahDibaca } else items
        adapter.submitList(shown)
        list.isVisible = shown.isNotEmpty(); empty.isVisible = shown.isEmpty()
        styleChip(allChip, !unreadOnly); styleChip(unreadChip, unreadOnly)
        val hasUnread = items.any { !it.sudahDibaca }
        markAll.isEnabled = hasUnread; markAll.alpha = if (hasUnread) 1f else .45f
    }

    private fun styleChip(view: TextView, selected: Boolean) {
        view.setBackgroundResource(if (selected) R.drawable.bg_notif_chip_selected else R.drawable.bg_notif_chip_unselected)
        view.setTextColor(androidx.core.content.ContextCompat.getColor(this, if (selected) R.color.inst_primary else R.color.inst_muted))
        view.setTypeface(null, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
    }

    private fun openItem(item: NotifikasiItem) {
        NotificationStore.markRead(this, role, mode, item.id); refresh()
        if (ProfileStore.isTeacher(role)) {
            when (item.kategori) {
                "tugas", "nilai" -> startActivity(UiKit.withProfile(android.content.Intent(this, KelolaKelasActivity::class.java), role, mode)
                    .putExtra(KelolaKelasActivity.EXTRA_CODE, item.classCode)
                    .putExtra(KelolaKelasActivity.EXTRA_TAB, KelolaKelasActivity.TAB_TUGAS))
                else -> KelolaKelasActivity::class.java.let { target ->
                    startActivity(UiKit.withProfile(android.content.Intent(this, target), role, mode).putExtra(KelolaKelasActivity.EXTRA_CODE, item.classCode))
                }
            }
        } else {
            when (item.kategori) {
                "tugas" -> startActivity(UiKit.withProfile(android.content.Intent(this, DetailTugasPelajarActivity::class.java), role, mode).putExtra(DetailTugasPelajarActivity.EXTRA_TASK_ID, item.targetId))
                "deadline" -> startActivity(UiKit.withProfile(android.content.Intent(this, DetailKuisMandiriActivity::class.java), role, mode).putExtra(DetailKuisMandiriActivity.EXTRA_QUIZ_ID, item.targetId))
                "presensi" -> startActivity(UiKit.withProfile(android.content.Intent(this, PresensiPelajarActivity::class.java), role, mode).putExtra(PresensiPelajarActivity.EXTRA_CODE, item.classCode).putExtra(PresensiPelajarActivity.EXTRA_NUMBER, item.meetingNumber))
                "materi" -> startActivity(UiKit.withProfile(android.content.Intent(this, DetailMateriActivity::class.java), role, mode).putExtra(DetailMateriActivity.EXTRA_CODE, item.classCode).putExtra(DetailMateriActivity.EXTRA_NUMBER, item.meetingNumber))
                else -> startActivity(UiKit.withProfile(android.content.Intent(this, DetailKelasPelajarActivity::class.java), role, mode).putExtra(DetailKelasPelajarActivity.EXTRA_CODE, item.classCode))
            }
        }
    }

    companion object { private const val STATE_FILTER = "notification_filter_unread" }
}
