package com.example.projectmobile

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Membaca soal dari teks yang ditempel atau dari berkas (.txt, .csv, .docx).
 *
 * Format yang dikenali:
 *   1. Pertanyaan ...
 *   A. pilihan   B. pilihan   C. pilihan   D. pilihan
 *   Jawaban: B
 *   Pembahasan: (opsional)
 * Soal tanpa pilihan tetapi punya "Jawaban: ..." dibaca sebagai isian singkat.
 */
object QuizImport {

    data class Result(val questions: List<QuizQuestion>, val skipped: Int, val missingKey: Int)

    const val SAMPLE = "1. Apa kepanjangan dari BFS?\n" +
        "A. Breadth First Search\n" +
        "B. Binary First Search\n" +
        "C. Best First Search\n" +
        "D. Basic First Search\n" +
        "Jawaban: A\n" +
        "Pembahasan: BFS menelusuri graf per level.\n\n" +
        "2. Ibu kota Indonesia adalah ...\n" +
        "Jawaban: Jakarta"

    private val qStart = Regex("^\\s*(?:soal\\s*)?(\\d{1,3})\\s*[.):]\\s*(\\S.*)$", RegexOption.IGNORE_CASE)
    private val optLine = Regex("^\\s*\\(?([A-Da-d])\\s*[.)]\\s*(\\S.*)$")
    private val ansLine = Regex(
        "^\\s*(?:jawaban(?:\\s+benar)?|kunci(?:\\s+jawaban)?|answer|jwb)\\s*[:=]\\s*(\\S.*)$",
        RegexOption.IGNORE_CASE
    )
    private val expLine = Regex("^\\s*(?:pembahasan|penjelasan|explanation)\\s*[:=]\\s*(\\S.*)$", RegexOption.IGNORE_CASE)
    private val extraOpt = Regex("^\\s*\\(?[E-Ge-g]\\s*[.)]\\s+\\S.*$")
    private val letterOnly = Regex("^\\(?([A-Da-d])[.)]?$")
    private val letterThenText = Regex("^([A-Da-d])[.)]\\s+.*$")

    private class Draft {
        val text = StringBuilder()
        val options = mutableListOf<String>()
        var answer = ""
        val explanation = StringBuilder()
        /** 0 = pertanyaan, 1 = pilihan, 2 = pembahasan, 3 = jawaban */
        var mode = 0
    }

    fun parse(raw: String): Result {
        val lines = raw.replace("\r", "").split("\n")
        val numbered = lines.any { qStart.matches(it) }
        val questions = mutableListOf<QuizQuestion>()
        var skipped = 0
        var missingKey = 0

        fun finish(d: Draft?) {
            if (d == null) return
            val text = d.text.toString().trim()
            if (text.isEmpty()) {
                skipped++
                return
            }
            val opts = d.options.map { it.trim() }.filter { it.isNotEmpty() }
            val expl = d.explanation.toString().trim()
            val answer = d.answer.trim()
            if (opts.size >= 2) {
                val cap = opts.take(4)
                var idx = -1
                if (answer.isNotEmpty()) {
                    val letter = letterOnly.matchEntire(answer)?.groupValues?.get(1)
                        ?: letterThenText.matchEntire(answer)?.groupValues?.get(1)
                    val byLetter = if (letter != null) "ABCD".indexOf(letter.uppercase()) else -1
                    idx = if (byLetter in cap.indices) byLetter else cap.indexOfFirst { it.equals(answer, ignoreCase = true) }
                }
                if (idx < 0) missingKey++
                questions.add(QuizQuestion(text, cap, idx, expl))
            } else if (opts.isEmpty() && answer.isNotEmpty()) {
                val keys = answer.split("|", ";").map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|")
                questions.add(QuizQuestion(text, emptyList(), -1, expl, QuizStore.TYPE_ISIAN, keys))
            } else {
                skipped++
            }
        }

        fun run(chunk: List<String>) {
            var draft: Draft? = null
            for (rawLine in chunk) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                val qm = if (numbered) qStart.matchEntire(line) else null
                if (qm != null) {
                    finish(draft)
                    draft = Draft().also { it.text.append(qm.groupValues[2]) }
                    continue
                }
                if (draft == null) {
                    if (numbered) continue
                    draft = Draft().also { it.text.append(line) }
                    continue
                }
                val d = draft
                val am = ansLine.matchEntire(line)
                val em = expLine.matchEntire(line)
                val om = optLine.matchEntire(line)
                when {
                    d.mode == 1 && am == null && em == null && om == null && extraOpt.matches(line) -> Unit
                    am != null -> {
                        d.answer = am.groupValues[1]
                        d.mode = 3
                    }
                    em != null -> {
                        d.explanation.append(em.groupValues[1])
                        d.mode = 2
                    }
                    om != null && d.mode != 2 -> {
                        d.options.add(om.groupValues[2])
                        d.mode = 1
                    }
                    else -> when (d.mode) {
                        0 -> d.text.append(' ').append(line)
                        1 -> if (d.options.isNotEmpty()) {
                            d.options[d.options.size - 1] = d.options.last() + " " + line
                        }
                        2 -> d.explanation.append(' ').append(line)
                        else -> Unit
                    }
                }
            }
            finish(draft)
        }

        if (numbered) {
            run(lines)
        } else {
            raw.replace("\r", "").split(Regex("\\n\\s*\\n")).forEach { run(it.split("\n")) }
        }
        return Result(questions, skipped, missingKey)
    }

    // ------------------------------------------------------------------ Membaca berkas

    private fun displayName(ctx: Context, uri: Uri): String {
        var name = ""
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { cur ->
                val i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && cur.moveToFirst()) name = cur.getString(i) ?: ""
            }
        } catch (e: Exception) {
            // abaikan
        }
        return name
    }

    /** Mengembalikan teks berkas, atau null bila format tidak didukung / gagal dibaca. */
    fun readText(ctx: Context, uri: Uri): String? {
        val name = displayName(ctx, uri).lowercase()
        val mime = ctx.contentResolver.getType(uri).orEmpty()
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                when {
                    name.endsWith(".docx") || mime.contains("wordprocessingml") -> docxText(input)
                    name.endsWith(".txt") || name.endsWith(".csv") || mime.startsWith("text/") ->
                        input.readBytes().toString(Charsets.UTF_8)
                    else -> null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun docxText(input: InputStream): String? {
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    return xmlToText(zip.readBytes().toString(Charsets.UTF_8))
                }
                entry = zip.nextEntry
            }
        }
        return null
    }

    private val paraRegex = Regex("<w:p[ >].*?</w:p>", RegexOption.DOT_MATCHES_ALL)
    private val tokenRegex = Regex("<w:t[^>]*>(.*?)</w:t>|<w:tab\\s*/>|<w:br\\s*/>", RegexOption.DOT_MATCHES_ALL)

    private fun xmlToText(xml: String): String {
        val sb = StringBuilder()
        for (p in paraRegex.findAll(xml)) {
            for (t in tokenRegex.findAll(p.value)) {
                val v = t.value
                when {
                    v.startsWith("<w:tab") -> sb.append(' ')
                    v.startsWith("<w:br") -> sb.append('\n')
                    else -> sb.append(decode(t.groupValues[1]))
                }
            }
            sb.append('\n')
        }
        return sb.toString()
    }

    private fun decode(s: String): String =
        s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
}
