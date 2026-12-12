package com.example.projectmobile

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Form tambah (atau edit) materi dan tugas untuk kelas mandiri milik pengajar. */
class TambahKontenActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var code = ""
    private var isTask = false
    private var editing: TeacherTask? = null

    private lateinit var etTitle: EditText
    private lateinit var etBody: EditText
    private var tvFile: TextView? = null
    private var tvDate: TextView? = null
    private var tvTime: TextView? = null
    private var tvJadwal: TextView? = null // Field jadwal
    private var fileName = ""
    private var selectedUri: Uri? = null
    private var selectedFileSize = 0L
    private var selectedMimeType = ""
    private var isUploading = false
    private var deadline = 0L
    private var materialJadwal = 0L
    private var materialJadwalSelesai = 0L
    private var tvJadwalSelesai: TextView? = null
    private var editingMaterial: TeacherMaterial? = null
    private var meeting = 0

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val size = querySize(uri)
            if (size <= 0L || size > 50L * 1024L * 1024L) {
                UiKit.toast(this, "Ukuran file tidak valid atau melebihi 50 MB.")
                return@registerForActivityResult
            }

            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Beberapa penyedia dokumen tidak mendukung izin persisten.
            }

            selectedUri = uri
            selectedFileSize = size
            selectedMimeType =
                contentResolver.getType(uri) ?: "application/octet-stream"
            fileName = queryName(uri)
            tvFile?.text = fileName
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        code = intent.getStringExtra(EXTRA_CODE) ?: ""
        isTask = intent.getStringExtra(EXTRA_TYPE) == TYPE_TUGAS
        if (TeacherClassStore.byCode(this, code) == null) {
            finish()
            return
        }
        val taskId = intent.getStringExtra(EXTRA_TASK_ID)
        if (taskId != null) {
            val found = TeacherClassStore.tasks(this, code).firstOrNull { it.id == taskId }
            if (found == null) {
                finish()
                return
            }
            editing = found
            isTask = true
        }
        val materialId = intent.getStringExtra(EXTRA_MATERIAL_ID)
        if (materialId != null && !isTask) {
            val found = TeacherClassStore.materials(this, code).firstOrNull { it.id == materialId }
            if (found == null) {
                finish()
                return
            }
            editingMaterial = found
            meeting = found.meeting
            fileName = found.fileName
            materialJadwal = found.jadwalKelas
        // Data lama bisa punya selesai == mulai; buang supaya tidak ikut tersimpan lagi.
        materialJadwalSelesai =
            if (found.jadwalSelesai > 0L && found.jadwalSelesai > found.jadwalKelas) found.jadwalSelesai else 0L
        }
        resetDeadline()
        val old = editing
        if (old != null) {
            deadline = old.deadlineMillis
            meeting = old.meeting
            fileName = old.attachmentName
        }
        setContentView(build())
    }

    private fun resetDeadline() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 7)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        deadline = cal.timeInMillis
    }

    private fun queryName(uri: Uri): String {
        var name = "Lampiran"
        try {
            contentResolver.query(uri, null, null, null, null)?.use { cur ->
                val i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && cur.moveToFirst()) name = cur.getString(i) ?: name
            }
        } catch (e: Exception) {
            // pakai nama bawaan
        }
        return name
    }

    private fun querySize(uri: Uri): Long {
        return try {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                    cursor.getLong(index)
                } else {
                    0L
                }
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun formatDateOnly(millis: Long): String =
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(millis))

    private fun formatTimeOnly(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(millis))

    private fun formatJadwal(millis: Long): String {
        if (millis <= 0L) return ""
        val day = SimpleDateFormat("EEEE", Locale("id", "ID")).format(Date(millis))
        return "$day, ${formatDateOnly(millis)}, ${formatTimeOnly(millis)}"
    }

    private fun pickerBox(iconRes: Int, text: String, onClick: () -> Unit): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@TambahKontenActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(16), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        box.addView(UiKit.icon(this, iconRes, 22, UiKit.MUTED), LinearLayout.LayoutParams(px(22), px(22)))
        val tv = UiKit.tv(this, text, 15f, UiKit.NAVY)
        box.addView(tv, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        return Pair(box, tv)
    }

    /** Deretan pilihan (chip) yang tampil langsung di form, tanpa pop-up. */
    private fun chipGroup(labels: List<String>, selected: Int, onSelect: (Int) -> Unit): View {
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun paint(sel: Int) {
            row.removeAllViews()
            labels.forEachIndexed { i, label ->
                val on = i == sel
                val chip = UiKit.tv(this, label, 13f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                    gravity = Gravity.CENTER
                    setPadding(px(16), 0, px(16), 0)
                    background = if (on) UiKit.rounded(this@TambahKontenActivity, UiKit.PRIMARY, 18)
                    else UiKit.rounded(this@TambahKontenActivity, Color.WHITE, 18, UiKit.BORDER)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        onSelect(i)
                        paint(i)
                    }
                }
                row.addView(chip, UiKit.params(this, UiKit.WRAP, px(36), end = 8))
            }
        }
        paint(selected)
        scroll.addView(row)
        return scroll
    }

    private fun build(): View {
        val materials = TeacherClassStore.materials(this, code)
        val screenTitle = when {
            editingMaterial != null -> "Edit Materi"
            editing != null -> "Edit Tugas"
            isTask -> "Tambah Tugas"
            else -> "Tambah Materi"
        }

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, screenTitle) { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val card = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }

        if (!isTask) {
            card.addView(UiKit.fieldLabel(this, "Pertemuan ke-"))
            card.addView(
                UiKit.readOnlyBox(
                    this,
                    "Pertemuan ${editingMaterial?.meeting?.takeIf { it > 0 } ?: (materials.size + 1)}",
                    R.drawable.ic_book
                )
            )
            card.addView(
                UiKit.tv(this, "Nomor pertemuan mengikuti urutan materi di kelas.", 11.5f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
            )
            card.addView(UiKit.fieldLabel(this, "Jadwal Pertemuan (opsional)"))
            val (jadwalBox, jTv) = pickerBox(R.drawable.ic_calendar, "Pilih jadwal...") { pickJadwal() }
            tvJadwal = jTv
            if (editingMaterial != null && editingMaterial!!.jadwalKelas > 0) {
                jTv.text = TeacherClassStore.formatJadwal(editingMaterial!!.jadwalKelas)
            }
            card.addView(jadwalBox, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))
            card.addView(UiKit.fieldLabel(this, "Waktu Selesai Pelajaran (opsional)"))
            val (selesaiBox, sTv) = pickerBox(R.drawable.ic_calendar_clock, "Pilih waktu selesai...") { pickJadwalSelesai() }
            tvJadwalSelesai = sTv
            if (editingMaterial != null && editingMaterial!!.jadwalSelesai > 0) {
                sTv.text = TeacherClassStore.formatJadwal(editingMaterial!!.jadwalSelesai)
            }
            card.addView(selesaiBox, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))
        }

        card.addView(UiKit.fieldLabel(this, if (isTask) "Judul Tugas" else "Judul Materi", true))
        etTitle = UiKit.input(
            this,
            if (isTask) "Contoh: Membuat UI Login Android" else "Contoh: Pengenalan Android Studio",
            editing?.title ?: editingMaterial?.title ?: "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            R.drawable.ic_description
        )
        card.addView(etTitle)

        card.addView(UiKit.fieldLabel(this, if (isTask) "Instruksi Tugas" else "Deskripsi Materi"))
        etBody = EditText(this).apply {
            hint = if (isTask) "Tuliskan instruksi pengerjaan (satu langkah per baris)" else "Tuliskan ringkasan materi"
            setText(editing?.instructions ?: editingMaterial?.description ?: "")
            textSize = 15f
            setTextColor(UiKit.NAVY)
            setHintTextColor(Color.parseColor("#9AABC4"))
            background = UiKit.rounded(this@TambahKontenActivity, Color.WHITE, 12, UiKit.BORDER)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 4
            maxLines = 8
            gravity = Gravity.TOP
            setPadding(px(16), px(12), px(16), px(12))
        }
        card.addView(etBody, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        if (isTask) {
            card.addView(UiKit.fieldLabel(this, "Pertemuan Terkait (opsional)"))
            val labels = listOf("Umum") + materials.indices.map { "Pertemuan ${it + 1}" }
            card.addView(chipGroup(labels, meeting.coerceIn(0, materials.size)) { meeting = it })

            card.addView(UiKit.fieldLabel(this, "Batas Pengumpulan"))
            val dateTime = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val (dateBox, dTv) = pickerBox(R.drawable.ic_calendar, formatDateOnly(deadline)) { pickDate() }
            val (timeBox, tTv) = pickerBox(R.drawable.ic_clock, formatTimeOnly(deadline)) { pickTime() }
            tvDate = dTv
            tvTime = tTv
            dateTime.addView(dateBox, UiKit.params(this, 0, px(52), weight = 3f))
            dateTime.addView(timeBox, UiKit.params(this, 0, px(52), start = 10, weight = 2f))
            card.addView(dateTime, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        }

        card.addView(
            UiKit.fieldLabel(
                this,
                if (isTask) "Lampiran Tugas (opsional)" else "File Materi (opsional)",
                false
            )
        )
        val (fileBox, fTv) = pickerBox(
            R.drawable.ic_upload,
            if (fileName.isBlank()) (if (isTask) "Pilih file lampiran" else "Pilih file materi") else fileName
        ) { picker.launch(arrayOf("*/*")) }
        tvFile = fTv
        card.addView(fileBox, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))

        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        root.addView(scroll, UiKit.scrollParams())

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(UiKit.outlineButton(this, "Batal") { finish() }, UiKit.params(this, 0, px(52), weight = 1f))
        row.addView(
            UiKit.primaryButton(
                this,
                when {
                    editing != null -> "Perbarui Tugas"
                    isTask -> "Simpan Tugas"
                    else -> "Simpan Materi"
                }
            ) { submit() },
            UiKit.params(this, 0, px(52), start = 12, weight = 2f)
        )
        root.addView(UiKit.bottomBar(this, row))
        return root
    }

    private fun refreshDeadline() {
        tvDate?.text = formatDateOnly(deadline)
        tvTime?.text = formatTimeOnly(deadline)
    }

    private fun pickDate() {
        val cal = Calendar.getInstance().apply { timeInMillis = deadline }
        val dialog = DatePickerDialog(
            this,
            { _, y, mo, d ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = deadline
                picked.set(y, mo, d)
                deadline = picked.timeInMillis
                refreshDeadline()
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis() - 1000
        dialog.show()
    }

    private fun pickTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = deadline }
        TimePickerDialog(
            this,
            { _, h, min ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = deadline
                picked.set(Calendar.HOUR_OF_DAY, h)
                picked.set(Calendar.MINUTE, min)
                picked.set(Calendar.SECOND, 0)
                picked.set(Calendar.MILLISECOND, 0)
                deadline = picked.timeInMillis
                refreshDeadline()
            },
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true
        ).show()
    }

    /** Pemilih jadwal pertemuan: tanggal (hari, tanggal, bulan, tahun) lalu jam. */
    private fun pickJadwal() {
        val cal = Calendar.getInstance().apply { timeInMillis = materialJadwal }
        val dialog = DatePickerDialog(
            this,
            { _, y, mo, d ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = materialJadwal
                picked.set(y, mo, d, 0, 0, 0)
                picked.set(Calendar.MILLISECOND, 0)
                materialJadwal = picked.timeInMillis
                pickJadwalTime()
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun pickJadwalTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = materialJadwal }
        TimePickerDialog(
            this,
            { _, h, min ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = materialJadwal
                picked.set(Calendar.HOUR_OF_DAY, h)
                picked.set(Calendar.MINUTE, min)
                picked.set(Calendar.SECOND, 0)
                picked.set(Calendar.MILLISECOND, 0)
                if (picked.timeInMillis <= System.currentTimeMillis()) {
                    UiKit.toast(this, "Jam pelajaran harus di masa depan")
                    return@TimePickerDialog
                }
                materialJadwal = picked.timeInMillis
                tvJadwal?.text = formatJadwal(materialJadwal)
                // Jam mulai baru: kalau waktu selesai sudah tidak valid, buang supaya tidak ikut tersimpan.
                if (materialJadwalSelesai > 0L && materialJadwalSelesai <= materialJadwal) {
                    materialJadwalSelesai = 0L
                    tvJadwalSelesai?.text = "Belum dipilih"
                }
            },
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true
        ).show()
    }

    private fun pickJadwalSelesai() {
        val cal = Calendar.getInstance().apply { timeInMillis = materialJadwalSelesai }
        val dialog = DatePickerDialog(
            this,
            { _, y, mo, d ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = materialJadwalSelesai
                picked.set(y, mo, d, 0, 0, 0)
                picked.set(Calendar.MILLISECOND, 0)
                materialJadwalSelesai = picked.timeInMillis
                pickJadwalSelesaiTime()
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun pickJadwalSelesaiTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = materialJadwalSelesai }
        TimePickerDialog(
            this,
            { _, h, min ->
                val picked = Calendar.getInstance()
                picked.timeInMillis = materialJadwalSelesai
                picked.set(Calendar.HOUR_OF_DAY, h)
                picked.set(Calendar.MINUTE, min)
                picked.set(Calendar.SECOND, 0)
                picked.set(Calendar.MILLISECOND, 0)
                val batas = if (materialJadwal > 0L) materialJadwal else System.currentTimeMillis()
                if (picked.timeInMillis <= batas) {
                    UiKit.toast(this, "Waktu selesai harus setelah jadwal pertemuan")
                    return@TimePickerDialog
                }
                materialJadwalSelesai = picked.timeInMillis
                tvJadwalSelesai?.text = TeacherClassStore.formatJadwal(materialJadwalSelesai)
            },
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true
        ).show()
    }

    private fun submit() {
        etTitle.error = null
        val title = etTitle.text.toString().trim()
        if (title.isEmpty()) {
            etTitle.error = "Judul wajib diisi"
            etTitle.requestFocus()
            return
        }
        val body = etBody.text.toString().trim()
        val cls = TeacherClassStore.byCode(this, code) ?: return

        if (isTask) {
            if (isUploading) return

            val old = editing
            if ((old == null || deadline != old.deadlineMillis) && deadline <= System.currentTimeMillis()) {
                UiKit.toast(this, "Batas pengumpulan harus di waktu yang akan datang")
                return
            }

            val now = System.currentTimeMillis()
            val task = if (old != null) {
                old.copy(
                    title = title,
                    instructions = body,
                    deadlineMillis = deadline,
                    meeting = meeting,
                    attachmentName = fileName
                )
            } else {
                TeacherTask(
                    id = "T$now",
                    classCode = code,
                    title = title,
                    instructions = body,
                    deadlineMillis = deadline,
                    createdAt = now,
                    meeting = meeting,
                    attachmentName = fileName
                )
            }

            isUploading = true
            UiKit.toast(this, if (old != null) "Memperbarui tugas..." else "Menyimpan tugas...")

            FirebaseManager.saveTeacherTask(
                task = task,
                onSuccess = {
                    runOnUiThread {
                        isUploading = false

                        val updatedTasks = TeacherClassStore.tasks(this, code)
                            .filterNot { it.id == task.id } + task

                        TeacherClassStore.replaceTasksWithCloud(
                            this,
                            code,
                            updatedTasks
                        )

                        if (old != null) {
                            UiKit.toast(this, "Tugas berhasil diperbarui")
                            finish()
                        } else {
                            showTaskSuccess(cls, task)
                        }
                    }
                },
                onFailure = { message ->
                    runOnUiThread {
                        isUploading = false
                        UiKit.toast(this, message)
                    }
                }
            )
        } else {
            uploadMaterial(cls, title, body, selectedUri != null)
        }
    }

    private fun uploadMaterial(cls: TeacherClass, title: String, description: String, hasFile: Boolean) {
        if (isUploading) return
        // Saat edit, pertemuan tetap sama (existing.meeting) — jangan dihitung ulang dari size.
        val number = editingMaterial?.meeting?.takeIf { it > 0 }
            ?: (TeacherClassStore.materials(this, code).size + 1)
        val uri = selectedUri
        val size = selectedFileSize
        val mimeType = selectedMimeType
        val name = fileName
        val jadwal = materialJadwal
        val selesai = materialJadwalSelesai
        val now = System.currentTimeMillis()
        if (jadwal > 0L && jadwal <= now && jadwal != (editingMaterial?.jadwalKelas ?: 0L)) {
            UiKit.toast(this, "Jadwal pertemuan harus di masa depan")
            return
        }
        if (jadwal > 0L && selesai > 0L && selesai <= jadwal) {
            UiKit.toast(this, "Waktu selesai pelajaran harus setelah jadwal pertemuan")
            return
        }

        isUploading = true
        UiKit.toast(this, "Menyimpan materi...")
        FirebaseAuthManager.getIdToken(
            onSuccess = { token ->
                Thread {
                    try {
                        val uploaded = if (hasFile && uri != null) {
                            MateriStorageApi.upload(
                                this,
                                uri,
                                token,
                                code,
                                name,
                                mimeType,
                                size
                            )
                        } else {
                            MateriStorageApi.UploadResult("", "", "", 0)
                        }
                        val existing = editingMaterial
                        val material = TeacherMaterial(
                            id = existing?.id ?: MateriStorageApi.saveMaterial(
                                token,
                                code,
                                number,
                                title,
                                description,
                                uploaded,
                                jadwal,
                                selesai
                            ).materialId,
                            classCode = code,
                            title = title,
                            description = description,
                            fileName = uploaded.fileName.ifBlank { existing?.fileName.orEmpty() },
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                            meeting = existing?.meeting?.takeIf { it > 0 } ?: number,
                            filePath = uploaded.filePath.ifBlank { existing?.filePath.orEmpty() },
                            mimeType = uploaded.mimeType.ifBlank { existing?.mimeType.orEmpty() },
                            fileSize = if (uploaded.fileSize > 0L) uploaded.fileSize else existing?.fileSize ?: 0L,
                            jadwalKelas = jadwal,
                            jadwalSelesai = selesai
                        )

                        // Tulis ulang ke Firestore: id dokumen sama (tanpa duplikat),
                        // createdAt asli dipertahankan, jadwal ikut tersimpan.
                        FirebaseManager.saveTeacherMaterial(
                            material = material,
                            onSuccess = {
                                runOnUiThread {
                                    if (existing != null) {
                                        TeacherClassStore.updateMaterial(this, material)
                                    } else {
                                        TeacherClassStore.addMaterial(this, material)
                                    }
                                    isUploading = false
                                    showMaterialSuccess(cls, number, title)
                                }
                            },
                            onFailure = { message ->
                                runOnUiThread {
                                    isUploading = false
                                    UiKit.toast(this, message)
                                }
                            }
                        )
                    } catch (error: Exception) {
                        runOnUiThread {
                            isUploading = false
                            UiKit.toast(
                                this,
                                error.message ?: "Gagal menyimpan materi."
                            )
                        }
                    }
                }.start()
            },
            onFailure = { message ->
                isUploading = false
                UiKit.toast(this, message)
            }
        )
    }

    private fun showMaterialSuccess(cls: TeacherClass, number: Int, title: String) {
        setContentView(
            SuccessScreen.build(
                this,
                "Materi Berhasil Diunggah",
                "Materi disimpan dan sudah tersedia di kelas.",
                listOf(
                    SuccessScreen.Row(R.drawable.ic_book, "Kelas", cls.name),
                    SuccessScreen.Row(R.drawable.ic_calendar, "Pertemuan", "Pertemuan $number"),
                    SuccessScreen.Row(R.drawable.ic_description, "Judul Materi", title),
                    SuccessScreen.Row(R.drawable.ic_attach, "Lampiran", if (fileName.isBlank()) "Tanpa lampiran" else fileName)
                ),
                "Kembali ke Kelas", { finish() },
                "Tambah Materi Lagi", {
                    fileName = ""
                    selectedUri = null
                    selectedFileSize = 0L
                    selectedMimeType = ""
                    setContentView(build())
                }
            )
        )
    }

    private fun showTaskSuccess(cls: TeacherClass, task: TeacherTask) {
        setContentView(
            SuccessScreen.build(
                this,
                "Tugas Berhasil Diunggah",
                "Tugas disimpan dan sudah tersedia di kelas.",
                listOf(
                    SuccessScreen.Row(R.drawable.ic_book, "Kelas", cls.name),
                    SuccessScreen.Row(
                        R.drawable.ic_calendar, "Pertemuan",
                        if (task.meeting > 0) "Pertemuan ${task.meeting}" else "Umum"
                    ),
                    SuccessScreen.Row(R.drawable.ic_assignment_check, "Judul Tugas", task.title),
                    SuccessScreen.Row(R.drawable.ic_clock, "Batas Pengumpulan", TaskStore.format(task.deadlineMillis)),
                    SuccessScreen.Row(R.drawable.ic_attach, "Lampiran", if (task.attachmentName.isBlank()) "Tanpa lampiran" else task.attachmentName)
                ),
                "Lihat Detail", {
                    val next = UiKit.withProfile(Intent(this, PenilaianTugasActivity::class.java), role, mode)
                    next.putExtra(PenilaianTugasActivity.EXTRA_CLASS_CODE, code)
                    next.putExtra(PenilaianTugasActivity.EXTRA_TASK_ID, task.id)
                    startActivity(next)
                    finish()
                },
                "Kembali ke Kelas", { finish() }
            )
        )
    }

    companion object {
        const val EXTRA_CODE = "extra_tambah_konten_code"
        const val EXTRA_TYPE = "extra_tambah_konten_type"
        const val EXTRA_TASK_ID = "extra_tambah_konten_task_id"
        const val TYPE_MATERI = "materi"
        const val TYPE_TUGAS = "tugas"
        const val EXTRA_MATERIAL_ID = "extra_tambah_konten_material_id"
    }
}
