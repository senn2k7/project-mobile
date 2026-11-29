package com.example.projectmobile

import android.app.Activity
import android.content.Intent
import android.net.Uri

/** Membuka lampiran kuis (foto soal tulisan tangan, PDF, dan sebagainya) dengan aplikasi yang ada di perangkat. */
object QuizAttachment {

    fun open(activity: Activity, quiz: Quiz) {
        if (quiz.attachmentUri.isBlank()) return
        try {
            val uri = Uri.parse(quiz.attachmentUri)
            val mime = activity.contentResolver.getType(uri) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(intent)
        } catch (e: Exception) {
            UiKit.toast(activity, "Lampiran tidak dapat dibuka di perangkat ini")
        }
    }
}
