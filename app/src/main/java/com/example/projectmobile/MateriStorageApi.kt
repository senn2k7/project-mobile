package com.example.projectmobile

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object MateriStorageApi {

    private const val FUNCTION_URL =
        "https://imxmlwlrwgoevcruxjrf.supabase.co/functions/v1/materi-storage"

    private const val MAX_FILE_SIZE = 50L * 1024L * 1024L

    data class UploadResult(
        val filePath: String,
        val fileName: String,
        val mimeType: String,
        val fileSize: Long
    ) {
        init {
            require(fileSize >= 0) { "Ukuran file tidak boleh negatif." }
            if (fileSize > 0) {
                require(fileSize in 1..MAX_FILE_SIZE) { "Ukuran file harus antara 1 byte dan 50 MB." }
            }
        }
    }

    data class SaveResult(
        val materialId: String
    )

    private fun connection(
        token: String,
        action: String? = null
    ): HttpURLConnection {
        val conn = URL(FUNCTION_URL).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 30_000
        conn.readTimeout = 60_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/json")
        if (action != null) {
            conn.setRequestProperty("x-action", action)
        }
        return conn
    }

    private fun readResponse(conn: HttpURLConnection): JSONObject {
        val stream = if (conn.responseCode in 200..299) {
            conn.inputStream
        } else {
            conn.errorStream
        }

        val response = stream?.use {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
        }.orEmpty()

        val json = try {
            JSONObject(response)
        } catch (_: Exception) {
            JSONObject()
        }

        if (conn.responseCode !in 200..299 || json.optBoolean("success") != true) {
            throw IllegalStateException(
                json.optString("error").ifBlank {
                    "Permintaan server gagal (${conn.responseCode})."
                }
            )
        }

        return json
    }

    fun upload(
        context: Context,
        uri: Uri,
        token: String,
        classCode: String,
        fileName: String,
        mimeType: String,
        fileSize: Long,
        taskId: String? = null
    ): UploadResult {
        require(token.isNotBlank()) { "Sesi login tidak valid." }
        require(fileSize in 1..MAX_FILE_SIZE) {
            "Ukuran file harus antara 1 byte dan 50 MB."
        }

        val encodedName = URLEncoder.encode(fileName, "UTF-8")
            .replace("+", "%20")

        val conn = connection(token, "upload")
        conn.setRequestProperty("x-class-code", classCode)
        taskId?.let {
            conn.setRequestProperty("x-task-id", it)
        }
        conn.setRequestProperty("x-file-name", encodedName)
        conn.setRequestProperty("Content-Type", mimeType)
        conn.setRequestProperty("Content-Length", fileSize.toString())
        conn.setFixedLengthStreamingMode(fileSize)

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("File tidak dapat dibuka.")

            input.use { source ->
                conn.outputStream.use { output ->
                    source.copyTo(output)
                }
            }

            val json = readResponse(conn)

            return UploadResult(
                filePath = json.getString("filePath"),
                fileName = json.optString("fileName", fileName),
                mimeType = json.optString("contentType", mimeType),
                fileSize = json.optLong("size", fileSize)
            )
        } finally {
            conn.disconnect()
        }
    }

    fun saveMaterial(
        token: String,
        classCode: String,
        meeting: Int,
        title: String,
        description: String,
        upload: UploadResult,
        jadwalKelas: Long = 0L,
        jadwalSelesai: Long = 0L
    ): SaveResult {
        val conn = connection(token)
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")

        val payload = JSONObject().apply {
            put("action", "save-material")
            put("classCode", classCode)
            put("meeting", meeting)
            put("title", title)
            put("description", description)
            put("fileName", upload.fileName)
            put("filePath", upload.filePath)
            put("mimeType", upload.mimeType)
            put("fileSize", upload.fileSize)
            put("jadwalKelas", jadwalKelas)
            put("jadwalSelesai", jadwalSelesai)
        }

        try {
            conn.outputStream.use {
                it.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val json = readResponse(conn)
            return SaveResult(json.getString("materialId"))
        } finally {
            conn.disconnect()
        }
    }

    fun signedUrl(
        token: String,
        classCode: String,
        filePath: String
    ): String {
        val conn = connection(token)
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")

        val payload = JSONObject().apply {
            put("action", "signed-url")
            put("classCode", classCode)
            put("filePath", filePath)
        }

        try {
            conn.outputStream.use {
                it.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            return readResponse(conn).getString("signedURL")
        } finally {
            conn.disconnect()
        }
    }
}
