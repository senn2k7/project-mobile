package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.text.TextUtils
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Halaman "Profil Saya": ringkasan data diri dan tombol Edit Profil. */
class ProfilSayaActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var profileListener: ListenerRegistration? = null

    override fun finish() {
        super.finish()
        if (UiKit.isMandiriScreen(this)) UiKit.profileTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
    }

    override fun onResume() {
        super.onResume()

        renderProfile()

        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid != null) {
            val collection = when {
                role == PilihPeranActivity.ROLE_PENGAJAR && mode == ModePembelajaranActivity.MODE_MANDIRI -> "pengajar_mandiri"
                role == PilihPeranActivity.ROLE_PENGAJAR && mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pengajar_institusi"
                role == PilihPeranActivity.ROLE_PELAJAR && mode == ModePembelajaranActivity.MODE_MANDIRI -> "pelajar_mandiri"
                role == PilihPeranActivity.ROLE_PELAJAR && mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pelajar_institusi"
                else -> null
            }
            if (collection != null) {
                profileListener?.remove()
                profileListener = FirebaseFirestore.getInstance().collection(collection).document(uid)
                    .addSnapshotListener { snapshot, _ ->
                        if (snapshot != null && snapshot.exists()) {
                            applyProfileData(snapshot.data)
                            if (!isFinishing && !isDestroyed) renderProfile()
                        }
                    }
            }
        }
    }

    override fun onPause() {
        profileListener?.remove()
        profileListener = null
        super.onPause()
    }

    private fun applyProfileData(data: Map<String, Any>?) {
        fun readString(vararg names: String): String {
            for (name in names) {
                val value = data?.get(name) as? String
                if (!value.isNullOrBlank()) return value.trim()
            }
            return ""
        }
        ProfileStore.put(this, role, mode, ProfileStore.NAMA, readString("nama").ifBlank { FirebaseAuthManager.currentUser?.displayName.orEmpty() })
        ProfileStore.put(this, role, mode, ProfileStore.EMAIL, readString("email").ifBlank { FirebaseAuthManager.currentUser?.email.orEmpty() })
        ProfileStore.put(this, role, mode, ProfileStore.PHONE, readString("nomor_telepon", "phone"))
        ProfileStore.put(this, role, mode, ProfileStore.NIM, readString("nim"))
        ProfileStore.put(this, role, mode, ProfileStore.PRODI, readString("program_studi", "prodi"))
        ProfileStore.put(this, role, mode, ProfileStore.INSTITUSI, readString("nama_instansi", "instansi"))
        ProfileStore.put(this, role, mode, ProfileStore.JABATAN, readString("jabatan"))
        ProfileStore.put(this, role, mode, ProfileStore.FAKULTAS, readString("fakultas"))
        ProfileStore.put(this, role, mode, ProfileStore.FOTO_PROFIL_URL, readString("foto_profil_url"))
        ProfileStore.put(this, role, mode, ProfileStore.KEAHLIAN, readString("bidang_keahlian"))
        ProfileStore.put(this, role, mode, ProfileStore.PENGALAMAN, readString("pengalaman_mengajar"))
    }

    private fun renderProfile() {
        val teacher = ProfileStore.isTeacher(role)
        setContentView(
            when {
                teacher && mode == ModePembelajaranActivity.MODE_MANDIRI -> buildTeacherMandiri()
                teacher -> buildTeacher()
                else -> buildStudent()
            }
        )
    }

    private fun openEdit() = UiKit.open(this, EditProfilActivity::class.java, role, mode)

    private fun value(field: String) = ProfileStore.get(this, role, mode, field)

    // ---------------------------------------------------------------- Pelajar

    private fun buildStudent(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Profil Saya") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val studentAvatar = UiKit.avatar(this, 96, withCamera = true)
        studentAvatar.setPhotoUrl(value(ProfileStore.FOTO_PROFIL_URL))
        head.addView(studentAvatar.view)
        head.addView(
            UiKit.tv(this, value(ProfileStore.NAMA), 24f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16)
        )
        head.addView(
            UiKit.tv(this, value(ProfileStore.EMAIL), 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        head.addView(
            UiKit.tv(this, ProfileStore.roleLabel(role, mode), 13f, UiKit.PRIMARY),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
        )
        content.addView(head, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        content.addView(
            UiKit.tv(this, "Informasi Pribadi", 18f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 28, bottom = 4)
        )

        for ((label, field) in ProfileStore.fieldsFor(role, mode)) {
            val shown = value(field).ifBlank { "-" }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, px(10), 0, px(10))
                addView(UiKit.tv(this@ProfilSayaActivity, label, 12.5f, UiKit.MUTED))
                addView(
                    UiKit.tv(this@ProfilSayaActivity, shown, 15f, UiKit.NAVY),
                    UiKit.params(this@ProfilSayaActivity, UiKit.WRAP, UiKit.WRAP, top = 4)
                )
                // Menekan "Institusi" membuka detail institusi
                if (field == ProfileStore.INSTITUSI) {
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        UiKit.open(this@ProfilSayaActivity, InformasiInstitusiActivity::class.java, role, mode)
                    }
                }
            }
            content.addView(row)
        }

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.outlineButton(this, "Edit Profil") { openEdit() }))
        return root
    }

    // ---------------------------------------------------------------- Pengajar

    private fun buildTeacher(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Profil Saya") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val headCard = UiKit.card(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(16), px(24), px(16), px(24))
        }
        val teacherAvatar = UiKit.avatar(this, 84, withCamera = true)
        teacherAvatar.setPhotoUrl(value(ProfileStore.FOTO_PROFIL_URL))
        headCard.addView(teacherAvatar.view)
        headCard.addView(
            UiKit.tv(this, value(ProfileStore.NAMA), 20f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14)
        )
        headCard.addView(
            UiKit.tv(this, value(ProfileStore.EMAIL), 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        headCard.addView(
            UiKit.tv(this, "Pengajar", 12f, UiKit.PRIMARY, true).apply {
                background = UiKit.rounded(this@ProfilSayaActivity, UiKit.SOFT, 12)
                setPadding(px(14), px(4), px(14), px(4))
            },
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 10)
        )
        content.addView(headCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4))

        content.addView(
            UiKit.tv(this, "Informasi Pribadi", 18f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 24, bottom = 12)
        )

        val table = UiKit.card(this)
        val fields = ProfileStore.fieldsFor(role, mode)
        fields.forEachIndexed { index, (label, field) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(px(16), px(14), px(16), px(14))
                addView(
                    UiKit.tv(this@ProfilSayaActivity, label, 13f, UiKit.MUTED),
                    UiKit.params(this@ProfilSayaActivity, px(110), UiKit.WRAP)
                )
                addView(
                    UiKit.tv(this@ProfilSayaActivity, value(field).ifBlank { "-" }, 14f, UiKit.NAVY),
                    UiKit.params(this@ProfilSayaActivity, 0, UiKit.WRAP, start = 8, weight = 1f)
                )
            }
            table.addView(row)
            if (index < fields.lastIndex) table.addView(UiKit.divider(this))
        }
        content.addView(table)

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "Edit Profil") { openEdit() }))
        return root
    }

    // ------------------------------------------------------- Pengajar (mandiri)

    private fun openEditFoto() {
        val intent = UiKit.withProfile(Intent(this, EditProfilActivity::class.java), role, mode)
            .putExtra(EditProfilActivity.EXTRA_OPEN_PICKER, true)
        startActivity(intent)
    }

    private fun iconFor(field: String): Int = when (field) {
        ProfileStore.NAMA -> R.drawable.ic_person
        ProfileStore.EMAIL -> R.drawable.ic_email
        ProfileStore.PHONE -> R.drawable.ic_phone
        ProfileStore.KEAHLIAN -> R.drawable.ic_book
        ProfileStore.INSTITUSI -> R.drawable.ic_institution
        else -> R.drawable.ic_briefcase
    }

    private fun buildTeacherMandiri(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Profil Saya") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // ---- Header: foto, nama, peran (tersusun ke bawah, rata tengah)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        // Ketuk foto = lihat besar. Ikon kamera = ganti foto (lewat Edit Profil).
        val photo = UiKit.avatar(this, 112, withCamera = true) { openEditFoto() }
        photo.setPhotoUrl(value(ProfileStore.FOTO_PROFIL_URL))
        photo.view.setOnClickListener { UiKit.showPhotoViewer(this, photo) }
        header.addView(photo.view)
        header.addView(
            UiKit.tv(this, value(ProfileStore.NAMA).ifBlank { "Pengajar" }, 22f, UiKit.NAVY, true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16)
        )
        header.addView(
            UiKit.tv(this, "Pengajar", 13f, UiKit.PRIMARY, true).apply {
                background = UiKit.rounded(this@ProfilSayaActivity, UiKit.SOFT, 14)
                setPadding(px(16), px(5), px(16), px(5))
            },
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8)
        )
        content.addView(header, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        content.addView(UiKit.divider(this), UiKit.params(this, UiKit.MATCH, px(1), top = 24))

        // ---- Informasi Pribadi: label di atas, nilai di bawahnya
        content.addView(
            UiKit.tv(this, "Informasi Pribadi", 18f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20, bottom = 12)
        )
        val table = UiKit.card(this)
        val fields = ProfileStore.fieldsFor(role, mode)
        fields.forEachIndexed { index, (label, field) ->
            val text = value(field)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(16), px(14), px(16), px(14))
            }
            row.addView(UiKit.badge(this, iconFor(field), UiKit.PRIMARY, UiKit.SOFT, 40, 12, 20))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(UiKit.tv(this, label, 12f, UiKit.MUTED))
            col.addView(
                // Data belum diisi tampil "-" berwarna redup.
                UiKit.tv(this, text.ifBlank { "-" }, 15f, if (text.isBlank()) UiKit.MUTED else UiKit.NAVY, true),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2)
            )
            row.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
            table.addView(row)
            if (index < fields.lastIndex) table.addView(UiKit.divider(this))
        }
        content.addView(table, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 16))

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "Edit Profil") { openEdit() }))
        return root
    }
}
