package com.example.projectmobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/** Detail kelas untuk pelajar: info kelas, kode, progres, tab, dan daftar pertemuan. */
class DetailKelasPelajarActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var info: ClassInfo? = null
    private var isLeaving = false
    private var mandiriMeetings: List<Meeting>? = null

    override fun finish() {
        super.finish()
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        info = intent.getStringExtra(EXTRA_CODE)?.let { ClassStore.byCode(this, it) }
        if (info == null) {
            UiKit.toast(this, "Kelas tidak ditemukan")
            finish()
        }
    }

    // Dibangun ulang saat kembali dari Detail Materi agar status & progres terbaru.
    override fun onResume() {
        super.onResume()
        val c = info ?: return

        if (c.type == ClassStore.TYPE_MANDIRI) {
            mandiriMeetings = ClassStore.meetings(this, c)
            setContentView(build(c))

            FirebaseManager.getClassMaterials(
                classCode = c.code,
                onSuccess = { meetings ->
                    if (isFinishing || isDestroyed) return@getClassMaterials
                    ClassStore.syncCloudMeetings(this, c.code, meetings)
                    mandiriMeetings = meetings
                    setContentView(build(c))
                },
                onFailure = { message ->
                    if (isFinishing || isDestroyed) return@getClassMaterials
                    UiKit.toast(this, message)
                }
            )

            // Sinkron tugas dari backend supaya jumlah tugas tampil otomatis.
            FirebaseManager.getClassTasks(
                classCode = c.code,
                onSuccess = { tasks ->
                    if (isFinishing || isDestroyed) return@getClassTasks
                    TaskStore.syncCloudTasks(this, c.code, tasks)
                    setContentView(build(c))
                },
                onFailure = { }
            )

            // Sinkron kuis dari backend supaya jumlah kuis tampil otomatis.
            FirebaseManager.getClassQuizzes(
                classCode = c.code,
                onSuccess = { quizzes ->
                    if (isFinishing || isDestroyed) return@getClassQuizzes
                    QuizStore.replaceQuizzesWithCloud(this, c.code, quizzes)
                    setContentView(build(c))
                },
                onFailure = { }
            )
        } else {
            setContentView(build(c))
        }
    }

    private fun build(c: ClassInfo): View {
        // Kelas mandiri memakai gaya yang sama dengan halaman Kelola Kelas pengajar.
        if (c.type == ClassStore.TYPE_MANDIRI) return buildMandiri(c)
        val root = UiKit.root(this)

        // Bar atas: kembali, judul, menu
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(20), px(16), px(20), px(8))
        }
        bar.addView(
            ImageView(this).apply {
                setImageResource(R.drawable.ic_back)
                contentDescription = "Kembali"
                isClickable = true
                isFocusable = true
                setOnClickListener { finish() }
            },
            LinearLayout.LayoutParams(px(32), px(32))
        )
        bar.addView(
            UiKit.tv(this, "Detail Kelas", 20f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, start = 16, weight = 1f)
        )
        val more = UiKit.icon(this, R.drawable.ic_more_vert, 24, UiKit.NAVY).apply {
            isClickable = true
            isFocusable = true
        }
        more.setOnClickListener { showMenu(it, c) }
        bar.addView(more, LinearLayout.LayoutParams(px(24), px(24)))
        root.addView(bar)

        val (scroll, content) = UiKit.scroll(this)

        // Header kelas
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(UiKit.badge(this, R.drawable.ic_description, Color.WHITE, UiKit.PRIMARY, 64, 16, 34))
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(UiKit.tv(this, c.name, 20f, UiKit.NAVY, true))
        titleCol.addView(ClassUi.chip(this, ClassUi.chipLabel(c.type)), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))
        head.addView(titleCol, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        content.addView(head, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4))

        // Pengajar
        val teacher = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        teacher.addView(UiKit.avatar(this, 40, withCamera = false).view)
        val tCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tCol.addView(UiKit.tv(this, c.teacher, 13.5f, UiKit.NAVY, true))
        tCol.addView(UiKit.tv(this, "Dosen pengampu", 12f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 1))
        teacher.addView(tCol, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 12))
        content.addView(teacher, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))

        content.addView(
            UiKit.tv(this, c.description, 13.5f, UiKit.MUTED).apply { setLineSpacing(px(3).toFloat(), 1f) },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14)
        )

        // Kode kelas
        val codeCard = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(16), px(14), px(16), px(14))
        }
        val codeCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        codeCol.addView(UiKit.tv(this, "Kode Kelas", 12.5f, UiKit.MUTED))
        codeCol.addView(UiKit.tv(this, c.code, 20f, UiKit.NAVY, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4))
        codeCard.addView(codeCol, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        codeCard.addView(
            UiKit.icon(this, R.drawable.ic_copy, 24, UiKit.PRIMARY).apply {
                isClickable = true
                isFocusable = true
                setOnClickListener { copyCode(c.code) }
            },
            LinearLayout.LayoutParams(px(24), px(24))
        )
        content.addView(codeCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))

        // Progres kelas
        val progress = ClassStore.progress(this, c)
        val progRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        progRow.addView(UiKit.tv(this, "Progres Kelas", 12.5f, UiKit.NAVY, true), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        progRow.addView(UiKit.tv(this, "$progress%", 12.5f, UiKit.MUTED))
        content.addView(progRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        content.addView(ClassUi.progressBar(this, progress), UiKit.params(this, UiKit.MATCH, px(8), top = 8))

        // Tab
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (label in listOf("Materi", "Tugas", "Kuis", "Diskusi", "Nilai")) {
            val on = label == "Materi"
            val t = UiKit.tv(this, label, 12.5f, if (on) Color.WHITE else UiKit.MUTED, true).apply {
                gravity = Gravity.CENTER
                background = UiKit.rounded(this@DetailKelasPelajarActivity, if (on) UiKit.PRIMARY else UiKit.DISABLED, 12)
                isClickable = true
                isFocusable = true
                setOnClickListener { onTab(label, c) }
            }
            tabs.addView(t, UiKit.params(this, 0, px(40), end = 6, weight = 1f))
        }
        content.addView(tabs, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))

        // Daftar pertemuan
        content.addView(
            UiKit.tv(this, "Daftar Pertemuan", 17f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22, bottom = 10)
        )
        val meetingList = ClassStore.meetings(this, c)
        if (meetingList.isEmpty()) {
            content.addView(UiKit.tv(this, "Pengajar belum menambahkan materi.", 13f, UiKit.MUTED))
        }
        for (m in meetingList) {
            content.addView(meetingCard(c, m), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 10))
        }

        root.addView(scroll, UiKit.scrollParams())
        return root
    }

    // ------------------------------------------------------------------
    // Detail kelas mandiri: gaya senada KelolaKelasActivity (tanpa tombol ubah/hapus/tambah)
    // ------------------------------------------------------------------

    private fun squareButton(iconRes: Int, desc: String, onClick: () -> Unit): View =
        FrameLayout(this).apply {
            background = UiKit.rounded(this@DetailKelasPelajarActivity, UiKit.SOFT, 12)
            contentDescription = desc
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            addView(
                ImageView(this@DetailKelasPelajarActivity).apply {
                    setImageResource(iconRes)
                    setColorFilter(UiKit.PRIMARY)
                },
                FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER)
            )
        }

    private fun topBar(c: ClassInfo): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(20), px(16), px(12), px(8))
        }
        bar.addView(
            ImageView(this).apply {
                setImageResource(R.drawable.ic_back)
                contentDescription = "Kembali"
                isClickable = true
                isFocusable = true
                setOnClickListener { finish() }
            },
            LinearLayout.LayoutParams(px(32), px(32))
        )
        bar.addView(
            UiKit.tv(this, "Detail Kelas", 20f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, start = 16, weight = 1f)
        )
        bar.addView(
            ImageView(this).apply {
                setImageResource(R.drawable.ic_more_vert)
                setColorFilter(UiKit.NAVY)
                setPadding(px(8), px(8), px(8), px(8))
                contentDescription = "Menu kelas"
                isClickable = true
                isFocusable = true
                setOnClickListener { showMenu(it, c) }
            },
            LinearLayout.LayoutParams(px(40), px(40))
        )
        return bar
    }

    private fun buildMandiri(c: ClassInfo): View {
        val meetingList = mandiriMeetings ?: emptyList()
        val materialCount = meetingList.sumOf { it.materials }
        val taskCount = TaskStore.countFor(this, c.code)
        val quizCount = QuizStore.countFor(this, c.code)

        val root = UiKit.root(this)
        root.addView(topBar(c))
        val (scroll, content) = UiKit.scroll(this)

        val white45 = Color.argb(45, 255, 255, 255)

        // ---------------- Banner kelas ----------------
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(18), px(18), px(18), px(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(24, 48, 92), Color.rgb(38, 78, 150))
            ).apply {
                cornerRadius = px(20).toFloat()
                setStroke(px(1), Color.argb(40, 255, 255, 255))
            }
            elevation = px(3).toFloat()
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(UiKit.badge(this, c.iconRes, Color.WHITE, white45, 56, 16, 28))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(
            UiKit.tv(this, c.name, 20f, Color.WHITE, true).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
        )
        col.addView(
            UiKit.tv(this, "Kelas Mandiri", 11.5f, Color.WHITE, true).apply {
                background = UiKit.rounded(this@DetailKelasPelajarActivity, white45, 8)
                setPadding(px(10), px(3), px(10), px(3))
            },
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
        )
        top.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        header.addView(top)

        val ownerName = c.teacher.ifBlank { "Pengajar" }
        val owner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        owner.addView(
            TextView(this).apply {
                text = ownerName.take(1).uppercase()
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                background = UiKit.oval(white45)
            },
            LinearLayout.LayoutParams(px(36), px(36))
        )
        val ownerCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ownerCol.addView(UiKit.tv(this, ownerName, 13f, Color.WHITE, true))
        ownerCol.addView(UiKit.tv(this, "Pengajar kelas", 11.5f, Color.argb(200, 255, 255, 255)))
        owner.addView(ownerCol, UiKit.params(this, 0, UiKit.WRAP, start = 10, weight = 1f))
        header.addView(owner, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        content.addView(header)

        // ---------------- Ringkasan angka ----------------
        val statsCard = UiKit.card(this).apply { setPadding(px(12), px(14), px(12), px(14)) }
        statsCard.addView(ClassCards.statsRow(this, c.participants, materialCount, taskCount, quizCount))
        content.addView(statsCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        // ---------------- Tentang kelas ----------------
        val about = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(16)) }
        about.addView(UiKit.tv(this, "Tentang Kelas", 14f, UiKit.NAVY, true))
        about.addView(
            UiKit.tv(this, c.description.ifBlank { "Belum ada deskripsi kelas." }, 13f, UiKit.MUTED)
                .apply { setLineSpacing(px(2).toFloat(), 1f) },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
        )
        val metaChips = listOf(c.field).filter { it.isNotBlank() }
        if (metaChips.isNotEmpty()) {
            val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            metaChips.forEach {
                chipRow.addView(ClassUi.chip(this, it), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, end = 6))
            }
            about.addView(
                HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(chipRow)
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
            )
        }
        content.addView(about, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        // ---------------- Kode kelas ----------------
        val codeCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(16)) }
        codeCard.addView(UiKit.tv(this, "Kode Kelas", 12f, UiKit.MUTED))
        val codeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        codeRow.addView(
            UiKit.tv(this, c.code, 24f, UiKit.NAVY, true).apply { letterSpacing = 0.1f },
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        codeRow.addView(
            squareButton(R.drawable.ic_copy, "Salin kode") { copyCode(c.code) },
            UiKit.params(this, px(42), px(42))
        )
        codeCard.addView(codeRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
        content.addView(codeCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        // ---------------- Progres belajar ----------------
        val progCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(16)) }
        val progRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        progRow.addView(UiKit.tv(this, "Progres Belajar", 14f, UiKit.NAVY, true), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        
        val progValueTv = UiKit.tv(this, "0%", 13f, UiKit.MUTED)
        progRow.addView(progValueTv)
        progCard.addView(progRow)
        
        val progressBarView = ClassUi.progressBar(this, 0)
        progCard.addView(progressBarView, UiKit.params(this, UiKit.MATCH, px(8), top = 10))
        
        progCard.setOnClickListener {
            showRincianPresensiDialog(c, meetingList, emptyMap())
        }
        ClassCards.ripple(this, progCard, 16)
        content.addView(progCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        val currentUserUid = FirebaseAuthManager.currentUser?.uid
        if (currentUserUid != null && meetingList.isNotEmpty()) {
            FirebaseManager.loadAllPresence(
                classCode = c.code,
                studentUid = currentUserUid,
                onSuccess = { list ->
                    if (isFinishing || isDestroyed) return@loadAllPresence
                    val presenceMap = list.associate { 
                        (it["materialId"] as? String).orEmpty() to (it["status"] as? String).orEmpty() 
                    }
                    val total = meetingList.size
                    val hadirCount = meetingList.count { m ->
                        val st = presenceMap[m.materialId].orEmpty()
                        st.equals("H", true) || st.equals("Hadir", true)
                    }
                    val pct = if (total == 0) 0 else (hadirCount * 100 / total)
                    progValueTv.text = "$pct%"
                    progCard.removeAllViews()
                    
                    val newRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    newRow.addView(UiKit.tv(this, "Progres Belajar", 14f, UiKit.NAVY, true), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
                    newRow.addView(UiKit.tv(this, "$pct%", 13f, UiKit.MUTED))
                    progCard.addView(newRow)
                    progCard.addView(ClassUi.progressBar(this, pct), UiKit.params(this, UiKit.MATCH, px(8), top = 10))
                    progCard.setOnClickListener {
                        showRincianPresensiDialog(c, meetingList, presenceMap)
                    }
                },
                onFailure = {}
            )
        }

        // ---------------- Tab segmen ----------------
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@DetailKelasPelajarActivity, Color.WHITE, 16, UiKit.BORDER)
            setPadding(px(4), px(4), px(4), px(4))
        }
        for (label in listOf("Materi", "Tugas", "Kuis", "Diskusi", "Nilai")) {
            val on = label == "Materi"
            val count = when (label) {
                "Materi" -> meetingList.size
                "Tugas" -> taskCount
                "Kuis" -> quizCount
                else -> -1
            }
            val text = if (count >= 0) "$label $count" else label
            val t = UiKit.tv(this, text, 12f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                if (on) background = UiKit.rounded(this@DetailKelasPelajarActivity, UiKit.PRIMARY, 12)
                isClickable = true
                isFocusable = true
                setOnClickListener { onTab(label, c) }
            }
            tabs.addView(t, UiKit.params(this, 0, px(38), weight = 1f))
        }
        content.addView(tabs, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        // ---------------- Daftar pertemuan ----------------
        val listHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listHeader.addView(
            UiKit.tv(this, "Daftar Pertemuan", 17f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        listHeader.addView(UiKit.tv(this, "${meetingList.size} pertemuan", 12.5f, UiKit.MUTED))
        content.addView(listHeader, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 22, bottom = 10))

        if (meetingList.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(28), px(24), px(28))
            }
            empty.addView(UiKit.badge(this, R.drawable.ic_folder, UiKit.PRIMARY, UiKit.SOFT, 56, 28, 26))
            empty.addView(
                UiKit.tv(this, "Belum ada pertemuan", 15f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14)
            )
            empty.addView(
                UiKit.tv(this, "Materi dari pengajar akan muncul di sini.", 12.5f, UiKit.MUTED)
                    .apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
            )
            content.addView(empty)
        }
        for (m in meetingList) {
            content.addView(
                meetingCardMandiri(c, m, meetingList),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 12)
            )
        }

        root.addView(scroll, UiKit.scrollParams())
        return root
    }

    private fun meetingCardMandiri(
        c: ClassInfo,
        m: Meeting,
        meetingList: List<Meeting>
    ): View {
        val isCompleted = ClassStore.isDone(this, c.code, m.number)
        val firstOpen = meetingList.firstOrNull {
            !ClassStore.isDone(this, c.code, it.number)
        }
        val status = when {
            isCompleted -> "Selesai"
            firstOpen?.number == m.number -> "Sedang"
            else -> "Belum"
        }
        val card = UiKit.card(this).apply {
            setPadding(px(14), px(14), px(14), px(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { openMeeting(c, m) }
        }
        ClassCards.ripple(this, card, 16)
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iconBg = if (status == "Selesai") Color.parseColor("#1B5FA8") else UiKit.PRIMARY
        head.addView(UiKit.badge(this, R.drawable.ic_description, Color.WHITE, iconBg, 44, 12, 22))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, "Pertemuan ${m.number}", 12f, UiKit.MUTED))
        col.addView(
            UiKit.tv(this, m.title, 15f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        head.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        head.addView(ClassUi.statusChip(this, status))
        card.addView(head)
        if (m.description.isNotBlank()) {
            card.addView(
                UiKit.tv(this, m.description, 13f, UiKit.MUTED).apply {
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
            )
        }
        val file = if (m.fileName.isNotBlank()) "Lampiran: ${m.fileName}" else "Tanpa lampiran"
        card.addView(
            UiKit.tv(this, "$file  •  ${m.date}", 11.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        return card
    }

    private fun meetingCard(c: ClassInfo, m: Meeting): View {
        val status = ClassStore.statusOf(this, c, m)
        val card = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), px(14), px(14), px(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { openMeeting(c, m) }
        }
        val iconBg = if (status == "Selesai") Color.parseColor("#1B5FA8") else UiKit.PRIMARY
        card.addView(UiKit.badge(this, R.drawable.ic_description, Color.WHITE, iconBg, 48, 12, 24))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, "Pertemuan ${m.number}", 14f, UiKit.NAVY, true))
        col.addView(UiKit.tv(this, m.title, 13f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))
        col.addView(
            UiKit.tv(this, "${m.materials} materi · ${m.date}", 11.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        card.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        card.addView(ClassUi.statusChip(this, status))
        return card
    }

    private fun showRincianPresensiDialog(c: ClassInfo, meetingList: List<Meeting>, presenceMap: Map<String, String>) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Rincian Presensi & Progres")
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(20), px(16), px(20), px(16))
        }
        
        val total = meetingList.size
        val hadirCount = meetingList.count { m ->
            val st = presenceMap[m.materialId].orEmpty()
            st.equals("H", true) || st.equals("Hadir", true)
        }
        val pct = if (total == 0) 0 else (hadirCount * 100 / total)
        
        container.addView(UiKit.tv(this, "Total Hadir: $hadirCount dari $total pertemuan ($pct%)", 14f, UiKit.NAVY, true))
        container.addView(UiKit.tv(this, "Berikut adalah status presensi per pertemuan:", 12.5f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 12))
        
        for (m in meetingList) {
            val card = UiKit.card(this).apply { setPadding(px(14), px(12), px(14), px(12)) }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(UiKit.tv(this, "Pertemuan ${m.number}: ${m.title}", 14f, UiKit.NAVY, true))
            
            val st = presenceMap[m.materialId].orEmpty()
            val statusText = when {
                st.equals("H", true) || st.equals("Hadir", true) -> "Hadir"
                st.equals("I", true) || st.equals("Izin", true) -> "Izin"
                st.equals("S", true) || st.equals("Sakit", true) -> "Sakit"
                st.equals("A", true) || st.equals("Alpha", true) -> "Alpha"
                else -> "Belum Presensi"
            }
            val statusColor = if (statusText == "Hadir") UiKit.SUCCESS else UiKit.MUTED
            
            col.addView(UiKit.tv(this, "Status: $statusText", 12.5f, statusColor, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4))
            row.addView(col, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            card.addView(row)
            container.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 8))
        }
        
        val scroll = android.widget.ScrollView(this).apply {
            addView(container)
        }
        builder.setView(scroll)
        builder.setPositiveButton("Tutup", null)
        builder.show()
    }

    private fun openMeeting(c: ClassInfo, m: Meeting) {
        val intent = UiKit.withProfile(Intent(this, DetailMateriActivity::class.java), role, mode).apply {
            putExtra(DetailMateriActivity.EXTRA_CODE, c.code)
            putExtra(DetailMateriActivity.EXTRA_NUMBER, m.number)
        }
        startActivity(intent)
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = true)
    }

    private fun onTab(label: String, c: ClassInfo) {
        val next = when (label) {
            "Materi" -> return
            "Kuis" -> UiKit.withProfile(Intent(this, KuisPelajarMandiriActivity::class.java), role, mode)
                .putExtra(KuisPelajarMandiriActivity.EXTRA_CODE, c.code)
            "Tugas" -> UiKit.withProfile(Intent(this, TugasPelajarActivity::class.java), role, mode)
                .putExtra(TugasPelajarActivity.EXTRA_CODE, c.code)
            "Diskusi" -> UiKit.withProfile(Intent(this, DiskusiKelasActivity::class.java), role, mode)
                .putExtra(DiskusiKelasActivity.EXTRA_CODE, c.code)
            "Nilai" -> UiKit.withProfile(Intent(this, NilaiPelajarActivity::class.java), role, mode)
                .putExtra(NilaiPelajarActivity.EXTRA_CODE, c.code)
            else -> {
                UiKit.toast(this, "Halaman $label akan segera hadir")
                return
            }
        }
        startActivity(next)
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = true)
    }

    private fun copyCode(code: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Kode kelas", code))
        UiKit.toast(this, "Kode kelas disalin")
    }

    @Suppress("UNUSED_PARAMETER")
    private fun showMenu(anchor: View, c: ClassInfo) {
        ClassActionSheet.show(
            this,
            "Aksi Kelas ${c.name}",
            listOf(
                ClassActionSheet.Row(
                    iconRes = R.drawable.ic_logout,
                    label = "Keluar dari kelas",
                    danger = true
                ) { confirmLeave(c) }
            )
        )
    }

    private fun confirmLeave(c: ClassInfo) {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari kelas?")
            .setMessage("Kamu tidak akan lagi melihat kelas ${c.name}. Kamu bisa bergabung lagi dengan kode kelas.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                if (isLeaving) return@setPositiveButton
                isLeaving = true

                // Kelas contoh tidak memiliki keanggotaan Firestore.
                if (ClassStore.find(c.code) != null) {
                    ClassStore.leave(this, c.code)
                    UiKit.toast(this, "Kamu keluar dari kelas ${c.name}")
                    finish()
                    return@setPositiveButton
                }

                UiKit.toast(this, "Menghapus keanggotaan kelas...")

                FirebaseManager.leaveTeacherClass(
                    code = c.code,
                    onSuccess = {
                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread

                            ClassStore.leave(this, c.code)
                            UiKit.toast(
                                this,
                                "Kamu keluar dari kelas ${c.name}"
                            )
                            finish()
                        }
                    },
                    onFailure = { message ->
                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread

                            isLeaving = false
                            UiKit.toast(this, message)
                        }
                    }
                )
            }
            .show()
    }

    companion object {
        const val EXTRA_CODE = "extra_class_code_pelajar"
    }
}
