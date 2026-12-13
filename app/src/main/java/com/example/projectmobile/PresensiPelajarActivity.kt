package com.example.projectmobile

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Pelajar melihat status presensi manual untuk satu pertemuan. */
class PresensiPelajarActivity : AppCompatActivity() {

    private var classCode = ""
    private var number = 0

    private var presence: String? = null
    private var presenceAt = 0L
    private var presenceLoaded = false
    private var backgrounded = false
    private var currentNumber = 0
    private var currentMaterialId = ""
    private var meetingMaterials: List<TeacherMaterial> = emptyList()
    private var loadingMeetings = false
    private var meetingsLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        classCode = intent.getStringExtra(EXTRA_CODE) ?: ""
        number = intent.getIntExtra(EXTRA_NUMBER, 0)
    }

    override fun onPause() {
        backgrounded = true
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val info = ClassStore.byCode(this, classCode)
        if (info == null) {
            finish()
            return
        }
        val local = TeacherClassStore.materials(this, classCode)
        if (local.isNotEmpty() && meetingMaterials.isEmpty()) {
            meetingMaterials = local
        } else if (local.isEmpty()) {
            if (!loadingMeetings && !meetingsLoaded) {
                loadingMeetings = true
                FirebaseManager.getClassMaterials(
                    classCode,
                    onSuccess = { meetings ->
                        loadingMeetings = false
                        meetingsLoaded = true
                        meetingMaterials = meetings.map { m ->
                            TeacherMaterial(
                                id = m.materialId,
                                classCode = classCode,
                                title = m.title,
                                description = m.description,
                                fileName = m.fileName,
                                createdAt = 0L,
                                meeting = m.number,
                                filePath = m.filePath,
                                mimeType = m.mimeType,
                                fileSize = m.fileSize
                            )
                        }
                        render()
                    },
                    onFailure = {
                        loadingMeetings = false
                        meetingsLoaded = true
                        render()
                    }
                )
                return
            }
        }
        if (presenceLoaded && !backgrounded) {
            setContentView(build(info, meetingMaterials))
            return
        }
        presenceLoaded = false
        backgrounded = false
        setContentView(build(info, meetingMaterials))
        val picked = resolve(meetingMaterials)
        if (picked == null) return
        val materialId = picked.second.id
        currentMaterialId = materialId
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) return
        FirebaseManager.loadManualPresence(
            classCode,
            materialId,
            onSuccess = { e ->
                presence = e?.status
                presenceAt = e?.markedAt ?: 0L
                presenceLoaded = true
                render()
            },
            onFailure = {
                presence = null
                presenceAt = 0L
                presenceLoaded = true
                render()
            }
        )
    }

    /** Pertemuan yang dipilih, atau bila tidak ditentukan: pertemuan terakhir. */
    private fun resolve(materials: List<TeacherMaterial>): Pair<Int, TeacherMaterial>? {
        if (materials.isEmpty()) return null
        if (number in 1..materials.size) return Pair(number, materials[number - 1])
        val idx = materials.size - 1
        return Pair(idx + 1, materials[idx])
    }

    private fun build(info: ClassInfo, materials: List<TeacherMaterial>): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Presensi Kelas") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val picked = resolve(materials)
        if (picked == null) {
            content.addView(infoCard("Presensi belum tersedia", "Pengajar belum menambahkan pertemuan pada kelas ini."))
            root.addView(scroll, UiKit.scrollParams())
            return root
        }
        val (num, material) = picked
        currentNumber = num
        currentMaterialId = material.id
        val record = AttendanceStore.record(this, classCode, material.id)
        val serverStatus = presence.orEmpty()
        val attendStatus = when {
            serverStatus.isNotEmpty() -> serverStatus
            record != null -> AttendanceStore.HADIR
            else -> ""
        }
        val markedAt = if (serverStatus.isNotEmpty()) presenceAt else record?.at ?: 0L

        // Kelas & pertemuan
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(UiKit.badge(this, info.iconRes, Color.WHITE, UiKit.PRIMARY, 44, 12, 22))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, info.name, 15f, UiKit.NAVY, true))
        col.addView(
            UiKit.tv(this, "Pertemuan $num  •  ${TeacherClassStore.formatDate(System.currentTimeMillis())}", 12f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        head.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        content.addView(head, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8, bottom = 16))

        // Status kehadiran (presensi dicatat manual oleh pengajar)
        val statusText = if (attendStatus.isNotEmpty()) "Sudah Presensi" else "Belum Presensi"
        val statusColor = if (attendStatus.isNotEmpty()) UiKit.SUCCESS else UiKit.MUTED
        val status = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(16), px(16), px(16), px(16))
        }
        status.addView(UiKit.badge(this, R.drawable.ic_assignment_check, Color.WHITE, statusColor, 48, 12, 24))
        val sCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sCol.addView(UiKit.tv(this, "Status Kehadiran", 12.5f, UiKit.MUTED))
        sCol.addView(
            UiKit.tv(this, statusText, 18f, statusColor, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        status.addView(sCol, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        content.addView(status)

        val bottom: View
        if (attendStatus.isNotEmpty()) {
            content.addView(
                infoCard(
                    "Presensi tercatat",
                    "${statusLabel(attendStatus)} • ${AttendanceStore.formatTime(markedAt)}"
                ),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16)
            )
        } else {
            content.addView(
                infoCard("Presensi manual", "Pengajar mencatat kehadiran secara manual di kelas. Status ini diperbarui setelah pengajar selesai mencatat."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16)
            )
        }
        bottom = UiKit.outlineButton(this, "Muat Ulang") { render() }

        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, bottom))
        return root
    }

    private fun infoCard(title: String, text: String): View {
        val card = UiKit.card(this).apply { setPadding(px(16), px(16), px(16), px(16)) }
        card.addView(UiKit.tv(this, title, 15f, UiKit.NAVY, true))
        card.addView(
            UiKit.tv(this, text, 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
        )
        return card
    }

    private fun statusLabel(status: String): String = when (status) {
        AttendanceStore.HADIR -> "Hadir"
        AttendanceStore.IZIN -> "Izin"
        AttendanceStore.SAKIT -> "Sakit"
        else -> "Alpha"
    }

    companion object {
        const val EXTRA_CODE = "extra_presensi_pelajar_code"
        const val EXTRA_NUMBER = "extra_presensi_pelajar_number"
    }
}
