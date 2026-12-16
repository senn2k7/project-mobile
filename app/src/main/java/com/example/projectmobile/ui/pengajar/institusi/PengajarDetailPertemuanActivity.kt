package com.example.projectmobile.ui.pengajar.institusi

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import android.webkit.MimeTypeMap
import com.example.projectmobile.FirebaseAuthManager
import com.example.projectmobile.MateriStorageApi
import com.example.projectmobile.PertemuanJadwal
import com.example.projectmobile.R
import com.example.projectmobile.UiKit
import com.example.projectmobile.px
import kotlinx.coroutines.flow.first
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
    }

    private var kelasId = ""
    private var ke = 1
    private var pertemuan: PertemuanJadwal? = null

    private lateinit var etTopik: EditText
    private lateinit var tvFileNama: TextView
    private lateinit var tvPresensi: TextView
    private lateinit var tvUploadFile: TextView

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
        window.statusBarColor = ContextCompat.getColor(this, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.inst_bg)

        lifecycleScope.launch {
            val kelas = PengajarRepositoryProvider.provideKelasRepo().kelasById(kelasId).first()
            kodeKelas = kelas?.kodeKelas.orEmpty()
            pertemuan = kelas?.pertemuanJadwal?.firstOrNull { it.ke == ke }
            PertemuanPresensi.seedRosterIfEmpty(this@PengajarDetailPertemuanActivity, kelasId)
            buildUi()
        }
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
        val info = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        info.addView(UiKit.tv(this, "Pertemuan $ke", 16f, UiKit.NAVY, true))
        if (p != null && p.mulai > 0) {
            val fmt = SimpleDateFormat("EEE, d MMM yyyy • HH:mm", Locale("id", "ID"))
            val jam = SimpleDateFormat("HH:mm", Locale("id", "ID"))
            info.addView(
                UiKit.tv(
                    this,
                    "${fmt.format(Date(p.mulai))}-${jam.format(Date(p.selesai))}",
                    12.5f, UiKit.MUTED
                ),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 3)
            )
        }
        body.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 14))

        body.addView(UiKit.fieldLabel(this, "Topik Pertemuan"), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20))
        etTopik = UiKit.input(this, "Masukkan topik pertemuan", p?.topik.orEmpty(), InputType.TYPE_CLASS_TEXT)
        body.addView(etTopik, UiKit.params(this, UiKit.MATCH, 80, top = 14))
        etTopik.setTextSize(1, 18f)

        body.addView(UiKit.fieldLabel(this, "File Lampiran", required = false), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        tvFileNama = UiKit.tv(this, "", 13f, UiKit.MUTED)
        body.addView(tvFileNama, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
        refreshFileLabel()

        tvUploadFile = UiKit.tv(this, "Tap untuk upload file", 14f, UiKit.MUTED)
        tvUploadFile.setOnClickListener { pilihFile.launch(arrayOf("*/*")) }
        body.addView(tvUploadFile, UiKit.params(this, UiKit.MATCH, 80, top = 16))

        tvPresensi = UiKit.tv(this, "", 13f, UiKit.NAVY, true)
        refreshPresensi()
        body.addView(UiKit.infoBox(this, "Status presensi mengikuti Presensi Manual."), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        body.addView(tvPresensi, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        val btnSimpan = UiKit.primaryButton(this, "Simpan") { simpan() }
        body.addView(btnSimpan, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 32))
        btnSimpan.setTextSize(1, 15f)

        setContentView(root)
        root.addView(scroll, UiKit.scrollParams())
    }

    private fun refreshFileLabel() {
        if (!::tvFileNama.isInitialized) return
        val nama = pilihanNamaFile.ifBlank { pertemuan?.lampiranNama.orEmpty() }
        tvFileNama.text = if (nama.isBlank()) "Belum ada file lampiran" else "File: $nama"
    }

    private fun refreshPresensi() {
        if (!::tvPresensi.isInitialized) return
        val penuh = PertemuanPresensi.penuh(this, kelasId, ke)
        tvPresensi.text = if (penuh) "Sudah presensi" else "Belum presensi"
    }

    private fun simpan() {
        val topik = etTopik.text.toString().trim()
        lifecycleScope.launch {
            val uri = fileUri
            val namaBaru: String?
            val urlBaru: String?
            if (uri == null) {
                namaBaru = null
                urlBaru = null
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
