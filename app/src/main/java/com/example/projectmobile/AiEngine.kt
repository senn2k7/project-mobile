package com.example.projectmobile

import android.content.Context
import java.util.Locale

/** Konteks belajar yang dipilih: satu kelas, dan (opsional) satu pertemuan di dalamnya. */
data class AiContext(
    val key: String,
    val label: String,
    val classCode: String?,
    val className: String,
    val topic: String,
    val number: Int,
    val meetingTitle: String?,
    val meetingDescription: String,
    val fileName: String
)

/** Lampiran pada pesan pengguna. kind: "foto", "video", "dokumen", atau "file". */
data class AiAttachment(
    val uri: String = "",
    val name: String = "",
    val kind: String = "file",
    val mimeType: String = ""
)

/** Penghasil jawaban asisten. Ganti mesin lewat AiConfig.engine untuk menyambung ke layanan AI sungguhan. */
interface AiEngine {
    fun reply(ctx: Context, c: AiContext, role: String, prompt: String): String

    /** Jawaban untuk pesan berlampiran. Bawaannya mengabaikan lampiran; mesin AI sungguhan meng-override ini. */
    fun reply(ctx: Context, c: AiContext, role: String, prompt: String, attachments: List<AiAttachment>): String =
        reply(ctx, c, role, prompt)
}

object AiConfig {
    /** Mesin yang dipakai layar AI Asisten mandiri. Bawaannya mesin lokal (tanpa internet). */
    @Volatile
    var engine: AiEngine = LocalAiEngine

    fun suggestions(role: String): List<String> =
        if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            listOf(
                "Ringkas perkembangan kelas", "Berikan ide soal kuis",
                "Saran pertemuan berikutnya", "Bantu tulis instruksi tugas"
            )
        } else {
            listOf(
                "Jelaskan materi dengan sederhana", "Buatkan rangkuman",
                "Berikan contoh soal", "Tips belajar dan persiapan ujian",
                "Kamu bisa bantu apa saja?"
            )
        }
}

/** Intent yang dikenal mesin lokal. Murni teks, tidak bergantung Android Context. */
enum class AiIntent {
    SAPAAN, IDENTITAS, BANTUAN, DEFINISI, RANGKUMAN, LATIHAN, TUGAS, NILAI,
    PRESENSI, KODE, TIPS_BELAJAR, PERSIAPAN_UJIAN, MOTIVASI, TERIMA_KASIH,
    KABAR, PROGRES_KELAS, IDE_SOAL, SARAN_PERTEMUAN, INSTRUKSI_TUGAS, LAINNYA
}

/** Klasifikasi intent berbasis kata kunci. Bisa diuji di JVM tanpa Context. */
object AiIntentClassifier {
    private fun has(p: String, vararg keys: String) = keys.any { p.contains(it) }

    fun classify(prompt: String, teacher: Boolean): AiIntent {
        val p = prompt.lowercase(Locale.ROOT).trim()
        if (p.isEmpty()) return AiIntent.LAINNYA
        return when {
            has(p, "terima kasih", "makasih", "thanks") -> AiIntent.TERIMA_KASIH
            has(p, "apa kabar", "bagaimana kabarmu", "kabar baik") -> AiIntent.KABAR
            AiGuardrail.isIdentityPrompt(p) -> AiIntent.IDENTITAS
            teacher && has(p, "perkembangan kelas", "statistik kelas", "ringkas kelas", "progres kelas") -> AiIntent.PROGRES_KELAS
            teacher && has(p, "ide soal", "soal kuis", "buat soal kuis") -> AiIntent.IDE_SOAL
            teacher && has(p, "pertemuan berikutnya", "saran pertemuan", "materi berikutnya") -> AiIntent.SARAN_PERTEMUAN
            teacher && has(p, "instruksi tugas", "tulis instruksi", "contoh instruksi") -> AiIntent.INSTRUKSI_TUGAS
            has(p, "tips belajar", "cara belajar", "metode belajar", "manajemen waktu", "cara fokus", "hafalan") -> AiIntent.TIPS_BELAJAR
            has(p, "ujian", "uts", "uas", "remedial", "try out") -> AiIntent.PERSIAPAN_UJIAN
            has(p, "semangat", "capek", "menyerah", "stres", "malas", "bosan belajar", "susah belajar") -> AiIntent.MOTIVASI
            has(p, "presensi", "absen", "kehadiran") -> AiIntent.PRESENSI
            has(p, "nilai", "skor", "rapor") -> AiIntent.NILAI
            has(p, "tugas", "tenggat", "deadline", "jadwal") -> AiIntent.TUGAS
            has(p, "soal", "latihan", "kuis") -> AiIntent.LATIHAN
            has(p, "kode", "program", "coding", "error", "bug", "debug") -> AiIntent.KODE
            has(p, "apa itu", "pengertian", "definisi", "maksud", "bedanya", "perbedaan",
                "mengapa", "kenapa", "bagaimana", "jelaskan", "contoh", "sederhana", "pahami", "memahami") -> AiIntent.DEFINISI
            has(p, "rangkum", "ringkas", "ringkasan", "rangkuman") -> AiIntent.RANGKUMAN
            AiGuardrail.isGreeting(p) -> AiIntent.SAPAAN
            has(p, "bantuan", "tolong", "bisa apa", "fitur", "cara pakai", "pertanyaan apa") -> AiIntent.BANTUAN
            else -> AiIntent.LAINNYA
        }
    }
}

/**
 * Mesin jawaban lokal (mode demo): menyusun jawaban dari materi, tugas, kuis, dan nilai
 * yang ada di kelas, plus penjelasan umum untuk konsep akademik di luar data kelas.
 */
object LocalAiEngine : AiEngine {

    private fun has(p: String, vararg keys: String) = keys.any { p.contains(it) }

    override fun reply(ctx: Context, c: AiContext, role: String, prompt: String, attachments: List<AiAttachment>): String {
        if (attachments.isEmpty()) return reply(ctx, c, role, prompt)
        val list = attachments.joinToString("\n") { "• ${it.name.ifBlank { "(tanpa nama)" }} (${it.kind})" }
        val note = "Lampiran diterima:\n$list\n\nMode demo belum bisa membaca isi file, jadi aku hanya tahu nama dan jenisnya."
        if (prompt.isBlank()) return note + "\n\nTulis pertanyaanmu tentang lampiran ini, nanti kujawab sebatas data kelasmu."
        return note + "\n\n" + reply(ctx, c, role, prompt)
    }

    private fun sentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+|\\n+")).map { it.trim() }.filter { it.length > 2 }

    private fun codes(ctx: Context, c: AiContext, role: String): List<String> {
        if (c.classCode != null) return listOf(c.classCode)
        return if (role == PilihPeranActivity.ROLE_PENGAJAR) TeacherClassStore.all(ctx).map { it.code }
        else ClassStore.joined(ctx).map { it.code }
    }

    /** Satu materi yang relevan: judul, deskripsi, nama file, dan kelas asalnya. */
    private data class MaterialHit(
        val className: String,
        val classCode: String,
        val number: Int,
        val title: String,
        val description: String,
        val fileName: String,
        val materialId: String
    )

    /**
     * Semua materi milik user, lintas kelas. Dipakai saat konteks belajar tidak dipilih,
     * supaya chatbot tetap bisa menjawab dari data kelas yang ada.
     */
    private fun allMaterials(ctx: Context, c: AiContext, role: String): List<MaterialHit> {
        val out = mutableListOf<MaterialHit>()
        if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            for (code in codes(ctx, c, role)) {
                val name = TeacherClassStore.byCode(ctx, code)?.name ?: code
                for (m in TeacherClassStore.materials(ctx, code)) {
                    out += MaterialHit(name, code, m.meeting, m.title, m.description, m.fileName, m.id)
                }
            }
            return out
        }
        for (code in codes(ctx, c, role)) {
            val info = ClassStore.byCode(ctx, code) ?: continue
            for (m in ClassStore.meetings(ctx, info)) {
                out += MaterialHit(info.name, code, m.number, m.title, m.description, m.fileName, m.materialId)
            }
        }
        return out
    }

    /** Cari materi yang paling cocok dengan topik pertanyaan. */
    private fun findMaterial(materials: List<MaterialHit>, topic: String): MaterialHit? {
        val t = topic.lowercase(Locale.ROOT).trim()
        if (t.length < 2) return null
        val words = t.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }
        return materials.maxByOrNull { m -> score(m, t, words) }?.takeIf { score(it, t, words) > 0 }
    }

    private fun score(m: MaterialHit, t: String, words: List<String>): Int {
        val hay = "${m.title} ${m.description} ${m.fileName}".lowercase(Locale.ROOT)
        var s = 0
        if (hay.contains(t)) s += 10
        for (w in words) if (hay.contains(w)) s += 2
        return s
    }

    override fun reply(ctx: Context, c: AiContext, role: String, prompt: String): String {
        val p = prompt.lowercase(Locale.ROOT).trim()
        if (p.isBlank()) return "Tulis pertanyaanmu dulu, ya. Aku siap bantu soal materi, tugas, kuis, nilai, atau presensi."
        if (!AiGuardrail.isAllowed(p)) return AiGuardrail.rejectionMessage()
        val teacher = role == PilihPeranActivity.ROLE_PENGAJAR
        return when (AiIntentClassifier.classify(p, teacher)) {
            AiIntent.TERIMA_KASIH -> thanks(c, teacher)
            AiIntent.KABAR -> smallTalk(c, teacher)
            AiIntent.IDENTITAS -> identity(c, teacher)
            AiIntent.BANTUAN -> helpMenu(teacher)
            AiIntent.SAPAAN -> greeting(c, teacher)
            AiIntent.PROGRES_KELAS -> classProgress(ctx, c)
            AiIntent.IDE_SOAL -> quizIdeas(c)
            AiIntent.SARAN_PERTEMUAN -> nextMeeting(ctx, c)
            AiIntent.INSTRUKSI_TUGAS -> assignmentText(c)
            AiIntent.TIPS_BELAJAR -> studyTips(c)
            AiIntent.PERSIAPAN_UJIAN -> examPrep(c)
            AiIntent.MOTIVASI -> motivation(c)
            AiIntent.PRESENSI -> attendance(ctx, c, role)
            AiIntent.NILAI -> grades(ctx, c, role)
            AiIntent.TUGAS -> tasks(ctx, c, role)
            AiIntent.LATIHAN -> practice(ctx, c, role)
            AiIntent.KODE -> codeHelp()
            AiIntent.DEFINISI -> definition(ctx, c, role, prompt)
            AiIntent.RANGKUMAN -> summary(ctx, c, role)
            AiIntent.LAINNYA -> fallback(teacher)
        }
    }

    // ------------------------------------------------------------------ Umum

    private fun greeting(c: AiContext, teacher: Boolean): String =
        if (teacher) {
            "Halo! Aku TemanStudi AI, asisten untuk mengelola ${c.className.ifBlank { "kelasmu" }}. " +
                "Aku bisa merangkum perkembangan kelas, memberi ide soal kuis, menyusun saran pertemuan, " +
                "dan membantu instruksi tugas.\n\nCoba ketik \"ringkas perkembangan kelas\" atau \"ide soal kuis\"."
        } else {
            "Halo! Aku TemanStudi AI, teman belajarmu di ${c.meetingTitle ?: c.className.ifBlank { "kelas ini" }}. " +
                "Aku bisa menjelaskan materi, membuat rangkuman, contoh soal, tips belajar, dan info tugas/nilai.\n\n" +
                "Coba tanya \"jelaskan materi ini\" atau \"apa itu ${c.meetingTitle ?: "materi ini"}\"?"
        }

    private fun identity(c: AiContext, teacher: Boolean): String =
        "Aku TemanStudi AI, asisten belajar di aplikasi ini. Aku bekerja offline memakai data kelasmu " +
            "(materi, tugas, kuis, nilai, presensi) dan pengetahuan akademik umum.\n\n" +
            if (teacher) {
                "Untuk pengajar, aku bisa:\n" +
                    "1. Merangkum perkembangan kelas: jumlah peserta, materi, tugas, dan kuis.\n" +
                    "2. Memberi ide soal kuis dan saran pertemuan berikutnya.\n" +
                    "3. Menyusun contoh instruksi tugas.\n\n" +
                    "Aku tidak bisa mengganti peran pengajar atau menilai tanpa datamu. Contoh pertanyaan: \"ringkas perkembangan kelas\"."
            } else {
                "Untuk pelajar, aku bisa:\n" +
                    "1. Menjelaskan materi dengan bahasa sederhana atau merangkum pertemuan.\n" +
                    "2. Membuat contoh soal latihan dan tips persiapan ujian.\n" +
                    "3. Mengingatkan tugas, nilai, dan status presensi.\n\n" +
                    "Aku hanya menjawab topik akademik. Contoh pertanyaan: \"jelaskan ${c.meetingTitle ?: "materi ini"} dengan sederhana\"."
            }

    private fun helpMenu(teacher: Boolean): String =
        "Tentu, ini contoh pertanyaan yang bisa kamu kirim:\n" +
            if (teacher) {
                "• \"Ringkas perkembangan kelas\"\n• \"Berikan ide soal kuis\"\n" +
                    "• \"Saran pertemuan berikutnya\"\n• \"Bantu tulis instruksi tugas\"\n\n" +
                    "Kamu juga bisa langsung bertanya tanpa memilih kelas; aku akan mencari sendiri dari semua kelasmu."
            } else {
                "• \"Jelaskan materi ini dengan sederhana\"\n• \"Buatkan rangkuman pertemuan\"\n" +
                    "• \"Berikan contoh soal\"\n• \"Tips belajar dan persiapan ujian\"\n" +
                    "• \"Apa itu ...?\" untuk konsep umum\n\n" +
                    "Aku hanya menjawab topik akademik, ya."
            }

    private fun thanks(c: AiContext, teacher: Boolean): String =
        "Sama-sama! Senang bisa membantu ${c.className.ifBlank { "belajarmu" }}. " +
            if (teacher) "Kalau perlu, minta ringkasan kelas atau ide soal kuis lagi, ya."
            else "Kalau ada materi yang masih sulit, tanya lagi atau pilih saran di bawah, ya."

    private fun smallTalk(c: AiContext, teacher: Boolean): String =
        "Aku baik, siap membantu ${if (teacher) "mengelola ${c.className.ifBlank { "kelasmu" }}" else "belajarmu"}. " +
            "Ada materi, tugas, atau kuis yang mau kita bahas?"

    private fun studyTips(c: AiContext): String {
        val focus = c.meetingTitle ?: c.className.ifBlank { "materi" }
        return "Tips belajar untuk \"$focus\":\n" +
            "1. Baca ringkasnya dulu (5 menit) sebelum membaca detail — ini memetakan isi materi.\n" +
            "2. Catat dengan kata-katamu sendiri, bukan menyalin. Kalau tidak bisa, berarti belum paham.\n" +
            "3. Buat 3 pertanyaan dari materi, lalu jawab tanpa melihat catatan (active recall).\n" +
            "4. Ulangi besok dan 3 hari lagi (spaced repetition) supaya tidak cepat lupa.\n" +
            "5. Ajarkan ke teman atau jelaskan dengan suara keras — cara paling cepat menemukan bagian yang belum paham.\n\n" +
            "Buka juga tab Kuis untuk menguji pemahamanmu."
    }

    private fun examPrep(c: AiContext): String {
        val focus = c.meetingTitle ?: c.className.ifBlank { "materi" }
        return "Persiapan ujian \"$focus\":\n" +
            "1. Daftar topik dari seluruh pertemuan, lalu beri tanda mana yang sudah dan belum kamu kuasai.\n" +
            "2. Untuk tiap topik, tulis definisi singkat + satu contoh aplikasi.\n" +
            "3. Kerjakan soal latihan tanpa catatan, lalu periksa dan catat kesalahannya.\n" +
            "4. Fokus 80% waktu pada topik yang paling sering salah, bukan yang sudah kamu kuasai.\n" +
            "5. Istirahat cukup dan ulang 15 menit sebelum ujian, bukan begadang.\n\n" +
            "Latihan soal bisa kamu minta dengan mengetik \"berikan contoh soal $focus\"."
    }

    private fun motivation(c: AiContext): String =
        "Wajar kok merasa capek atau susah saat belajar ${c.meetingTitle ?: c.className.ifBlank { "materi" }}. " +
            "Kamu tidak harus langsung paham semua sekaligus.\n\n" +
            "Coba cuma 10 menit: baca satu poin, tulis satu kalimat dengan kata-katamu, lalu berhenti sejenak. " +
            "Progres kecil yang rutin biasanya lebih kuat daripada belajar lama sekali tapi menunda.\n\n" +
            "Kalau mau, aku bisa buatkan rangkuman singkat atau contoh soal supaya lebih mudah mulai."

    /** Konsep dicari dulu di seluruh materi kelas, baru fallback ke penjelasan umum. */
    private fun definition(ctx: Context, c: AiContext, role: String, prompt: String): String {
        val topic = topicOf(prompt) ?: c.meetingTitle ?: c.className.ifBlank { "materi" }

        // 1. Konteks terpilih: pakai deskripsi pertemuan itu kalau Relevant.
        if (c.meetingTitle != null && (topic.contains(c.meetingTitle, true) || c.meetingTitle.contains(topic, true))) {
            val pts = sentences(c.meetingDescription).take(3)
            if (pts.isNotEmpty()) {
                return "Berdasarkan materi kelasmu, \"$topic\" membahas:\n" +
                    pts.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n") +
                    "\n\nCara memahaminya: ubah setiap poin menjadi kalimatmu sendiri, lalu cari satu contoh penerapannya. " +
                    "Kalau masih bingung, tanyakan ke pengajar lewat Diskusi."
            }
        }

        // 2. Tanpa konteks: cari sendiri di seluruh materi yang dimiliki user.
        val materials = allMaterials(ctx, c, role)
        val hit = findMaterial(materials, topic)
        if (hit != null) {
            val pts = sentences(hit.description).take(3)
            val where = if (hit.number > 0) "${hit.className} — Pertemuan ${hit.number}" else hit.className
            if (pts.isNotEmpty()) {
                return "Ketemu di materimu: \"${hit.title}\" ($where).\n\nTopik \"$topic\" dibahas:\n" +
                    pts.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n") +
                    "\n\nCara memahaminya: ubah poin di atas jadi kalimatmu sendiri, lalu cari satu contoh penerapannya." +
                    (if (hit.fileName.isNotBlank()) "\n\nLampiran materi: ${hit.fileName}." else "")
            }
            return "Topik \"$topic\" relate dengan materi \"${hit.title}\" ($where), tapi materinya belum punya deskripsi teks.\n\n" +
                "Yang bisa dilakukan: buka lampiran ${if (hit.fileName.isNotBlank()) hit.fileName else "materi itu"} untuk membaca isinya, " +
                "lalu minta rangkuman setelah dibaca. Aku juga bisa bantu kerangka belajar umumnya soal $topic."
        }

        // 3. Tidak ada di materi: penjelasan umum akademik, tanpa mengarang isi kelas.
        val related = materials
            .filter { m ->
                val hay = "${m.title} ${m.description}".lowercase(Locale.ROOT)
                topic.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.any { hay.contains(it) }
            }
            .take(3)
        val relatedNote = if (related.isEmpty()) "" else
            "\n\nMateri terdekat di kelasmu: " + related.joinToString(", ") { "\"${it.title}\" (${it.className})" } + "."
        return "Penjelasan umum untuk \"$topic\" (di luar data kelasmu):\n" +
            "1. Mulai dari pengertian dasar: $topic adalah konsep yang perlu dipahami lewat definisi, ciri, dan contohnya.\n" +
            "2. Cari hubungannya dengan materi yang sudah kamu pelajari — konsep biasanya lebih mudah diingat kalau dikaitkan.\n" +
            "3. Buat satu contoh konkret dan satu contoh yang bukan termasuk $topic, supaya batas pengertiannya jelas.\n" +
            "4. Uji sendiri: jelaskan $topic dengan kata-katamu tanpa melihat catatan." +
            relatedNote +
            "\n\nCatatan: detail \"$topic\" tidak kutemukan di materi kelas, jadi ini kerangka belajar umum, " +
            "bukan pengganti penjelasan pengajar atau buku teks."
    }

    private fun topicOf(prompt: String): String? {
        val patterns = listOf(
            Regex("(?:apa itu|pengertian|definisi|maksud dari|maksud)\\s+(.+)"),
            Regex("(?:jelaskan|bedanya|perbedaan antara|perbedaan)\\s+(.+)"),
            Regex("(?:mengapa|kenapa|bagaimana)\\s+(.+)")
        )
        for (r in patterns) {
            val m = r.find(prompt.lowercase(Locale.ROOT).trim())
            if (m != null) {
                val raw = m.groupValues[1].trim().trimEnd('?', '!', '.', ',')
                if (raw.length > 2) return raw.take(60)
            }
        }
        return null
    }

    private fun fallback(teacher: Boolean): String =
        "Maaf, aku belum paham pertanyaan itu. Di mode demo aku bisa membantu soal:\n" +
            (if (teacher) {
                "• perkembangan kelas dan statistik tugas/kuis\n• ide soal kuis\n" +
                    "• saran pertemuan berikutnya\n• instruksi tugas\n\nCoba ketik \"bantuan\" untuk contoh pertanyaan."
            } else {
                "• penjelasan dan rangkuman materi\n• konsep umum (\"apa itu ...\")\n" +
                    "• contoh soal, tips belajar, persiapan ujian\n• tugas, nilai, presensi, dan kode\n\n" +
                    "Coba ketik \"bantuan\" untuk contoh pertanyaan."
            })

    // ------------------------------------------------------------------ Pengajar

    private fun classProgress(ctx: Context, c: AiContext): String {
        // Tanpa kelas terpilih: ringkasan agregat semua kelas pengajar.
        val code = c.classCode ?: return allClassesProgress(ctx, c)
        val cls = TeacherClassStore.byCode(ctx, code) ?: return "Kelas tidak ditemukan."
        val materials = TeacherClassStore.materials(ctx, code)
        val tasks = TeacherClassStore.tasks(ctx, code)
        val quizzes = QuizStore.quizzes(ctx, code)
        val subs = tasks.mapNotNull { TaskStore.submission(ctx, it.id) }
        val graded = subs.count { it.score != null }
        val attempts = quizzes.count { QuizStore.attempt(ctx, it.id) != null }
        return "Ringkasan ${cls.name}:\n• Peserta: ${TeacherClassStore.participantCount(ctx, code)} ${if (TeacherClassStore.isUnlimited(cls.capacity)) "(tanpa batas)" else "dari ${cls.capacity}"}\n• Materi: ${materials.size} pertemuan\n• Tugas: ${tasks.size} (${subs.size} terkumpul, $graded sudah dinilai)\n• Kuis: ${quizzes.size} ($attempts sudah dikerjakan)" +
            (if (subs.size > graded) "\n\nAda ${subs.size - graded} pengumpulan yang menunggu penilaian." else "")
    }

    /** Ringkasan lintas semua kelas pengajar — dipakai bila kelas tidak dipilih. */
    private fun allClassesProgress(ctx: Context, c: AiContext): String {
        val all = TeacherClassStore.all(ctx)
        if (all.isEmpty()) return "Belum ada kelas yang kamu kelola."
        val lines = all.map { cls ->
            val code = cls.code
            val mats = TeacherClassStore.materials(ctx, code).size
            val tasks = TeacherClassStore.tasks(ctx, code)
            val subs = tasks.mapNotNull { TaskStore.submission(ctx, it.id) }
            val graded = subs.count { it.score != null }
            val quizzes = QuizStore.quizzes(ctx, code).size
            val attempts = QuizStore.quizzes(ctx, code).count { QuizStore.attempt(ctx, it.id) != null }
            val participants = TeacherClassStore.participantCount(ctx, code)
            val tag = if (TeacherClassStore.isUnlimited(cls.capacity)) "($participants peserta, tanpa batas)" else "($participants/${cls.capacity} peserta)"
            "• ${cls.name} $tag: $mats materi, ${tasks.size} tugas (${subs.size} terkumpul, $graded dinilai), $quizzes kuis ($attempts dikerjakan)"
        }
        val totalTasks = all.sumOf { cls -> TeacherClassStore.tasks(ctx, cls.code).size }
        val totalQuizzes = all.sumOf { cls -> QuizStore.quizzes(ctx, cls.code).size }
        val waiting = all.sumOf { cls ->
            val tasks = TeacherClassStore.tasks(ctx, cls.code)
            val subs = tasks.mapNotNull { TaskStore.submission(ctx, it.id) }
            subs.size - subs.count { it.score != null }
        }
        return "Ringkasan semua kelas yang kamu kelola (${all.size} kelas):\n" + lines.joinToString("\n") +
            "\n\nTotal: $totalTasks tugas dan $totalQuizzes kuis." +
            (if (waiting > 0) "\nAda $waiting pengumpulan menunggu penilaian." else "\nTidak ada pengumpulan yang menunggu penilaian.")
    }

    private fun quizIdeas(c: AiContext): String {
        val t = c.meetingTitle ?: c.className.ifBlank { "materi" }
        return "Ide soal kuis untuk $t:\n1. Pilihan ganda tentang definisi inti $t.\n2. Pilihan ganda berupa studi kasus singkat yang memakai $t.\n3. Soal \"mana yang BUKAN\" untuk menguji pemahaman batas $t.\n4. Soal urutan langkah penerapan $t.\n\nBuat soalnya di Kelola Kelas, tab Kuis."
    }

    private fun nextMeeting(ctx: Context, c: AiContext): String {
        // Tanpa kelas terpilih: pakai kelas yang paling banyak materinya.
        val code = c.classCode ?: run {
            val all = TeacherClassStore.all(ctx)
            if (all.isEmpty()) return "Belum ada kelas yang kamu kelola, jadi belum bisa kusuggesti pertemuan berikutnya."
            val best = all.maxByOrNull { TeacherClassStore.materials(ctx, it.code).size }!!
            val bestMats = TeacherClassStore.materials(ctx, best.code)
            if (bestMats.isEmpty()) {
                return "Kelas \"${best.name}\" belum punya materi. Mulai dengan pengantar: tujuan belajar, istilah dasar, dan satu contoh sederhana."
            }
            return nextMeetingText("${best.name} (${bestMats.size} pertemuan)", bestMats.last().title, bestMats.size)
        }
        val materials = TeacherClassStore.materials(ctx, code)
        if (materials.isEmpty()) return "Kelas ini belum punya materi. Mulai dengan pengantar: tujuan belajar, istilah dasar, dan satu contoh sederhana."
        val cls = TeacherClassStore.byCode(ctx, code)
        return nextMeetingText(cls?.name ?: code, materials.last().title, materials.size)
    }

    private fun nextMeetingText(className: String, lastTitle: String, count: Int): String =
        "Setelah \"$lastTitle\" (pertemuan $count) di $className, pertemuan ${count + 1} bisa berisi:\n" +
            "1. Latihan terapan dari \"$lastTitle\".\n2. Pembahasan kesalahan umum.\n3. Kuis singkat untuk mengukur pemahaman.\n\nTambahkan di Kelola Kelas, tab Materi."

    private fun assignmentText(c: AiContext): String {
        val t = c.meetingTitle ?: c.className.ifBlank { "materi" }
        return "Contoh instruksi tugas untuk $t:\n1. Pelajari materi $t sampai selesai.\n2. Jawab pertanyaan pada lembar tugas dengan kata-katamu sendiri.\n3. Sertakan satu contoh penerapan.\n4. Kumpulkan sebelum tenggat melalui aplikasi.\n\nSalin ke kolom Instruksi saat menambah tugas (satu langkah per baris)."
    }

    // ------------------------------------------------------------------ Pelajar

    private fun explain(c: AiContext): String {
        val title = c.meetingTitle
            ?: return "Pilih pertemuan pada Konteks Belajar di atas dulu, supaya penjelasanku sesuai materi yang kamu maksud."
        val pts = sentences(c.meetingDescription)
        return if (pts.isEmpty()) {
            "Materi \"$title\" belum punya deskripsi dari pengajar, jadi aku baru tahu judulnya.\n\nCoba mulai dari tiga pertanyaan ini:\n1. Apa tujuan mempelajari $title?\n2. Istilah apa yang belum kamu pahami?\n3. Contoh nyatanya seperti apa?\n\nBuka juga lampiran materi atau tanyakan ke pengajar di Diskusi."
        } else {
            "Secara sederhana, \"$title\" membahas: ${pts.take(2).joinToString(" ")}\n\nCara memahaminya: baca ulang poin tersebut, lalu jelaskan dengan kata-katamu sendiri. Kalau bisa menjelaskannya ke teman, berarti kamu sudah paham."
        }
    }

    private fun summary(ctx: Context, c: AiContext, role: String): String {
        val title = c.meetingTitle
        // 1. Pertemuan terpilih: rangkum dari deskripsinya.
        if (title != null) {
            val pts = sentences(c.meetingDescription).take(4)
            return if (pts.isEmpty()) {
                "Materi \"$title\" belum memiliki deskripsi, jadi aku belum bisa merangkum isinya." +
                    (if (c.fileName.isNotBlank()) " Isinya ada di lampiran ${c.fileName}." else "")
            } else {
                "Rangkuman \"$title\":\n" + pts.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n") +
                    "\n\nTips: tutup catatan ini lalu tulis ulang poinnya dengan kata-katamu sendiri."
            }
        }

        // 2. Tanpa pertemuan terpilih: rangkum seluruh kelas, lintas kelas bila perlu.
        val materials = allMaterials(ctx, c, role)
        if (materials.isEmpty()) {
            val cs = codes(ctx, c, role)
            return if (cs.isEmpty()) "Belum ada kelas. Gabung ke kelas dulu supaya bisa kubuatkan rangkuman."
            else "Kelas-kelasmu belum punya pertemuan yang berisi materi. Rangkuman bisa dibuat setelah pengajar menambahkan materi."
        }

        // 3. Sediakan kalimat deskriptif dari deskripsi awal (up to 2 kalimat) per materi.
        val categories = materials.filter { it.description.isNotBlank() }
        if (categories.isEmpty()) {
            val intro = if (c.classCode != null) "Ringkasan kelas \"${c.className}\":" else "Ringkasan semua kelasmu:"
            return intro + "\n" + materials.joinToString("\n") { hit ->
                "• ${hit.title} (${hit.className}${if (hit.number > 0) ", Pertemuan ${hit.number}" else ""})" +
                    (if (hit.fileName.isNotBlank()) " — lampiran ${hit.fileName}" else "")
            } + "\n\nMateri ini belum punya deskripsi teks, jadi baru bisa kurangkum judulnya saja."
        }

        val intro = if (c.classCode != null) "Rangkuman kelas \"${c.className}\":" else "Rangkuman semua kelasmu:"
        val body = categories.take(8).joinToString("\n") { hit ->
            val pts = sentences(hit.description).take(1)
            val where = if (hit.number > 0) "${hit.className}, Pertemuan ${hit.number}" else hit.className
            "• ${hit.title} ($where): ${pts.firstOrNull() ?: hit.description.take(120)}"
        }
        return intro + "\n" + body +
            (if (categories.size > 8) "\n• ...dan ${categories.size - 8} pertemuan lagi." else "") +
            "\n\nIni rangkuman singkat dari deskripsi awal tiap materi. Untuk rinci, pilih satu pertemuan di Konteks Belajar, lalu tanya \"buatkan rangkuman\"."
    }

    private fun practice(ctx: Context, c: AiContext, role: String): String {
        // Soal dari kuis seluruh kelas yang dimiliki user, bukan hanya kelas terpilih.
        val quizzes = codes(ctx, c, role).flatMap { code ->
            QuizStore.quizzes(ctx, code).map { code to it }
        }
        val questions = quizzes.flatMap { (_, q) -> q.questions.map { q.title to it } }.take(3)
        if (questions.isNotEmpty()) {
            return "Latihan dari kuis kelasmu:\n" + questions.mapIndexed { i, (_, q) -> "${i + 1}. ${q.text}" }.joinToString("\n") +
                "\n\nCoba jawab dulu tanpa melihat materi, lalu cek lewat tab Kuis."
        }
        val t = c.meetingTitle ?: c.className.ifBlank { "materi ini" }
        val materials = allMaterials(ctx, c, role)
        val topics = if (materials.isEmpty()) emptyList() else materials.take(5).map { it.title }
        val topicNote = if (topics.isEmpty()) "" else
            "\n\nMateri yang bisa dijadikan latihan: " + topics.joinToString(", ") { "\"$it\"" } + "."
        return "Contoh soal latihan untuk $t:\n1. Jelaskan dengan kata-katamu sendiri apa yang dimaksud dengan $t.\n2. Sebutkan tiga poin terpenting dari $t.\n3. Berikan satu contoh penerapan $t dalam kehidupan sehari-hari." +
            topicNote +
            "\n\nBelum ada kuis di kelasmu, jadi soal di atas hanya contoh umum."
    }

    private fun tasks(ctx: Context, c: AiContext, role: String): String {
        if (role == PilihPeranActivity.ROLE_PENGAJAR) {
            val all = codes(ctx, c, role).flatMap { TeacherClassStore.tasks(ctx, it) }
            if (all.isEmpty()) return "Belum ada tugas yang kamu buat."
            return "Tugas yang kamu buat:\n" + all.take(5).joinToString("\n") { "• ${it.title} (tenggat ${TaskStore.format(it.deadlineMillis)})" }
        }
        val pending = codes(ctx, c, role).flatMap { TaskStore.tasks(ctx, it) }.filter { !TaskStore.isDone(ctx, it) }.sortedBy { it.deadlineMillis }
        if (pending.isEmpty()) return "Tidak ada tugas yang menunggu. Kerja bagus!"
        return "Tugas yang belum kamu kumpulkan:\n" + pending.take(5).joinToString("\n") {
            "• ${it.title} (${it.className}), tenggat ${TaskStore.format(it.deadlineMillis)}"
        } + "\n\nKerjakan dari tenggat terdekat dulu."
    }

    private fun grades(ctx: Context, c: AiContext, role: String): String {
        if (role == PilihPeranActivity.ROLE_PENGAJAR) return "Penilaian dilakukan di menu Tugas dan tab Kuis. Aku bisa meringkas perkembangan kelas, coba ketik \"ringkas perkembangan kelas\"."
        val cs = codes(ctx, c, role)
        val t = cs.flatMap { TaskStore.tasks(ctx, it) }.mapNotNull { TaskStore.submission(ctx, it.id)?.score }
        val q = cs.flatMap { QuizStore.quizzes(ctx, it) }.mapNotNull { QuizStore.attempt(ctx, it.id)?.percent }
        val all = t + q
        if (all.isEmpty()) return "Belum ada nilai tugas atau kuis. Nilai akan muncul setelah pengajar menilai atau kamu menyelesaikan kuis."
        return "Rata-rata nilaimu ${all.average().toInt()}, dari ${t.size} tugas dan ${q.size} kuis yang sudah bernilai. Detailnya ada di tab Nilai pada Detail Kelas."
    }

    private fun attendance(ctx: Context, c: AiContext, role: String): String {
        // Pertemuan terpilih: status presensi untuk pertemuan itu.
        val code = c.classCode
        if (code != null && c.number > 0) {
            val material = TeacherClassStore.materials(ctx, code).getOrNull(c.number - 1)
            if (material != null) {
                val record = AttendanceStore.record(ctx, code, material.id)
                return when {
                    record != null -> "Kamu sudah presensi untuk pertemuan ${c.number} pukul ${AttendanceStore.formatTime(record.at)}."
                    else -> "Presensi pertemuan ${c.number} dicatat manual oleh pengajar. Lihat statusnya di tab Presensi pada materi."
                }
            }
        }

        // Tanpa konteks: rangkum presensi dari seluruh materi yang bisa diakses.
        val mats = allMaterials(ctx, c, role).filter { it.number > 0 }
        if (mats.isEmpty()) return "Belum ada materi dengan jadwal presensi. Buka tab Presensi pada materi untuk melihat statusnya."

        val records = mats.mapNotNull { m -> AttendanceStore.record(ctx, m.classCode, m.materialId)?.let { m to it } }
        if (records.isEmpty()) {
            return "Belum ada presensi tercatat untuk ${mats.size} pertemuan yang kamu ikuti.\n\n" +
                "Presensi diisi manual oleh pengajar. Daftar pertemuan:\n" +
                mats.take(8).joinToString("\n") { "• ${it.title} (${it.className}, Pertemuan ${it.number})" } +
                (if (mats.size > 8) "\n• ...dan ${mats.size - 8} lagi" else "")
        }
        return "Presensimu: ${records.size} dari ${mats.size} pertemuan tercatat.\n\n" +
            records.take(8).joinToString("\n") { (m, r) -> "• ${m.title} (${m.className}) — pukul ${AttendanceStore.formatTime(r.at)}" } +
            (if (records.size > 8) "\n• ...dan ${records.size - 8} lainnya" else "")
    }

    private fun codeHelp(): String =
        "Untuk memahami kode program, coba urutan ini:\n1. Cari bagian masukan (input) dan keluaran (output).\n2. Baca baris demi baris, tulis apa yang terjadi pada tiap variabel.\n3. Jalankan dengan contoh kecil dan cetak nilai di tengah proses.\n4. Kalau ada error, baca pesan pertamanya dan nomor barisnya.\n\nMode demo belum bisa membaca kode yang ditempel, jadi tanyakan potongan kode yang sulit ke pengajar lewat Diskusi."
}
