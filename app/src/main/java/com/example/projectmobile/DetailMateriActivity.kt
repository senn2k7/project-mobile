package com.example.projectmobile

import android.app.DownloadManager
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent
import com.example.projectmobile.ui.pengajar.institusi.Kelas
import com.example.projectmobile.ui.pengajar.institusi.PengajarUiState

/** Detail materi per pertemuan: pendahuluan, file materi, dan aksi belajar. */
class DetailMateriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var info: ClassInfo? = null
    private var meeting: Meeting? = null


    override fun finish() {
        super.finish()
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = false)
    }

    private data class MaterialFile(val name: String, val size: String, val color: Int, val action: String)

    private val files = listOf(
        MaterialFile("Panduan Android Studio.pdf", "2.5 MB", Color.parseColor("#FF6B7A"), "Buka"),
        MaterialFile("Pengenalan Android Studio.pptx", "4.2 MB", Color.parseColor("#FFA52F"), "Unduh"),
        MaterialFile("Latihan Praktik.docx", "1.1 MB", Color.parseColor("#1D5EFF"), "Unduh")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        val c = intent.getStringExtra(EXTRA_CODE)?.let { ClassStore.byCode(this, it) }
        val number = intent.getIntExtra(EXTRA_NUMBER, 1)
        
        // Selalu coba buat synthetic ClassInfo untuk jalur institusi jika EXTRA_CODE ada
        val extraCode = intent.getStringExtra(EXTRA_CODE).orEmpty()
        val extraKelasId = intent.getStringExtra(EXTRA_KELAS_ID).orEmpty()
        val extraTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val extraTeacher = intent.getStringExtra(EXTRA_TEACHER).orEmpty()
        val extraClassName = intent.getStringExtra(EXTRA_CLASS_NAME).orEmpty()

        // Jalur institusi: materi ada di kelas_institusi/{kelasId}/materi, bukan kelas_mandiri.
        if (extraKelasId.isNotBlank() || mode == ModePembelajaranActivity.MODE_INSTITUSI) {
            val synthetic = ClassInfo(
                code = extraKelasId.ifBlank { extraCode },
                name = extraClassName,
                teacher = extraTeacher,
                field = ClassStore.TYPE_INSTITUSI,
                participants = 0,
                type = ClassStore.TYPE_INSTITUSI,
                description = "",
                iconRes = R.drawable.ic_book,
                nextMeeting = "",
                schedule = ""
            )
            val fromJadwal = Meeting(
                number = number,
                title = extraTitle.ifBlank { "Pertemuan $number" },
                materials = 1,
                date = intent.getStringExtra(EXTRA_DATE).orEmpty(),
                fileName = intent.getStringExtra(EXTRA_FILE_NAME).orEmpty(),
                custom = true
            )
            info = synthetic
            meeting = fromJadwal
            setContentView(build(synthetic, fromJadwal))

            if (extraKelasId.isBlank()) return

            FirebaseManager.getInstitutionMaterials(
                kelasId = extraKelasId,
                onSuccess = { meetings ->
                    val selected = meetings.firstOrNull { it.number == number } ?: return@getInstitutionMaterials
                    val shown = selected.copy(
                        title = selected.title.ifBlank { fromJadwal.title },
                        date = selected.date.ifBlank { fromJadwal.date },
                        fileName = selected.fileName.ifBlank { fromJadwal.fileName }
                    )
                    meeting = shown
                    if (!isFinishing && !isDestroyed) setContentView(build(synthetic, shown))
                },
                onFailure = { /* tetap tampilkan data jadwal pertemuan */ }
            )
            return
        }

        if (c != null) {
            info = c
        } else if (extraCode.isNotBlank() && (extraClassName.isNotBlank() || extraTitle.isNotBlank())) {
            // Kelas institusi dari Firestore: ClassStore tak kenal doc id, pakai data dari intent.
            val synthetic = ClassInfo(
                code = extraCode,
                name = extraClassName,
                teacher = extraTeacher,
                field = ClassStore.TYPE_INSTITUSI,
                participants = 0,
                type = ClassStore.TYPE_INSTITUSI,
                description = "",
                iconRes = R.drawable.ic_book,
                nextMeeting = "",
                schedule = ""
            )
            info = synthetic
            val selected = Meeting(
                number = number,
                title = extraTitle.ifBlank { "Pertemuan $number" },
                materials = 1,
                date = intent.getStringExtra(EXTRA_DATE).orEmpty(),
                fileName = intent.getStringExtra(EXTRA_FILE_NAME).orEmpty(),
                custom = true
            )
            meeting = selected
            setContentView(build(synthetic, selected))
            return
        } else {
            UiKit.toast(this, "Kelas tidak ditemukan")
            finish()
            return
        }

        if (c.type == ClassStore.TYPE_MANDIRI) {
            FirebaseManager.getClassMaterials(
                classCode = c.code,
                onSuccess = { meetings ->
                    val selected = meetings.firstOrNull { it.number == number }
                    if (selected == null) {
                        UiKit.toast(this, "Materi tidak ditemukan")
                        finish()
                    } else {
                        meeting = selected
                        setContentView(build(c, selected))
                    }
                },
                onFailure = { message ->
                    UiKit.toast(this, message)
                    finish()
                }
            )
        } else {
            // Instansial materi dari Firestore untuk kelas institusi
            FirebaseManager.getInstitutionMaterials(
                kelasId = extraKelasId.ifBlank { c.code },
                onSuccess = { meetings ->
                    val selected = meetings.firstOrNull { it.number == number }
                    if (selected == null) {
                        UiKit.toast(this, "Materi tidak ditemukan")
                        finish()
                    } else {
                        meeting = selected
                        setContentView(build(c, selected))
                    }
                },
                onFailure = { message ->
                    UiKit.toast(this, message)
                    finish()
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val c = info ?: return
        val m = meeting ?: return
        setContentView(build(c, m))
    }

    private fun build(c: ClassInfo, m: Meeting): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Detail Kelas") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val card = UiKit.card(this).apply { setPadding(px(16), px(16), px(16), px(16)) }

        // Judul materi
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tBox = FrameLayout(this).apply { background = UiKit.rounded(this@DetailMateriActivity, UiKit.PRIMARY, 14) }
        tBox.addView(
            UiKit.tv(this, "T", 28f, Color.WHITE).apply { gravity = Gravity.CENTER },
            FrameLayout.LayoutParams(UiKit.MATCH, UiKit.MATCH, Gravity.CENTER)
        )
        head.addView(tBox, LinearLayout.LayoutParams(px(64), px(64)))
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(UiKit.tv(this, m.title, 18f, UiKit.NAVY, true))
        titleCol.addView(ClassUi.chip(this, "Pertemuan ${m.number}"), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8))
        head.addView(titleCol, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        card.addView(head)

        // Pengajar
        val teacher = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        teacher.addView(UiKit.avatar(this, 36, withCamera = false).view)
        val tCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tCol.addView(UiKit.tv(this, c.teacher, 13f, UiKit.NAVY, true))
        tCol.addView(UiKit.tv(this, m.date, 11.5f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 1))
        teacher.addView(tCol, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 10))
        card.addView(teacher, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))

        // Tab
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@DetailMateriActivity, UiKit.SOFT, 12)
            setPadding(px(4), px(4), px(4), px(4))
        }
        val t = UiKit.tv(this, "Materi", 12f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.rounded(this@DetailMateriActivity, UiKit.PRIMARY, 10)
        }
        tabs.addView(t, UiKit.params(this, UiKit.MATCH, px(34)))
        card.addView(tabs, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))

        // Pendahuluan
        card.addView(
            UiKit.tv(this, "Pendahuluan", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20)
        )
        card.addView(
            UiKit.tv(this, intro(m), 13.5f, UiKit.MUTED).apply { setLineSpacing(px(4).toFloat(), 1f) },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
        )

        // File materi
        card.addView(
            UiKit.tv(this, "File Materi", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20, bottom = 4)
        )
        for (f in filesFor(m)) card.addView(fileRow(f), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        content.addView(card)
        root.addView(scroll, UiKit.scrollParams())

        return root
    }

    private fun intro(m: Meeting): String =
        if (m.custom) {
            m.description.ifBlank { "Materi ${m.title} dari pengajar." }
        } else if (m.number == 1 && m.title.contains("Android Studio")) {
            "Android Studio adalah Integrated Development Environment (IDE) resmi dari Google untuk mengembangkan aplikasi Android. Dalam pertemuan ini, kita akan mempelajari dasar-dasar Android Studio, struktur proyek, dan konfigurasi awal."
        } else {
            "Pada pertemuan ini kita membahas ${m.title}. Pelajari materi dan file pendukung di bawah, lalu kerjakan latihan yang diberikan pengajar."
        }

    private fun filesFor(m: Meeting): List<MaterialFile> =
        if (m.custom) {
            if (m.fileName.isNotBlank()) {
                listOf(MaterialFile(m.fileName, formatFileSize(m.fileSize), Color.parseColor("#FF6B7A"), "Unduh"))
            } else {
                emptyList()
            }
        } else {
            files
        }

    private fun fileRow(f: MaterialFile): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@DetailMateriActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(10), px(10), px(14), px(10))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val current = meeting
                if (current?.custom == true) {
                    downloadMaterial(current)
                } else {
                    UiKit.toast(
                        this@DetailMateriActivity,
                        if (f.action == "Buka") "Materi contoh: ${f.name}"
                        else "File contoh: ${f.name}"
                    )
                }
            }
        }
        row.addView(UiKit.badge(this, R.drawable.ic_description, Color.WHITE, f.color, 44, 10, 22))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, f.name, 13f, UiKit.NAVY, true))
        col.addView(UiKit.tv(this, f.size, 11.5f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2))
        row.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        row.addView(UiKit.tv(this, f.action, 13f, UiKit.PRIMARY, true))
        return row
    }

    private fun downloadMaterial(m: Meeting) {
        requestSignedUrl(m) { url ->
            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setTitle(m.fileName)
                    setDescription("Mengunduh materi kelas")
                    setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    )
                    setMimeType(m.mimeType.ifBlank { "application/octet-stream" })
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(false)
                    setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        m.fileName.substringAfterLast('/').ifBlank { "materi" }
                    )
                }

                val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                manager.enqueue(request)
                UiKit.toast(this, "Unduhan dimulai: ${m.fileName}")
            } catch (error: Exception) {
                UiKit.toast(this, "Gagal memulai unduhan: ${error.message}")
            }
        }
    }

    private fun requestSignedUrl(m: Meeting, onReady: (String) -> Unit) {
        if (m.filePath.isBlank()) {
            UiKit.toast(this, "Lokasi file materi tidak tersedia.")
            return
        }

        UiKit.toast(this, "Menyiapkan file materi...")

        FirebaseAuthManager.getIdToken(
            onSuccess = { token ->
                Thread {
                    try {
                        val url = MateriStorageApi.signedUrl(
                            token = token,
                            classCode = info?.code.orEmpty(),
                            filePath = m.filePath
                        )

                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) onReady(url)
                        }
                    } catch (error: Exception) {
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                UiKit.toast(
                                    this,
                                    error.message ?: "Gagal mendapatkan akses file."
                                )
                            }
                        }
                    }
                }.start()
            },
            onFailure = { message ->
                UiKit.toast(this, message)
            }
        )
    }

    private fun formatFileSize(size: Long): String =
        when {
            size <= 0L -> "Ukuran tidak diketahui"
            size < 1024L -> "$size B"
            size < 1024L * 1024L -> "%.1f KB".format(size / 1024.0)
            else -> "%.1f MB".format(size / (1024.0 * 1024.0))
        }

    private fun onTab(label: String, c: ClassInfo) {
        val next = when (label) {
            "Materi" -> return
            "Presensi" -> UiKit.withProfile(Intent(this, PresensiPelajarActivity::class.java), role, mode)
                .putExtra(PresensiPelajarActivity.EXTRA_CODE, c.code)
                .putExtra(PresensiPelajarActivity.EXTRA_NUMBER, meeting?.number ?: 0)
            "Kuis" -> UiKit.withProfile(Intent(this, KuisPelajarMandiriActivity::class.java), role, mode)
                .putExtra(KuisPelajarMandiriActivity.EXTRA_CODE, c.code)
            "Tugas" -> UiKit.withProfile(Intent(this, TugasPelajarActivity::class.java), role, mode)
                .putExtra(TugasPelajarActivity.EXTRA_CODE, c.code)
            "Diskusi" -> UiKit.withProfile(Intent(this, DiskusiKelasActivity::class.java), role, mode)
                .putExtra(DiskusiKelasActivity.EXTRA_CODE, c.code)
            else -> {
                UiKit.toast(this, "Halaman $label akan segera hadir")
                return
            }
        }
        startActivity(next)
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = true)
    }

    companion object {
        const val EXTRA_CODE = "extra_materi_class_code"
        const val EXTRA_KELAS_ID = "extra_materi_kelas_id"
        const val EXTRA_NUMBER = "extra_materi_number"
        const val EXTRA_TITLE = "extra_materi_title"
        const val EXTRA_DATE = "extra_materi_date"
        const val EXTRA_CLASS_NAME = "extra_materi_class_name"
        const val EXTRA_TEACHER = "extra_materi_teacher"
        const val EXTRA_FILE_NAME = "extra_materi_file_name"
    }
}
