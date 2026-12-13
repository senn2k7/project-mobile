package com.example.projectmobile

import android.app.Activity
import android.content.Context
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Memuat data Mandiri dari Firestore ke cache saat aplikasi dibuka, sebelum pengguna
 * sampai di dashboard. Dipanggil dari MainActivity (sesi terakhir) dan PilihPeranActivity
 *(peran/mode yang baru dipilih). Idempoten: satu kunci per uid+peran+mode, tidak ada
 * duplikat dan tidak menimpa data yang sedang diunduh.
 */
object MandiriStartupSync {

    private const val RECENT_DONE_MS = 2L * 60 * 1000

    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val lastDone = ConcurrentHashMap<String, Long>()

    /**
     * Mulai sinkron awal Mandiri. Mengembalikan false bila tidak ada yang diunduh
     * (bukan Mandiri, atau sinkron kunci ini masih berjalan/selesai baru saja).
     */
    fun start(
        ctx: Context,
        uid: String,
        role: String,
        mode: String,
        onComplete: (() -> Unit)? = null
    ): Boolean {
        if (mode != ModePembelajaranActivity.MODE_MANDIRI) {
            onComplete?.invoke()
            return false
        }

        val key = "$uid|$role|$mode"
        if (!inFlight.add(key)) return false
        if (System.currentTimeMillis() - (lastDone[key] ?: 0L) < RECENT_DONE_MS) {
            inFlight.remove(key)
            return false
        }

        ProfileStore.refresh(ctx, role, mode) { }

        val activity = ctx as? Activity
        val finished = AtomicBoolean(false)
        fun finish() {
            if (!finished.compareAndSet(false, true)) return
            inFlight.remove(key)
            lastDone[key] = System.currentTimeMillis()
            if (activity == null || (!activity.isFinishing && !activity.isDestroyed)) {
                onComplete?.invoke()
            }
        }

        when (role) {
            PilihPeranActivity.ROLE_PENGAJAR -> {
                FirebaseManager.getTeacherClasses(
                    onSuccess = { classes ->
                        if (activity == null || activity.isFinishing || activity.isDestroyed) {
                            finish()
                            return@getTeacherClasses
                        }
                        TeacherClassStore.replaceWithCloud(ctx, classes)

                        val total = classes.size * 3
                        val done = AtomicInteger(0)
                        fun one() {
                            if (done.incrementAndGet() >= total) finish()
                        }
                        if (total == 0) finish()

                        for (c in classes) {
                            FirebaseManager.getClassTasks(
                                classCode = c.code,
                                onSuccess = { tasks ->
                                    TeacherClassStore.replaceTasksWithCloud(ctx, c.code, tasks)
                                    one()
                                },
                                onFailure = { one() }
                            )
                            FirebaseManager.getClassMaterials(
                                classCode = c.code,
                                onSuccess = { meetings ->
                                    val materials = meetings.map { m ->
                                        TeacherMaterial(
                                            id = if (m.materialId.isNotBlank()) m.materialId else "M${System.currentTimeMillis()}${m.number}",
                                            classCode = c.code,
                                            title = m.title,
                                            description = m.description,
                                            fileName = m.fileName,
                                            createdAt = try {
                                                java.text.SimpleDateFormat("dd MMM yyyy").parse(m.date)?.time
                                                    ?: System.currentTimeMillis()
                                            } catch (_: Exception) {
                                                System.currentTimeMillis()
                                            },
                                            meeting = m.number,
                                            filePath = m.filePath,
                                            mimeType = m.mimeType,
                                            fileSize = m.fileSize
                                        )
                                    }
                                    TeacherClassStore.replaceMaterialsWithCloud(ctx, c.code, materials)
                                    one()
                                },
                                onFailure = { one() }
                            )
                            FirebaseManager.getTeacherQuizzesForClass(
                                classCode = c.code,
                                onSuccess = { quizzes ->
                                    QuizStore.replaceQuizzesWithCloud(ctx, c.code, quizzes)
                                    one()
                                },
                                onFailure = { one() }
                            )
                        }
                    },
                    onFailure = { finish() }
                )
            }

            PilihPeranActivity.ROLE_PELAJAR -> {
                ClassStore.syncJoinedClassesWithMaterials(
                    ctx = ctx,
                    onClassesSynced = { finish() },
                    onComplete = { finish() },
                    onFailure = { finish() }
                )
            }

            else -> finish()
        }

        return true
    }
}