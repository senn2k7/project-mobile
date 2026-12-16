package com.example.projectmobile.ui.pengajar.institusi

import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.PaintDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import android.webkit.MimeTypeMap
import com.example.projectmobile.FirebaseAuthManager
import com.example.projectmobile.MateriStorageApi
import com.example.projectmobile.PertemuanJadwal
import com.example.projectmobile.R
import com.example.projectmobile.TeacherClassStore
import com.example.projectmobile.UiKit
import com.example.projectmobile.px
import kotlinx.coroutines.flow.collect
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.launch
import kotlin.coroutines.suspendCoroutine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Detail satu pertemuan: form topik + upload file, status presensi dari presensi manual. */
class PengajarDetailPertemuanActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_detail_pertemuan_kelas_id"
        const val EXTRA_PERTEMUAN = "extra_detail_pertemuan_ke"
        const val MAX_TOPIK = 200
    }

    private var kelasId = ""
    private var ke = 1
    private var pertemuan: PertemuanJadwal? = null

    private lateinit var etTopik: EditText
    private lateinit var tvPresensi: TextView
    private lateinit var tvDropArea: LinearLayout
    private lateinit var tvDropLabel: TextView
    private lateinit var tvDropHint: TextView
    private lateinit var tvCounter: TextView

    private var fileUri: Uri? = null
    private var pilihanNamaFile = ""
    private var ukuranFile = 0L
    private var mimeFile = ""
    private var kodeKelas = ""

    private val pilihFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            fileUri = uri
            pilihanNamaFile = namaFile(uri)
            val ext = uri.lastPathSegment?.substringAfterLast('.', "").orEmpty()
            mimeFile = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            ukuranFile = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            refreshFileLabel()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        kelasId = intent.getStringExtra(EXTRA_KELAS_ID).orEmpty()
        ke = intent.getIntExtra(EXTRA_PERTEMUAN, 0)
        if (kelasId.isBlank() || ke <= 0) {
            finish()
            return
        }
        window.statusBarColor = Color.parseColor("#F8FAFC")
        window.navigationBarColor = Color.parseColor("#F8FAFC")

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Jalur cloud → aplikasi: setiap perubahan dokumen kelas langsung memperbarui layar.
                PengajarRepositoryProvider.provideKelasRepo().kelasById(kelasId).collect { kelas ->
                    terimaCloud(kelas)
                }
            }
        }
    }

    private suspend fun terimaCloud(kelas: Kelas?) {
        val p = kelas?.pertemuanJadwal?.firstOrNull { it.ke == ke }
        if (kelas == null || p == null) {
            Toast.makeText(this, "Pertemuan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        kodeKelas = kelas.kodeKelas
        pertemuan = p
        if (!::etTopik.isInitialized) {
            PertemuanPresensi.seedRosterIfEmpty(this@PengajarDetailPertemuanActivity, kelasId)
            buildUi()
        } else {
            if (!etTopik.hasFocus() && etTopik.text.toString() != p.topik.orEmpty()) {
                etTopik.setText(p.topik.orEmpty())
                etTopik.setSelection(etTopik.text.length)
            }
            if (fileUri == null) refreshFileLabel()
            refreshPresensi()
        }
        simpanCacheLokal(kelas)
    }

    /** Jalur aplikasi → penyimpanan lokal: cache kelas ikut diperbarui dari data cloud. */
    private fun simpanCacheLokal(kelas: Kelas) {
        val lama = TeacherClassStore.byCode(this, kelas.kodeKelas) ?: return
        if (lama.pertemuanJadwal == kelas.pertemuanJadwal && lama.participantCount == kelas.jumlahPelajar) return
        TeacherClassStore.update(
            this,
            lama.copy(
                name = kelas.namaKelas.ifBlank { lama.name },
                description = kelas.deskripsi,
                topic = kelas.namaMataKuliah.ifBlank { lama.topic },
                category = kelas.jenisInstitusi.ifBlank { lama.category },
                level = kelas.semester.ifBlank { lama.level },
                participantCount = kelas.jumlahPelajar,
                jenjang = kelas.jenjang.ifBlank { lama.jenjang },
                ruang = kelas.ruang.ifBlank { lama.ruang },
                prodi = kelas.prodi.ifBlank { lama.prodi },
                jumlahPertemuan = if (kelas.jumlahPertemuan > 0) kelas.jumlahPertemuan else lama.jumlahPertemuan,
                pertemuan = kelas.pertemuan.ifEmpty { lama.pertemuan },
                pertemuanJadwal = kelas.pertemuanJadwal,
                jadwalMulai = kelas.jadwalMulai,
                jadwalSelesai = kelas.jadwalSelesai
            )
        )
    }

    private fun buildUi() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Pertemuan $ke") { finish() })
        val (scroll, body) = UiKit.scroll(this)

        val p = pertemuan
        if (p == null) {
            Toast.makeText(this, "Pertemuan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val info = UiKit.card(this).apply {
            background = UiKit.rounded(this@PengajarDetailPertemuanActivity, Color.parseColor("#EFF6FF"), 12, Color.parseColor("#DCE7F4"))
            setPadding(px(16), px(14), px(16), px(14))
        }
        info.addView(UiKit.tv(this, "Pertemuan $ke", 20f, Color.parseColor("#19365F"), true))
        if (p != null && p.mulai > 0) {
            val fmt = SimpleDateFormat("EEE, d MMM yyyy • HH:mm", Locale("id", "ID"))
            val jam = SimpleDateFormat("HH:mm", Locale("id", "ID"))
            info.addView(
                UiKit.tv(
                    this,
                    "${fmt.format(Date(p.mulai))}-${jam.format(Date(p.selesai))}",
                    12.5f, Color.parseColor("#64748B")
                ),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 3)
            )
        }
        body.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 14))

        body.addView(UiKit.fieldLabel(this, "Topik Pertemuan", true), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20))
        etTopik = UiKit.input(this, "Masukkan topik pertemuan...", p?.topik.orEmpty(), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE).apply {
            setSingleLine(false)
            gravity = Gravity.TOP or Gravity.START
            setMinLines(3)
            setMaxLines(5)
            setPadding(px(16), px(14), px(16), px(14))
            filters = (filters ?: emptyArray()) + InputFilter.LengthFilter(MAX_TOPIK)
            background = UiKit.rounded(this@PengajarDetailPertemuanActivity, Color.WHITE, 12, Color.parseColor("#E2E8F0"))
            textSize = 14f
            setTextColor(Color.parseColor("#19365F"))
            setHintTextColor(Color.parseColor("#7186A5"))
        }
        body.addView(etTopik, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        tvCounter = UiKit.tv(this, "0 / 200", 11f, Color.parseColor("#7186A5"))
        body.addView(tvCounter, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
        etTopik.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { refreshCounter() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        })
        refreshCounter()

        body.addView(UiKit.fieldLabel(this, "File Lampiran", required = false), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 24))

        val activity = this@PengajarDetailPertemuanActivity
        tvDropArea = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(16), px(22), px(16), px(22))
            isClickable = true
            isFocusable = true
            contentDescription = "Pilih file lampiran"
            setOnClickListener { pilihFile.launch(arrayOf("*/*")) }
            // Ikon unggah dengan warna #64748B, latar #EFF6FF
            addView(UiKit.badge(activity, R.drawable.ic_upload, Color.parseColor("#19365F"), Color.parseColor("#EFF6FF"), 56, 28, 24))
            // Label
            tvDropLabel = UiKit.tv(activity, "Upload File Lampiran", 15f, Color.parseColor("#1D4ED8"), true).apply {
                gravity = Gravity.CENTER
            }
            addView(tvDropLabel, UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 12, bottom = 2))
            tvDropHint = UiKit.tv(activity, "Pilih file ke sini", 12f, Color.parseColor("#7186A5")).apply {
                gravity = Gravity.CENTER
            }
            addView(tvDropHint, UiKit.params(activity, UiKit.MATCH, UiKit.WRAP))
        }
        // Apply border dashed ke drop area
        tvDropArea.background = dashedDropBackground(false)
        body.addView(tvDropArea, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        tvPresensi = UiKit.tv(this, "Belum presensi", 13f, Color.parseColor("#1D4ED8"), true)
        refreshPresensi()
        body.addView(tvPresensi, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        // Info box presensi - bg #EFF6FF, icon biru #1D4EDL, radius 8dp
        body.addView(UiKit.infoBox(this, "Status presensi mengikuti Presensi Manual.").apply {
            background = UiKit.rounded(this@PengajarDetailPertemuanActivity, Color.parseColor("#EFF6FF"), 8, Color.parseColor("#DCE7F4"))
        }, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20))

        val btnSimpan = UiKit.primaryButton(this, "Simpan Perubahan") { simpan() }
        btnSimpan.background = UiKit.rounded(this, Color.parseColor("#2563EB"), 14)
        btnSimpan.setMinimumHeight(px(56))
        btnSimpan.setPadding(px(12), px(0), px(12), px(0))
        btnSimpan.setTextColor(Color.parseColor("#FFFFFF"))
        btnSimpan.setTextSize(1, 14f)
        body.addView(btnSimpan, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 24))

        setContentView(root)
        root.addView(scroll, UiKit.scrollParams())
    }

    private fun refreshFileLabel() {
        if (!::tvDropArea.isInitialized) return
        val nama = pilihanNamaFile.ifBlank { pertemuan?.lampiranNama.orEmpty() }
        val adaFile = fileUri != null || nama.isNotBlank()
        tvDropLabel.text = if (adaFile) "Ganti File Lampiran" else "Upload File Lampiran"
        tvDropHint.text = if (adaFile) nama.ifBlank { "Pilih file baru untuk mengganti" } else "Pilih file ke sini"
        tvDropArea.background = dashedDropBackground(adaFile)
    }

    private fun refreshCounter() {
        if (!::tvCounter.isInitialized) return
        val jumlah = etTopik.text.toString().length
        tvCounter.text = "$jumlah / $MAX_TOPIK"
        tvCounter.setTextColor(if (jumlah >= MAX_TOPIK) UiKit.DANGER else UiKit.MUTED)
    }

    private fun dashedDropBackground(adaFile: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = px(12).toFloat()
            setColor(if (adaFile) Color.parseColor("#EFF6FF") else Color.WHITE)
            setStroke(px(2), if (adaFile) Color.parseColor("#3B82F6") else Color.parseColor("#94A3B8"), px(8).toFloat(), px(6).toFloat())
        }

    private fun refreshPresensi() {
        if (!::tvPresensi.isInitialized) return
        val penuh = PertemuanPresensi.penuh(this, kelasId, ke)
        tvPresensi.text = if (penuh) "Sudah presensi" else "Belum presensi"
        tvPresensi.setTextColor(if (penuh) UiKit.SUCCESS else UiKit.PRIMARY)
    }

    private fun simpan() {
        val topik = etTopik.text.toString().trim()
        lifecycleScope.launch {
            val uri = fileUri
            val namaLama = pertemuan?.lampiranNama?.takeIf { it.isNotBlank() }
            val urlLama = pertemuan?.lampiranUrl?.takeIf { it.isNotBlank() }
            val namaBaru: String?
            val urlBaru: String?
            if (uri == null) {
                namaBaru = namaLama
                urlBaru = urlLama
            } else {
                val token = suspendCoroutine<String> { cont ->
                    FirebaseAuthManager.getIdToken(
                        onSuccess = { cont.resume(it) },
                        onFailure = { cont.resumeWithException(Exception(it)) }
                    )
                }
                val upload = MateriStorageApi.upload(
                    this@PengajarDetailPertemuanActivity,
                    uri,
                    token,
                    kodeKelas.ifBlank { kelasId },
                    namaFile(uri),
                    mimeFile,
                    ukuranFile
                )
                namaBaru = upload.fileName
                urlBaru = upload.filePath
            }
            val penuh = PertemuanPresensi.penuh(this@PengajarDetailPertemuanActivity, kelasId, ke)
            val result = PengajarRepositoryProvider.provideKelasRepo().updatePertemuan(
                kelasId = kelasId,
                ke = ke,
                topik = topik,
                lampiranNama = namaBaru,
                lampiranUrl = urlBaru,
                sudahPresensi = penuh
            )
            result.onSuccess {
                Toast.makeText(this@PengajarDetailPertemuanActivity, "Pertemuan disimpan", Toast.LENGTH_SHORT).show()
                finish()
            }.onFailure {
                Toast.makeText(this@PengajarDetailPertemuanActivity, "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun namaFile(uri: Uri): String {
        var nama = uri.lastPathSegment.orEmpty()
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.let { nama = it }
                }
            }
        } catch (_: Exception) {
        }
        return nama
    }
}
