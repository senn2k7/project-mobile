package com.example.projectmobile.ui.pengajar.institusi

import android.graphics.Color
import android.content.Context
import androidx.core.content.ContextCompat
import com.example.projectmobile.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileIconMapper {
    data class FileIconInfo(val iconRes: Int, val backgroundColor: Int)

    fun getInfo(context: Context, fileName: String, fileType: String): FileIconInfo {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> FileIconInfo(R.drawable.ic_description, ContextCompat.getColor(context, R.color.inst_status_red)) // Merah
                        "zip", "rar", "tar" -> FileIconInfo(R.drawable.ic_folder, ContextCompat.getColor(context, R.color.inst_orange)) // Oranye
                        "pptx", "ppt" -> FileIconInfo(R.drawable.ic_description, ContextCompat.getColor(context, R.color.inst_orange)) // Oranye
                        "docx", "doc" -> FileIconInfo(R.drawable.ic_description, ContextCompat.getColor(context, R.color.inst_primary)) // Biru
                        "png", "jpg", "jpeg" -> FileIconInfo(R.drawable.ic_camera, ContextCompat.getColor(context, R.color.inst_status_red)) // Merah
                        "kt", "java", "xml" -> FileIconInfo(R.drawable.ic_code, ContextCompat.getColor(context, R.color.inst_primary)) // Biru
                        else -> FileIconInfo(R.drawable.ic_description, ContextCompat.getColor(context, R.color.inst_muted)) // Abu-abu
        }
    }
}

object FormatUkuran {
    fun format(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.getDefault(), "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.getDefault(), "%.1f KB", kb)
            else -> "$bytes B"
        }
    }
}

object FormatTanggal {
    private val localeId = Locale("id", "ID")

    fun formatLengkap(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy, HH.mm", localeId)
        return sdf.format(Date(timestamp))
    }

    fun formatTanpaTahun(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM, HH.mm", localeId)
        return sdf.format(Date(timestamp))
    }

    fun formatTanggalOnly(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM", localeId)
        return sdf.format(Date(timestamp))
    }

    fun formatRelatif(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        val selisih = System.currentTimeMillis() - timestamp
        if (selisih < 0L) return formatTanggalOnly(timestamp)
        val detik = selisih / 1000L
        val menit = detik / 60L
        val jam = menit / 60L
        val hari = jam / 24L
        return when {
            detik < 60L -> "Baru saja"
            menit < 60L -> "$menit menit yang lalu"
            jam < 24L -> "$jam jam yang lalu"
            hari < 7L -> "$hari hari yang lalu"
            else -> formatTanpaTahun(timestamp)
        }
    }
}

object NameUtils {
    fun getInisial(nama: String): String {
        if (nama.isBlank()) return "?"
        val parts = nama.trim().split("\\s+".toRegex())
        return when {
            parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }

    fun getWarnaAvatar(context: Context, nama: String): Int {
        val colors = listOf(
            ContextCompat.getColor(context, R.color.inst_primary),
            ContextCompat.getColor(context, R.color.inst_success),
            ContextCompat.getColor(context, R.color.inst_purple),
            ContextCompat.getColor(context, R.color.inst_orange),
            ContextCompat.getColor(context, R.color.inst_status_red)
        )
        val hash = nama.hashCode()
        val index = Math.abs(hash) % colors.size
        return colors[index]
    }
}

object TaskStatusUtils {
    fun hitungStatus(tenggatTimestamp: Long): String {
        val currentTime = System.currentTimeMillis()
        return if (currentTime > tenggatTimestamp) {
            "Selesai"
        } else {
            "Berlangsung"
        }
    }
}
