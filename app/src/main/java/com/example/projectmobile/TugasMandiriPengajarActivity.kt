package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

/** Menu bawah "Tugas" untuk pengajar mode mandiri: semua tugas dari semua kelas buatannya. */
class TugasMandiriPengajarActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var filter = FILTER_SEMUA
    private var query = ""
    private var sortMode = SORT_TENGGAT_DEKAT
    private var listBox: LinearLayout? = null

    private var cloudClassTasks: List<Pair<TeacherClass, List<TeacherTask>>>? = null
    private var taskListener: ListenerRegistration? = null
    private var fetchRetry = 0
    private val fetchHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val submissionStats = mutableMapOf<String, SubmissionStats>()
    private var statsGeneration = 0

    private data class Item(val task: TeacherTask, val cls: TeacherClass)
    private data class SubmissionStats(val submitted: Int, val needsGrading: Int)

    private fun statsKey(classCode: String, taskId: String) = "${classCode.trim().uppercase()}/$taskId"

    override fun finish() {
        super.finish()
        if (UiKit.isMandiriScreen(this)) UiKit.tabTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiKit.prepareTabScreen(this)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        filter = savedInstanceState?.getString(STATE_FILTER) ?: FILTER_SEMUA
        sortMode = savedInstanceState?.getInt(STATE_SORT) ?: SORT_TENGGAT_DEKAT
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_FILTER, filter)
        outState.putInt(STATE_SORT, sortMode)
    }

    override fun onResume() {
        super.onResume()
        setContentView(build())
        startTaskFetch()
    }

    private fun startTaskFetch() {
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            if (fetchRetry < 3) {
                fetchRetry++
                fetchHandler.postDelayed({ startTaskFetch() }, 1500)
            } else {
                UiKit.toast(this, "Sesi belum valid, harap login ulang")
            }
            return
        }
        fetchRetry = 0
        taskListener?.remove()

        taskListener = FirebaseManager.listenTeacherTasksForCurrentUser(
            onUpdate = { classTasks ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread

                    cloudClassTasks = classTasks
                    TeacherClassStore.replaceWithCloud(
                        this,
                        classTasks.map { it.first }
                    )
                    classTasks.forEach { (teacherClass, tasks) ->
                        TeacherClassStore.replaceTasksWithCloud(
                            this,
                            teacherClass.code,
                            tasks
                        )
                    }
                    setContentView(build())
                    refreshSubmissionStats(classTasks)
                }
            },
            onFailure = { message ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    FirebaseManager.getTeacherTasksForCurrentUser(
                        onSuccess = { classTasks ->
                            runOnUiThread {
                                if (isFinishing || isDestroyed) return@runOnUiThread
                                cloudClassTasks = classTasks
                                TeacherClassStore.replaceWithCloud(
                                    this,
                                    classTasks.map { it.first }
                                )
                                classTasks.forEach { (teacherClass, tasks) ->
                                    TeacherClassStore.replaceTasksWithCloud(
                                        this,
                                        teacherClass.code,
                                        tasks
                                    )
                                }
                                setContentView(build())
                                refreshSubmissionStats(classTasks)
                            }
                        },
                        onFailure = { err ->
                            runOnUiThread {
                                if (isFinishing || isDestroyed) return@runOnUiThread
                                UiKit.toast(
                                    this,
                                    "Gagal memuat tugas dari server: $err"
                                )
                            }
                        }
                    )
                }
            }
        )
    }

    override fun onPause() {
        taskListener?.remove()
        taskListener = null
        super.onPause()
    }

    private fun allItems(): List<Item> {
        cloudClassTasks?.let { classTasks ->
            return classTasks.flatMap { (cls, tasks) -> tasks.map { Item(it, cls) } }
        }
        return TeacherClassStore.all(this).flatMap { c -> TeacherClassStore.tasks(this, c.code).map { Item(it, c) } }
    }

    private fun needsGrading(item: Item): Boolean =
        (submissionStats[statsKey(item.cls.code, item.task.id)]?.needsGrading ?: 0) > 0

    /** Ringkasan pengumpulan pada daftar tugas pengajar selalu dihitung dari Firestore. */
    private fun refreshSubmissionStats(classTasks: List<Pair<TeacherClass, List<TeacherTask>>>) {
        val generation = ++statsGeneration
        val items = classTasks.flatMap { (cls, tasks) -> tasks.map { Item(it, cls) } }
        if (items.isEmpty()) {
            submissionStats.clear()
            setContentView(build())
            return
        }
        val remaining = java.util.concurrent.atomic.AtomicInteger(items.size)
        items.forEach { item ->
            FirebaseManager.getTaskSubmissions(
                item.cls.code,
                item.task.id,
                onSuccess = { submissions ->
                    runOnUiThread {
                        if (generation != statsGeneration || isFinishing || isDestroyed) return@runOnUiThread
                        submissionStats[statsKey(item.cls.code, item.task.id)] = SubmissionStats(
                            submitted = submissions.size,
                            needsGrading = submissions.count { it.score == null }
                        )
                        if (remaining.decrementAndGet() == 0) setContentView(build())
                    }
                },
                onFailure = { error ->
                    android.util.Log.w("TugasMandiriPengajar", "Gagal mengambil statistik ${item.task.id}: $error")
                    runOnUiThread {
                        if (generation != statsGeneration || isFinishing || isDestroyed) return@runOnUiThread
                        submissionStats[statsKey(item.cls.code, item.task.id)] = SubmissionStats(0, 0)
                        if (remaining.decrementAndGet() == 0) setContentView(build())
                    }
                }
            )
        }
    }

    private fun build(): View {
        val classes = TeacherClassStore.all(this)
        val all = allItems()
        val now = System.currentTimeMillis()
        val nAktif = all.count { it.task.deadlineMillis >= now }
        val nSelesai = all.size - nAktif
        val nPerluDinilai = all.count { needsGrading(it) }

        val root = UiKit.root(this)
        val (scroll, content) = UiKit.scroll(this, padTop = 24)

        content.addView(UiKit.tv(this, "Tugas", 26f, UiKit.NAVY, true))
        content.addView(
            UiKit.tv(
                this,
                if (all.isEmpty()) "Tugas dari kelas mandiri Anda akan tampil di sini."
                else "${all.size} tugas dari ${classes.size} kelas mandiri",
                13f, UiKit.MUTED
            ),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 16)
        )

        // ---------------- Ringkasan ----------------
        if (all.isNotEmpty()) {
            val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            stats.addView(
                ClassCards.statTile(this, R.drawable.ic_assignment_check, UiKit.PRIMARY, Color.rgb(232, 242, 255), "$nAktif", "Tugas Berlangsung"),
                UiKit.params(this, 0, UiKit.WRAP, end = 8, weight = 1f)
            )
            stats.addView(
                ClassCards.statTile(this, R.drawable.ic_check_circle, Color.rgb(245, 124, 0), Color.rgb(255, 241, 224), "$nPerluDinilai", "Perlu Dinilai"),
                UiKit.params(this, 0, UiKit.WRAP, end = 8, weight = 1f)
            )
            stats.addView(
                ClassCards.statTile(this, R.drawable.ic_calendar, Color.rgb(22, 163, 74), Color.rgb(232, 248, 238), "$nSelesai", "Tugas Selesai"),
                UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
            )
            content.addView(stats, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 16))

            // ---------------- Pencarian + urutkan ----------------
            val searchRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val et = UiKit.input(this, "Cari tugas atau kelas...", query, InputType.TYPE_CLASS_TEXT, R.drawable.ic_search)
            et.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    query = s?.toString()?.trim().orEmpty()
                    renderList()
                }
            })
            searchRow.addView(et, UiKit.params(this, 0, px(52), weight = 1f))
            val sortBtn = FrameLayout(this).apply {
                background = UiKit.rounded(this@TugasMandiriPengajarActivity, Color.WHITE, 12, UiKit.BORDER)
                isClickable = true
                isFocusable = true
                contentDescription = "Urutkan tugas"
                setOnClickListener { showSortSheet() }
                addView(
                    UiKit.icon(this@TugasMandiriPengajarActivity, R.drawable.ic_filter, 24, UiKit.PRIMARY),
                    FrameLayout.LayoutParams(px(24), px(24), Gravity.CENTER)
                )
            }
            searchRow.addView(sortBtn, UiKit.params(this, px(52), px(52), start = 10))
            content.addView(searchRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 12))
        }

        // ---------------- Filter segmen dengan jumlah ----------------
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@TugasMandiriPengajarActivity, UiKit.SOFT, 12)
            setPadding(px(4), px(4), px(4), px(4))
        }
        for (label in listOf(FILTER_SEMUA, FILTER_AKTIF, FILTER_SELESAI)) {
            val on = label == filter
            val n = when (label) {
                FILTER_AKTIF -> nAktif
                FILTER_SELESAI -> nSelesai
                else -> all.size
            }
            val t = UiKit.tv(this, "$label $n", 13f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                if (on) background = UiKit.rounded(this@TugasMandiriPengajarActivity, UiKit.PRIMARY, 10)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (filter != label) {
                        filter = label
                        setContentView(build())
                    }
                }
            }
            tabs.addView(t, UiKit.params(this, 0, px(38), weight = 1f))
        }
        content.addView(tabs, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 4))

        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listBox = box
        content.addView(box)
        renderList()

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "+ Buat Tugas") { buatTugas() }))
        root.addView(UiKit.bottomNav(this, "Tugas", role, mode))
        return root
    }

    private fun renderList() {
        val box = listBox ?: return
        box.removeAllViews()
        val classes = TeacherClassStore.all(this)
        val all = allItems()
        val now = System.currentTimeMillis()

        var items = when (filter) {
            FILTER_AKTIF -> all.filter { it.task.deadlineMillis >= now }
            FILTER_SELESAI -> all.filter { it.task.deadlineMillis < now }
            else -> all
        }
        if (query.isNotEmpty()) {
            items = items.filter {
                it.task.title.contains(query, ignoreCase = true) || it.cls.name.contains(query, ignoreCase = true)
            }
        }
        items = when (sortMode) {
            SORT_TENGGAT_JAUH -> items.sortedByDescending { it.task.deadlineMillis }
            SORT_TERBARU -> items.sortedByDescending { it.task.createdAt }
            else -> items.sortedBy { it.task.deadlineMillis }
        }

        if (items.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(24), px(24), px(28))
            }
            empty.addView(
                ImageView(this).apply { setImageResource(R.drawable.ill_teacher_empty) },
                LinearLayout.LayoutParams(px(200), px(127))
            )
            empty.addView(
                UiKit.tv(
                    this,
                    when {
                        all.isEmpty() -> "Belum Ada Tugas"
                        query.isNotEmpty() -> "Tugas tidak ditemukan"
                        else -> "Tidak Ada Tugas di Sini"
                    },
                    16f, UiKit.NAVY, true
                ),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 12)
            )
            empty.addView(
                UiKit.tv(
                    this,
                    when {
                        classes.isEmpty() -> "Buat kelas terlebih dahulu, lalu tambahkan tugas untuk pelajar."
                        query.isNotEmpty() -> "Coba kata kunci lain."
                        else -> "Tidak ada tugas pada filter ini. Buat tugas baru dengan tombol di bawah."
                    },
                    13f, UiKit.MUTED
                ).apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
            )
            box.addView(empty, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        } else {
            for (item in items) {
                box.addView(taskCard(item, now), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
            }
        }
    }

    private fun showSortSheet() {
        ClassActionSheet.show(
            this,
            "Urutkan Tugas",
            listOf(
                ClassActionSheet.Row(R.drawable.ic_calendar, "Tenggat Terdekat", checked = sortMode == SORT_TENGGAT_DEKAT) {
                    sortMode = SORT_TENGGAT_DEKAT
                    renderList()
                },
                ClassActionSheet.Row(R.drawable.ic_calendar, "Tenggat Terjauh", checked = sortMode == SORT_TENGGAT_JAUH) {
                    sortMode = SORT_TENGGAT_JAUH
                    renderList()
                },
                ClassActionSheet.Row(R.drawable.ic_filter, "Terbaru Dibuat", checked = sortMode == SORT_TERBARU) {
                    sortMode = SORT_TERBARU
                    renderList()
                }
            )
        )
    }

    /** Teks sisa waktu / sudah berakhir, dan apakah mendesak (< 24 jam). */
    private fun remaining(deadline: Long, now: Long): Pair<String, Boolean> {
        val diff = deadline - now
        val abs = Math.abs(diff)
        val minutes = abs / 60_000
        val hours = minutes / 60
        val days = hours / 24
        val span = when {
            minutes < 60 -> "${maxOf(minutes, 1L)} menit"
            hours < 24 -> "$hours jam"
            else -> "$days hari"
        }
        return if (diff >= 0) Pair("Sisa $span", hours < 24 && days == 0L) else Pair("Berakhir $span lalu", false)
    }

    private fun openPenilaian(item: Item) {
        val next = UiKit.withProfile(Intent(this, PenilaianTugasActivity::class.java), role, mode)
        next.putExtra(PenilaianTugasActivity.EXTRA_CLASS_CODE, item.cls.code)
        next.putExtra(PenilaianTugasActivity.EXTRA_TASK_ID, item.task.id)
        startActivity(next)
    }

    private fun openKelas(item: Item) {
        val next = UiKit.withProfile(Intent(this, KelolaKelasActivity::class.java), role, mode)
        next.putExtra(KelolaKelasActivity.EXTRA_CODE, item.cls.code)
        next.putExtra(KelolaKelasActivity.EXTRA_TAB, KelolaKelasActivity.TAB_TUGAS)
        startActivity(next)
    }

    private fun taskCard(item: Item, now: Long): View {
        val t = item.task
        val active = t.deadlineMillis >= now
        val (sisa, urgent) = remaining(t.deadlineMillis, now)
        val taskStats = submissionStats[statsKey(item.cls.code, t.id)]
        val submitted = taskStats?.submitted ?: 0
        val pendingGrade = taskStats?.needsGrading ?: 0
        val peserta = TeacherClassStore.participantCount(this, item.cls.code)

        val card = UiKit.card(this).apply {
            setPadding(px(16), px(14), px(12), px(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { openPenilaian(item) }
        }
        ClassCards.ripple(this, card, 16)

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(
            UiKit.badge(
                this, R.drawable.ic_assignment_check, Color.WHITE,
                if (active) UiKit.PRIMARY else UiKit.SUCCESS, 48, 12, 24
            )
        )
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, t.title, 15f, UiKit.NAVY, true).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chips.addView(ClassUi.chip(this, item.cls.name), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, end = 6))
        if (t.meeting > 0) {
            chips.addView(ClassUi.chip(this, "Pertemuan ${t.meeting}", UiKit.MUTED, Color.rgb(238, 242, 248)))
        }
        col.addView(chips, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))
        head.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))

        val more = ImageView(this).apply {
            setImageResource(R.drawable.ic_more_vert)
            setColorFilter(UiKit.MUTED)
            setPadding(px(6), px(6), px(6), px(6))
            contentDescription = "Menu tugas"
            isClickable = true
            isFocusable = true
            setOnClickListener {
                ClassActionSheet.show(
                    this@TugasMandiriPengajarActivity,
                    t.title,
                    listOf(
                        ClassActionSheet.Row(R.drawable.ic_assignment_check, "Buka Penilaian") { openPenilaian(item) },
                        ClassActionSheet.Row(R.drawable.ic_login, "Buka Kelas", item.cls.name) { openKelas(item) }
                    )
                )
            }
        }
        ClassCards.ripple(this, more, 18, Color.argb(40, 29, 94, 255))
        head.addView(more, LinearLayout.LayoutParams(px(36), px(36)))
        card.addView(head)
        card.addView(UiKit.divider(this), UiKit.params(this, UiKit.MATCH, px(1), top = 12, bottom = 10))

        // Tenggat + sisa waktu
        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        foot.addView(UiKit.icon(this, R.drawable.ic_calendar, 16, UiKit.MUTED), LinearLayout.LayoutParams(px(16), px(16)))
        foot.addView(
            UiKit.tv(this, "Tenggat: ${TaskStore.format(t.deadlineMillis)}", 12f, UiKit.MUTED),
            UiKit.params(this, 0, UiKit.WRAP, start = 6, weight = 1f)
        )
        foot.addView(
            when {
                !active -> ClassUi.chip(this, sisa, UiKit.SUCCESS, UiKit.SUCCESS_SOFT)
                urgent -> ClassUi.chip(this, sisa, Color.rgb(230, 110, 0), Color.rgb(255, 241, 224))
                else -> ClassUi.chip(this, sisa)
            }
        )
        card.addView(foot)

        // Pengumpulan
        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        subRow.addView(UiKit.tv(this, "Pengumpulan", 12f, UiKit.MUTED), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        if (pendingGrade > 0) {
            subRow.addView(
                ClassUi.chip(this, "Perlu dinilai", Color.rgb(230, 110, 0), Color.rgb(255, 241, 224)),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, end = 8)
            )
        }
        subRow.addView(
            UiKit.tv(
                this,
                if (peserta > 0) "$submitted/$peserta pelajar" else "$submitted pelajar mengumpulkan",
                12f, UiKit.NAVY, true
            )
        )
        card.addView(subRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        if (peserta > 0) {
            val track = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = peserta.toFloat()
                background = UiKit.rounded(this@TugasMandiriPengajarActivity, Color.rgb(226, 236, 252), 4)
            }
            val filled = submitted.coerceAtMost(peserta)
            if (filled > 0) {
                track.addView(
                    View(this).apply { background = UiKit.rounded(this@TugasMandiriPengajarActivity, UiKit.PRIMARY, 4) },
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, filled.toFloat())
                )
            }
            card.addView(track, UiKit.params(this, UiKit.MATCH, px(8), top = 6))
        }
        return card
    }

    private fun buatTugas() {
        val classes = TeacherClassStore.all(this)
        if (classes.isEmpty()) {
            UiKit.toast(this, "Buat kelas terlebih dahulu")
        } else if (classes.size == 1) {
            openTambah(classes[0])
        } else {
            ClassActionSheet.pickClass(this, "Pilih kelas untuk tugas baru", classes) { openTambah(it) }
        }
    }

    private fun openTambah(c: TeacherClass) {
        val next = UiKit.withProfile(Intent(this, TambahKontenActivity::class.java), role, mode)
        next.putExtra(TambahKontenActivity.EXTRA_CODE, c.code)
        next.putExtra(TambahKontenActivity.EXTRA_TYPE, TambahKontenActivity.TYPE_TUGAS)
        startActivity(next)
    }

    companion object {
        private const val STATE_FILTER = "state_tugas_filter"
        private const val STATE_SORT = "state_tugas_sort"
        private const val FILTER_SEMUA = "Semua"
        private const val FILTER_AKTIF = "Berlangsung"
        private const val FILTER_SELESAI = "Selesai"
        private const val SORT_TENGGAT_DEKAT = 0
        private const val SORT_TENGGAT_JAUH = 1
        private const val SORT_TERBARU = 2
    }
}
