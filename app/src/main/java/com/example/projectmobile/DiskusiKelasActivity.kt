package com.example.projectmobile

import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration
import android.graphics.Color
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QueryDocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot

/** Diskusi kelas mandiri, dipakai pelajar dan pengajar. Pesan sendiri tampil di kanan. */
class DiskusiKelasActivity : AppCompatActivity() {

// Cache nama lengkap per UID agar tidak perlu baca Firestore tiap bubble
private val _namaCache = mutableMapOf<String, String>()
private val _namaLoading = mutableSetOf<String>()
private val db = FirebaseFirestore.getInstance()

private fun getNamaLengkap(uid: String, roleSender: String, onDone: (String) -> Unit) {
val cacheKey = "${uid}_${roleSender}_${mode}"
val cached = _namaCache[cacheKey]
if (!cached.isNullOrBlank()) { onDone(cached); return }
val collection = when {
roleSender == PilihPeranActivity.ROLE_PENGAJAR && mode == ModePembelajaranActivity.MODE_MANDIRI -> "pengajar_mandiri"
roleSender == PilihPeranActivity.ROLE_PENGAJAR && mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pengajar_institusi"
roleSender == PilihPeranActivity.ROLE_PELAJAR && mode == ModePembelajaranActivity.MODE_MANDIRI -> "pelajar_mandiri"
roleSender == PilihPeranActivity.ROLE_PELAJAR && mode == ModePembelajaranActivity.MODE_INSTITUSI -> "pelajar_institusi"
else -> ""
}
if (collection.isNotBlank()) {
db.collection(collection).document(uid).get()
.addOnSuccessListener { psnap ->
val n = psnap.getString("nama").orEmpty().trim()
_namaCache[cacheKey] = n
onDone(n)
}
.addOnFailureListener { _ -> onDone(uid.takeLast(4)) }
} else {
onDone(uid.takeLast(4))
}
}

    private lateinit var role: String
    private lateinit var mode: String
    private var code = ""
    private var className = ""

    private var diskusiListener: ListenerRegistration? = null
    private lateinit var scroll: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var etMessage: EditText
    private lateinit var tvSubtitle: android.widget.TextView
    private lateinit var btnSend: View
    private var accessState: AccessState = AccessState.CHECKING

    private enum class AccessState { CHECKING, ALLOWED, DENIED, UNKNOWN }

    override fun finish() {
        super.finish()
        if (UiKit.isStudentMandiriScreen(this)) UiKit.slideTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = UiKit.roleOf(intent)
        mode = UiKit.modeOf(intent)
        code = intent.getStringExtra(EXTRA_CODE) ?: ""
        className = ClassStore.byCode(this, code)?.name ?: ""
        setContentView(build())
        applyAccessState()
        checkAccess()
    }

    override fun onResume() {
        super.onResume()
        if (accessState == AccessState.ALLOWED) startSync()
    }

    /** Memeriksa keanggotaan kelas secara async agar layar tidak tertutup paksa saat jaringan lambat. */
    private fun checkAccess() {
        val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
        if (uid.isBlank()) { accessState = AccessState.DENIED; applyAccessState(); return }
        if (role == PilihPeranActivity.ROLE_PENGAJAR && TeacherClassStore.byCode(this, code)?.ownerUid == uid) {
            accessState = AccessState.ALLOWED; applyAccessState(); startSync(); return
        }
        FirebaseManager.checkClassDiscussionAccess(uid, code, role == PilihPeranActivity.ROLE_PENGAJAR) { allowed, definitive ->
            if (isFinishing || isDestroyed) return@checkClassDiscussionAccess
            accessState = if (allowed) AccessState.ALLOWED else AccessState.DENIED
            applyAccessState()
            if (allowed) startSync()
            else if (!definitive) {
                Toast.makeText(this, "Tidak dapat memverifikasi akses. Periksa koneksi internet.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyAccessState() {
        val enabled = accessState == AccessState.ALLOWED
        etMessage.isEnabled = enabled
        btnSend.isEnabled = enabled
        tvSubtitle.text = when (accessState) {
            AccessState.ALLOWED -> className
            AccessState.DENIED -> "$className\nAnda bukan anggota kelas ini."
            else -> "$className\nMemeriksa akses..."
        }
        if (accessState == AccessState.DENIED) render()
    }

    override fun onDestroy() {
        diskusiListener?.remove()
        diskusiListener = null
        super.onDestroy()
    }

    /**
     * Kelas mandiri: pesan diambil dari Firestore real-time. Cache lokal tetap dipakai
     * sebagai tampilan cepat dan cadangan saat cloud gagal.
     */
    private fun startSync() {
        if (className.isEmpty()) return
        val uid = FirebaseAuthManager.currentUser?.uid
        if (mode == ModePembelajaranActivity.MODE_MANDIRI && !uid.isNullOrBlank()) {
            render()
            if (diskusiListener != null) return
            diskusiListener = FirebaseManager.listenClassDiskusi(
                classCode = code,
                onUpdate = { messages ->
                    if (isFinishing || isDestroyed) return@listenClassDiskusi
                    DiscussionStore.mergeClassMessages(this, code, messages)
                    render()
                },
                onError = { }
            )
        } else {
            render()
        }
    }

    private fun build(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Diskusi Kelas") { finish() })

        tvSubtitle = UiKit.tv(this, className, 13f, UiKit.MUTED)
        root.addView(tvSubtitle, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 24, end = 24, bottom = 8))

        scroll = ScrollView(this).apply { isFillViewport = true }
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(8), px(16), px(16))
        }
        scroll.addView(list, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        root.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // Kolom pesan
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(px(16), px(10), px(16), px(10))
        }
        etMessage = EditText(this).apply {
            hint = "Tulis pesan..."
            textSize = 15f
            setTextColor(UiKit.NAVY)
            setHintTextColor(Color.parseColor("#9AABC4"))
            background = UiKit.rounded(this@DiskusiKelasActivity, UiKit.SOFT, 24)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 4
            filters = arrayOf(InputFilter.LengthFilter(DiscussionStore.MAX_LENGTH))
            setPadding(px(18), px(12), px(18), px(12))
        }
        bar.addView(etMessage, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        btnSend = UiKit.circleIcon(this, R.drawable.ic_send, Color.WHITE, UiKit.PRIMARY, 48, 22).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { send() }
        }
        bar.addView(btnSend, UiKit.params(this, px(48), px(48), start = 10))
        root.addView(bar, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        return root
    }

    private fun render() {
        val messages = DiscussionStore.messages(this, code)
        if (accessState == AccessState.ALLOWED) {
            tvSubtitle.text = if (messages.isEmpty()) className else "$className  •  ${messages.size} pesan"
        }
        list.removeAllViews()
        if (messages.isEmpty()) {
            if (role == PilihPeranActivity.ROLE_PELAJAR && mode == ModePembelajaranActivity.MODE_MANDIRI) {
                val empty = UiKit.card(this).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(px(24), px(32), px(24), px(32))
                }
                empty.addView(UiKit.badge(this, R.drawable.ic_forum, UiKit.PRIMARY, UiKit.SOFT, 64, 32, 28))
                empty.addView(
                    UiKit.tv(this, "Belum Ada Diskusi", 16f, UiKit.NAVY, true),
                    UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16)
                )
                empty.addView(
                    UiKit.tv(
                        this,
                        "Mulai diskusi kelas dengan menulis pesan di kolom bawah.",
                        13f,
                        UiKit.MUTED
                    ).apply { gravity = Gravity.CENTER },
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
                )
                list.addView(empty, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
            } else {
                list.addView(
                    UiKit.tv(this, "Belum ada pesan. Mulai diskusi dengan menulis pesan di bawah.", 13.5f, UiKit.MUTED)
                        .apply { gravity = Gravity.CENTER },
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 48)
                )
            }
        }
        messages.map { it.senderUid }.filter { it.isNotBlank() }.distinct().forEach { uid ->
        val roleSender = messages.firstOrNull { it.senderUid == uid }?.role ?: role
        if (!_namaCache.containsKey("${uid}_${roleSender}_${mode}") && !_namaLoading.contains(uid)) {
        _namaLoading.add(uid)
        getNamaLengkap(uid, roleSender) { nama ->
        _namaLoading.remove(uid)
        if (nama.isNotBlank() && !isFinishing && !isDestroyed) render()
        }
        }
        }
        for (m in messages) {
        list.addView(bubble(m), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun initials(name: String): String =
        name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

    private fun bubble(m: DiscussionMessage): View {
    val currentUid = FirebaseAuthManager.currentUser?.uid.orEmpty()
    val mine = if (m.senderUid.isNotBlank() && currentUid.isNotBlank()) {
    m.senderUid == currentUid
    } else {
    m.role == role
    }
    val row = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = if (mine) Gravity.END else Gravity.START
    }
    val namaPengirim = m.senderUid.takeIf { it.isNotBlank() }?.let { getNamaLengkapSync(it, m.role) }?.ifBlank { m.sender } ?: m.sender
    if (mine) {
    val box = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = UiKit.rounded(this@DiskusiKelasActivity, UiKit.PRIMARY, 16)
    setPadding(px(14), px(10), px(14), px(8))
    }
    box.addView(UiKit.tv(this, namaPengirim, 11.5f, Color.parseColor("#D6E4FF")))
    box.addView(UiKit.tv(this, m.text, 14.5f, Color.WHITE))
    box.addView(
    UiKit.tv(this, AttendanceStore.formatTime(m.at), 11f, Color.parseColor("#D6E4FF")).apply { gravity = Gravity.END },
    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
    )
    row.addView(box, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 12))
    } else {
    val avatar = UiKit.tv(this, initials(namaPengirim), 12f, UiKit.PRIMARY, true).apply {
    gravity = Gravity.CENTER
    background = UiKit.oval(UiKit.SOFT)
    }
    row.addView(avatar, LinearLayout.LayoutParams(px(36), px(36)))
    val box = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = UiKit.rounded(this@DiskusiKelasActivity, Color.WHITE, 16, UiKit.BORDER)
    setPadding(px(14), px(10), px(14), px(8))
    }
    val who = if (m.role == PilihPeranActivity.ROLE_PENGAJAR) "$namaPengirim  •  Pengajar" else namaPengirim
    box.addView(UiKit.tv(this, who, 12.5f, UiKit.NAVY, true))
    box.addView(UiKit.tv(this, m.text, 14.5f, UiKit.NAVY))
    box.addView(
    UiKit.tv(this, AttendanceStore.formatTime(m.at), 11f, UiKit.MUTED).apply { gravity = Gravity.END },
    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
    )
    row.addView(box, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 8))
    }
    return row
    }

    private fun getNamaLengkapSync(uid: String, roleSender: String): String =
        _namaCache["${uid}_${roleSender}_${mode}"].orEmpty()


    private fun send() {
        if (accessState != AccessState.ALLOWED) {
            Toast.makeText(this, "Anda bukan anggota kelas ini.", Toast.LENGTH_SHORT).show()
            return
        }
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return
        val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
        val name = ProfileStore.get(this, role, mode, ProfileStore.NAMA).ifBlank {
            if (role == PilihPeranActivity.ROLE_PENGAJAR) "Pengajar" else "Pelajar"
        }
        val m = DiscussionStore.send(this, code, role, mode, text, uid, name)
        etMessage.setText("")
        render()
        if (mode == ModePembelajaranActivity.MODE_MANDIRI && uid.isNotBlank()) {
            FirebaseManager.saveClassDiskusiMessage(
                classCode = code,
                messageId = m.id,
                senderUid = uid,
                senderName = name,
                role = role,
                text = text,
                onSuccess = { },
                onFailure = { error ->
                    if (error.contains("permission-denied", true)) {
                        DiscussionStore.removeMessage(this, code, m.id)
                        render()
                        Toast.makeText(this, "Akses ditolak: Anda bukan anggota kelas.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Tersimpan lokal, gagal sinkron: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    companion object {
        const val EXTRA_CODE = "extra_diskusi_kelas_code"
    }
}
