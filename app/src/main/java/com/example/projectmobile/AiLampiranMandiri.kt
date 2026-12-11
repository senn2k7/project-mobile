package com.example.projectmobile

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * Penanganan lampiran AI Asisten mode mandiri: menu popover, pemilih foto/video/dokumen/file,
 * kamera (FileProvider + izin CAMERA). Harus dibuat di onCreate Activity (sebelum STARTED).
 */
class AiLampiranMandiri(
    private val activity: AppCompatActivity,
    private val onPicked: (AiAttachment) -> Unit
) {

    private var pendingKind = "foto"
    private var cameraFile: File? = null

    private val pickMedia = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) deliver(uri, pendingKind)
    }

    private val openDocument = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) deliver(uri, pendingKind)
    }

    private val takePicture = activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = cameraFile
        cameraFile = null
        if (ok && file != null && file.exists() && file.length() > 0L) {
            try {
                val uri = FileProvider.getUriForFile(activity, authority(), file)
                onPicked(AiAttachment(uri.toString(), file.name, "foto", "image/jpeg"))
            } catch (e: Exception) {
                UiKit.toast(activity, "Foto tidak dapat dilampirkan")
            }
        } else {
            file?.delete()
        }
    }

    private val requestCamera = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else UiKit.toast(activity, "Izin kamera ditolak. Aktifkan lewat pengaturan aplikasi untuk memotret.")
    }

    private fun authority(): String = "${activity.packageName}.fileprovider"

    // ------------------------------------------------------------------ Aksi

    fun pickPhoto() {
        pendingKind = "foto"
        launchSafely { pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }

    fun pickVideo() {
        pendingKind = "video"
        launchSafely { pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
    }

    fun pickDocument() {
        pendingKind = "dokumen"
        val types = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "text/plain"
        )
        launchSafely { openDocument.launch(types) }
    }

    fun pickAnyFile() {
        pendingKind = "file"
        launchSafely { openDocument.launch(arrayOf("*/*")) }
    }

    fun takePhoto() {
        if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            UiKit.toast(activity, "Perangkat ini tidak memiliki kamera")
            return
        }
        val granted = ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else launchSafely { requestCamera.launch(Manifest.permission.CAMERA) }
    }

    private fun launchCamera() {
        try {
            val dir = File(activity.cacheDir, "lampiran").apply { mkdirs() }
            val file = File(dir, "foto_${System.currentTimeMillis()}.jpg")
            cameraFile = file
            val uri = FileProvider.getUriForFile(activity, authority(), file)
            takePicture.launch(uri)
        } catch (e: Exception) {
            cameraFile = null
            UiKit.toast(activity, "Kamera tidak dapat dibuka")
        }
    }

    private fun launchSafely(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            UiKit.toast(activity, "Pemilih file tidak tersedia di perangkat ini")
        }
    }

    // ------------------------------------------------------------------ Hasil

    private fun deliver(uri: Uri, kind: String) {
        val mime = try { activity.contentResolver.getType(uri) ?: "" } catch (e: Exception) { "" }
        val resolvedKind = if (kind == "file") kindFromMime(mime) else kind
        onPicked(AiAttachment(uri.toString(), displayName(uri), resolvedKind, mime))
    }

    private fun kindFromMime(mime: String): String = when {
        mime.startsWith("image/") -> "foto"
        mime.startsWith("video/") -> "video"
        mime == "application/pdf" || mime == "text/plain" || mime.contains("msword") ||
            mime.contains("officedocument") || mime.contains("ms-powerpoint") -> "dokumen"
        else -> "file"
    }

    private fun displayName(uri: Uri): String {
        try {
            activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0) {
                        val n = c.getString(i)
                        if (!n.isNullOrBlank()) return n
                    }
                }
            }
        } catch (e: Exception) {
            // pakai nama cadangan di bawah
        }
        return uri.lastPathSegment ?: "lampiran"
    }

    // ------------------------------------------------------------------ Popover

    /** Kartu menu lampiran (awalnya GONE). [onChoose] dipanggil saat satu pilihan diketuk, sebelum aksinya dijalankan. */
    fun buildPopover(onChoose: () -> Unit): LinearLayout {
        val ctx = activity
        val white = ContextCompat.getColor(ctx, R.color.inst_white)
        val border = ContextCompat.getColor(ctx, R.color.inst_border)
        val disabled = ContextCompat.getColor(ctx, R.color.inst_disabled)
        val muted = ContextCompat.getColor(ctx, R.color.inst_muted)
        val navy = ContextCompat.getColor(ctx, R.color.inst_navy)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.rounded(ctx, white, 16, border)
            elevation = ctx.px(4).toFloat()
            setPadding(ctx.px(16), ctx.px(16), ctx.px(16), ctx.px(8))
            visibility = View.GONE
        }

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(option("Foto", R.drawable.ic_image, R.color.inst_primary, R.color.inst_pastel_blue) { onChoose(); pickPhoto() }, UiKit.params(ctx, 0, UiKit.WRAP, weight = 1f))
        row.addView(option("Video", R.drawable.ic_video, R.color.inst_purple, R.color.inst_pastel_purple) { onChoose(); pickVideo() }, UiKit.params(ctx, 0, UiKit.WRAP, weight = 1f))
        row.addView(option("Dokumen", R.drawable.ic_description, R.color.inst_success, R.color.inst_pastel_green) { onChoose(); pickDocument() }, UiKit.params(ctx, 0, UiKit.WRAP, weight = 1f))
        row.addView(option("Ambil Foto", R.drawable.ic_camera, R.color.inst_orange, R.color.inst_pastel_orange) { onChoose(); takePhoto() }, UiKit.params(ctx, 0, UiKit.WRAP, weight = 1f))
        card.addView(row)

        val line = View(ctx).apply { setBackgroundColor(disabled) }
        card.addView(line, UiKit.params(ctx, UiKit.MATCH, ctx.px(1), top = 14, bottom = 4))

        val device = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.px(4), ctx.px(10), ctx.px(4), ctx.px(10))
            isClickable = true
            isFocusable = true
            setOnClickListener { onChoose(); pickAnyFile() }
        }
        device.addView(UiKit.icon(ctx, R.drawable.ic_folder, 22, muted), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
        device.addView(UiKit.tv(ctx, "Pilih dari perangkat", 14f, muted), UiKit.params(ctx, UiKit.WRAP, UiKit.WRAP, start = 12))
        card.addView(device)
        return card
    }

    private fun option(label: String, iconRes: Int, tintRes: Int, bgRes: Int, onClick: () -> Unit): LinearLayout {
        val ctx = activity
        val tint = ContextCompat.getColor(ctx, tintRes)
        val bg = ContextCompat.getColor(ctx, bgRes)
        val navy = ContextCompat.getColor(ctx, R.color.inst_navy)
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = true
            isFocusable = true
            contentDescription = label
            setOnClickListener { onClick() }
            addView(UiKit.circleIcon(ctx, iconRes, tint, bg, 56, 24))
            addView(UiKit.tv(ctx, label, 12f, navy).apply { gravity = Gravity.CENTER }, UiKit.params(ctx, UiKit.WRAP, UiKit.WRAP, top = 6))
        }
    }
}
