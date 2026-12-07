package com.example.projectmobile

import android.os.Bundle
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.net.Uri
import android.provider.OpenableColumns
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.ByteArrayOutputStream
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

/** Halaman "Edit Profil" untuk pelajar dan pengajar. */
class EditProfilActivity : AppCompatActivity() {

    companion object {
        /** Jika true, pilihan foto langsung dibuka (dipakai ikon kamera di Profil Saya). */
        const val EXTRA_OPEN_PICKER = "extra_open_photo_picker"
    }

    private lateinit var role: String
    private lateinit var mode: String
    private var avatar: UiKit.AvatarHandle? = null

    override fun finish() {
        super.finish()
        if (UiKit.isMandiriScreen(this)) UiKit.profileTransition(this, opening = false)
    }

    // Setiap kolom mengembalikan nilainya lewat fungsi ini.
    private val getters = LinkedHashMap<String, () -> String>()
    private val labels = LinkedHashMap<String, String>()
    private val required = HashSet<String>()
    private val editors = HashMap<String, EditText>()

    private var openPickerOnStart = false

    private var fotoProfilUri: Uri? = null
    private var fotoProfilBytes: ByteArray? = null

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            // Pengajar mandiri: tolak foto bukan JPG/PNG atau lebih dari 2 MB (sesuai teks di layar).
            if (isMandiriTeacher() && !fotoValid(uri)) return@registerForActivityResult
            fotoProfilUri = uri
            fotoProfilBytes = null
            avatar?.setPhoto(uri)
        }
    }

    private val takePhoto = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
            fotoProfilBytes = output.toByteArray()
            fotoProfilUri = null
            avatar?.setPhotoBitmap(bitmap)
        }
    }

    private val prodiOptions = listOf(
        "Teknik Informatika", "Sistem Informasi", "Teknik Elektro", "Teknik Industri",
        "Manajemen", "Akuntansi", "Ilmu Hukum", "Pendidikan Matematika"
    )
    private val institusiOptions = listOf(
        "Universitas Trunojoyo Madura", "Universitas Teknologi Indonesia",
        "Universitas Negeri Surabaya", "Universitas Airlangga", "Institut Teknologi Sepuluh Nopember"
    )
    private val jabatanOptions = listOf("Dosen / Pengajar", "Guru", "Asisten Dosen", "Instruktur")
    private val fakultasOptions = listOf(
        "Fakultas Ilmu Komputer", "Fakultas Teknik", "Fakultas Ekonomi dan Bisnis",
        "Fakultas Hukum", "Fakultas Keguruan dan Ilmu Pendidikan"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        openPickerOnStart = savedInstanceState == null &&
            intent.getBooleanExtra(EXTRA_OPEN_PICKER, false)
        ProfileStore.refresh(this, role, mode) { success ->
            if (isFinishing || isDestroyed) return@refresh

            if (!success) {
                UiKit.toast(this, "Gagal memuat profil dari server. Periksa koneksi internet.")
            }

            setContentView(build())
        }
    }

    private fun value(field: String) = ProfileStore.get(this, role, mode, field)

    private fun isMandiriTeacher() =
        ProfileStore.isTeacher(role) && mode == ModePembelajaranActivity.MODE_MANDIRI

    private fun build(): View {
        if (isMandiriTeacher()) return buildTeacherMandiri()
        val teacher = ProfileStore.isTeacher(role)
        val institusi = mode == ModePembelajaranActivity.MODE_INSTITUSI

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Edit Profil") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // Foto profil
        val photo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val handle = UiKit.avatar(this, 96, withCamera = true) {
            pilihSumberFoto()
        }
        avatar = handle
        handle.setPhotoUrl(value(ProfileStore.FOTO_PROFIL_URL))
        photo.addView(handle.view)
        if (teacher) {
            photo.addView(
                UiKit.tv(this, "Ubah Foto Profil", 14f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 10)
            )
            photo.addView(
                UiKit.tv(this, "Format: JPG, PNG. Maksimal 2 MB.", 12f, UiKit.MUTED),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
            )
        }
        content.addView(photo, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4, bottom = 8))

        // Kolom-kolom sesuai peran dan mode
        addText(content, "Nama Lengkap", ProfileStore.NAMA, true,
            if (teacher) R.drawable.ic_person else null)
        addEmail(content, teacher)

        if (teacher) {
            addText(content, "Nomor Telepon", ProfileStore.PHONE, true, R.drawable.ic_phone,
                InputType.TYPE_CLASS_PHONE)
            if (institusi) {
                addDropdown(content, "Jabatan", ProfileStore.JABATAN, true, jabatanOptions, R.drawable.ic_briefcase)
                addDropdown(content, "Fakultas", ProfileStore.FAKULTAS, true, fakultasOptions, R.drawable.ic_institution)
                addDropdown(content, "Program Studi", ProfileStore.PRODI, true, prodiOptions, R.drawable.ic_book)
                content.addView(UiKit.fieldLabel(this, "Institusi"))
                content.addView(
                    UiKit.readOnlyBox(this, value(ProfileStore.INSTITUSI),
                        startIcon = R.drawable.ic_institution, endIcon = R.drawable.ic_lock)
                )
                content.addView(
                    UiKit.infoBox(this, "Data institusi dikelola administrator."),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }
        } else if (institusi) {
            addText(content, "NIM", ProfileStore.NIM, false, null, InputType.TYPE_CLASS_NUMBER)
            addDropdown(content, "Program Studi", ProfileStore.PRODI, true, prodiOptions)
            addDropdown(content, "Institusi", ProfileStore.INSTITUSI, true, institusiOptions)
        } else {
            addText(content, "Nomor Telepon", ProfileStore.PHONE, false, null, InputType.TYPE_CLASS_PHONE)
        }

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "Simpan Perubahan") { save() }))
        return root
    }

    private fun addText(
        parent: LinearLayout,
        label: String,
        field: String,
        isRequired: Boolean,
        iconRes: Int?,
        type: Int = InputType.TYPE_CLASS_TEXT,
        hint: String = label
    ) {
        parent.addView(UiKit.fieldLabel(this, label, isRequired))
        val et = UiKit.input(this, hint, value(field), type, iconRes)
        parent.addView(et)
        getters[field] = { et.text.toString().trim() }
        labels[field] = label
        editors[field] = et
        if (isRequired) required.add(field)
    }

    private fun addDropdown(
        parent: LinearLayout,
        label: String,
        field: String,
        isRequired: Boolean,
        options: List<String>,
        iconRes: Int? = null
    ) {
        parent.addView(UiKit.fieldLabel(this, label, isRequired))
        val dd = UiKit.dropdown(this, "Pilih ${label.lowercase()}", value(field), options, iconRes)
        parent.addView(dd.view)
        getters[field] = { dd.selected }
        labels[field] = label
        if (isRequired) required.add(field)
    }

    private fun addEmail(parent: LinearLayout, teacher: Boolean) {
        parent.addView(UiKit.fieldLabel(this, "Email", true))
        parent.addView(
            UiKit.readOnlyBox(
                this, value(ProfileStore.EMAIL),
                startIcon = if (teacher) R.drawable.ic_email else null,
                endIcon = if (teacher) R.drawable.ic_check_circle else null,
                endTint = UiKit.PRIMARY
            )
        )
        if (teacher) {
            parent.addView(
                UiKit.infoBox(this, "Email terverifikasi. Hubungi administrator untuk mengubah email institusi."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
            )
        }
    }

    private fun pilihSumberFoto() {
        AlertDialog.Builder(this)
            .setTitle("Pilih Foto Profil")
            .setItems(arrayOf("Pilih dari Galeri", "Ambil Foto dari Kamera")) { _, pilihan ->
                when (pilihan) {
                    0 -> pickImage.launch("image/*")
                    1 -> takePhoto.launch(null)
                }
            }
            .show()
    }

    private var isSaving = false

    private fun save() {
        if (isSaving) return

        // Validasi kolom wajib.
        for (field in required) {
            val v = getters[field]?.invoke().orEmpty()
            if (v.isBlank()) {
                val name = labels[field] ?: field
                val et = editors[field]
                if (et != null) {
                    et.error = "$name harus diisi"
                    et.requestFocus()
                } else {
                    UiKit.toast(this, "$name harus dipilih")
                }
                return
            }
        }

        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            UiKit.toast(this, "Sesi login tidak ditemukan. Silakan login kembali.")
            return
        }

        val collection = when {
            role == PilihPeranActivity.ROLE_PENGAJAR &&
                mode == ModePembelajaranActivity.MODE_MANDIRI -> "pengajar_mandiri"

            role == PilihPeranActivity.ROLE_PENGAJAR &&
                mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pengajar_institusi"

            role == PilihPeranActivity.ROLE_PELAJAR &&
                mode == ModePembelajaranActivity.MODE_MANDIRI -> "pelajar_mandiri"

            role == PilihPeranActivity.ROLE_PELAJAR &&
                mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pelajar_institusi"

            else -> {
                UiKit.toast(this, "Peran atau mode profil tidak valid.")
                return
            }
        }

        val email = ProfileStore.get(this, role, mode, ProfileStore.EMAIL)
            .ifBlank { FirebaseAuthManager.currentUser?.email.orEmpty() }

        val data = HashMap<String, Any>()
        data["nama"] = getters[ProfileStore.NAMA]?.invoke().orEmpty()
        data["email"] = email

        // Terjemahkan key tampilan ke nama field yang digunakan Firestore.
        val firestoreFields = mapOf(
            ProfileStore.PHONE to "nomor_telepon",
            ProfileStore.NIM to "nim",
            ProfileStore.PRODI to "program_studi",
            ProfileStore.INSTITUSI to "nama_instansi",
            ProfileStore.JABATAN to "jabatan",
            ProfileStore.FAKULTAS to "fakultas",
            ProfileStore.KEAHLIAN to "bidang_keahlian",
            ProfileStore.PENGALAMAN to "pengalaman_mengajar"
        )

        for ((field, firestoreField) in firestoreFields) {
            val getter = getters[field] ?: continue
            data[firestoreField] = getter()
        }

        isSaving = true

        val simpanKeFirestore: (String?) -> Unit = { fotoUrl ->
            if (!fotoUrl.isNullOrBlank()) {
                data["foto_profil_url"] = fotoUrl
            }

            FirebaseManager.saveProfileEdits(
                uid = uid,
                collection = collection,
                role = role,
                mode = mode,
                data = data,
                onSuccess = {
                    for ((field, getter) in getters) {
                        ProfileStore.put(this, role, mode, field, getter())
                    }

                    ProfileStore.put(this, role, mode, ProfileStore.EMAIL, email)

                    if (!fotoUrl.isNullOrBlank()) {
                        ProfileStore.put(
                            this,
                            role,
                            mode,
                            ProfileStore.FOTO_PROFIL_URL,
                            fotoUrl
                        )
                    }

                    isSaving = false
                    UiKit.toast(this, "Profil berhasil diperbarui")
                    finish()
                },
                onFailure = { message ->
                    isSaving = false
                    UiKit.toast(this, "Gagal memperbarui profil: $message")
                }
            )
        }

        when {
            fotoProfilUri != null -> {
                CloudinaryUploader.upload(
                    this,
                    fotoProfilUri!!,
                    onSuccess = { url -> simpanKeFirestore(url) },
                    onFailure = { message ->
                        isSaving = false
                        UiKit.toast(this, "Gagal mengunggah foto: $message")
                    }
                )
            }

            fotoProfilBytes != null -> {
                CloudinaryUploader.uploadBytes(
                    fotoProfilBytes!!,
                    "image/jpeg",
                    onSuccess = { url -> simpanKeFirestore(url) },
                    onFailure = { message ->
                        isSaving = false
                        UiKit.toast(this, "Gagal mengunggah foto: $message")
                    }
                )
            }

            else -> simpanKeFirestore(null)
        }
    }

    // ------------------------------------------------------- Pengajar (mandiri)

    private fun buildTeacherMandiri(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Edit Profil") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // Foto profil
        val photo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val handle = UiKit.avatar(this, 96, withCamera = true) { pilihSumberFotoMandiri() }
        avatar = handle
        handle.setPhotoUrl(value(ProfileStore.FOTO_PROFIL_URL))
        // Ketuk foto = lihat ukuran besar. Mengganti foto hanya lewat ikon kamera.
        handle.view.setOnClickListener { UiKit.showPhotoViewer(this, handle) }
        photo.addView(handle.view)
        photo.addView(
            UiKit.tv(this, "Ubah Foto Profil", 14f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 10)
        )
        photo.addView(
            UiKit.tv(this, "Format: JPG, PNG. Maksimal 2 MB.", 12f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        content.addView(photo, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4, bottom = 8))

        addText(content, "Nama Lengkap", ProfileStore.NAMA, true, R.drawable.ic_person)

        content.addView(UiKit.fieldLabel(this, "Email", true))
        content.addView(
            UiKit.readOnlyBox(
                this, value(ProfileStore.EMAIL),
                startIcon = R.drawable.ic_email,
                endIcon = R.drawable.ic_check_circle,
                endTint = UiKit.PRIMARY
            )
        )
        content.addView(
            UiKit.infoBox(this, "Email terhubung dengan akun Anda dan tidak dapat diubah di sini."),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )

        addText(content, "Nomor Telepon (Opsional)", ProfileStore.PHONE, false, R.drawable.ic_phone,
            InputType.TYPE_CLASS_PHONE, hint = "Contoh: 081234567890")
        addText(content, "Bidang Keahlian", ProfileStore.KEAHLIAN, true, R.drawable.ic_book,
            hint = "Contoh: Matematika, Informatika")
        addText(content, "Nama Instansi (Opsional)", ProfileStore.INSTITUSI, false, R.drawable.ic_institution,
            hint = "Nama sekolah, kampus, atau lembaga")
        addText(content, "Pengalaman Mengajar (Opsional)", ProfileStore.PENGALAMAN, false, R.drawable.ic_briefcase,
            hint = "Contoh: 2 tahun atau pemula")

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "Simpan Perubahan") { save() }))

        // Datang dari ikon kamera di Profil Saya: langsung tampilkan pilihan foto (sekali saja).
        if (openPickerOnStart) {
            openPickerOnStart = false
            root.post { if (!isFinishing && !isDestroyed) pilihSumberFotoMandiri() }
        }
        return root
    }

    /** Cek format (JPG/PNG) dan ukuran (maks 2 MB) foto dari galeri. */
    private fun fotoValid(uri: Uri): Boolean {
        val type = contentResolver.getType(uri).orEmpty().lowercase()
        if (type != "image/jpeg" && type != "image/jpg" && type != "image/png") {
            UiKit.toast(this, "Format foto harus JPG atau PNG")
            return false
        }
        var size = -1L
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.SIZE)
                if (i >= 0 && !c.isNull(i)) size = c.getLong(i)
            }
        }
        if (size > 2L * 1024 * 1024) {
            UiKit.toast(this, "Ukuran foto maksimal 2 MB")
            return false
        }
        return true
    }

    /** Lembar pilihan dari bawah (bottom sheet) bertema aplikasi, pengganti kotak dialog hitam. */
    private fun pilihSumberFotoMandiri() {
        val dialog = BottomSheetDialog(this)

        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val r = px(24).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            setPadding(px(20), px(12), px(20), px(24))
        }

        // Garis pegangan
        sheet.addView(
            View(this).apply { background = UiKit.rounded(this@EditProfilActivity, UiKit.BORDER, 2) },
            LinearLayout.LayoutParams(px(40), px(4)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        )
        sheet.addView(
            UiKit.tv(this, "Pilih Foto Profil", 18f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 18)
        )
        sheet.addView(
            UiKit.tv(this, "Format: JPG, PNG. Maksimal 2 MB.", 12.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 8)
        )

        fun option(iconRes: Int, title: String, subtitle: String, onClick: () -> Unit): LinearLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(14), px(12), px(14), px(12))
                background = UiKit.rounded(this@EditProfilActivity, Color.WHITE, 14, UiKit.BORDER)
                foreground = RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#1A1D5EFF")),
                    null,
                    GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = px(14).toFloat()
                    }
                )
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    dialog.dismiss()
                    onClick()
                }
                addView(UiKit.badge(this@EditProfilActivity, iconRes, UiKit.PRIMARY, UiKit.SOFT, 44, 22, 22))
                val col = LinearLayout(this@EditProfilActivity).apply { orientation = LinearLayout.VERTICAL }
                col.addView(UiKit.tv(this@EditProfilActivity, title, 15f, UiKit.NAVY, true))
                col.addView(
                    UiKit.tv(this@EditProfilActivity, subtitle, 12.5f, UiKit.MUTED),
                    UiKit.params(this@EditProfilActivity, UiKit.WRAP, UiKit.WRAP, top = 2)
                )
                addView(col, UiKit.params(this@EditProfilActivity, 0, UiKit.WRAP, start = 14, weight = 1f))
                addView(
                    UiKit.icon(this@EditProfilActivity, R.drawable.ic_chevron_right, 20, UiKit.MUTED),
                    LinearLayout.LayoutParams(px(20), px(20))
                )
            }

        sheet.addView(
            option(R.drawable.ic_image, "Pilih dari Galeri", "Ambil foto yang sudah ada di perangkat") {
                pickImage.launch("image/*")
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        sheet.addView(
            option(R.drawable.ic_camera, "Ambil Foto dari Kamera", "Foto baru langsung dari kamera") {
                takePhoto.launch(null)
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
        )
        sheet.addView(
            UiKit.outlineButton(this, "Batal") { dialog.dismiss() },
            UiKit.params(this, UiKit.MATCH, px(52), top = 20)
        )

        dialog.setContentView(sheet)
        // Latar bawaan sheet dibuat transparan agar sudut atas yang membulat terlihat.
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
        }
        dialog.show()
    }
}
