package com.example.projectmobile.ui.pengajar.institusi

import android.content.Context
import com.example.projectmobile.AttendanceStore
import com.example.projectmobile.RosterStudent
import kotlinx.coroutines.flow.first

/**
 * Jembatan presensi manual (AttendanceStore) ke kartu pertemuan kelas institusi.
 * Kode kelas & pertemuan sama dengan yang dipakai PengajarPresensiManualInstitusiActivity.
 */
object PertemuanPresensi {
    private const val CLASS_PREFIX = "institusi:"
    private const val MEETING_PREFIX = "pertemuan:"

    fun classCode(kelasId: String): String = CLASS_PREFIX + kelasId
    fun meetingCode(ke: Int): String = MEETING_PREFIX + ke

    /** True bila roster tidak kosong dan semua pelajar sudah punya status presensi manual di pertemuan ini. */
    fun penuh(ctx: Context, kelasId: String, ke: Int): Boolean {
        val code = classCode(kelasId)
        val roster = AttendanceStore.roster(ctx, code)
        if (roster.isEmpty()) return false
        val marked = AttendanceStore.manualEntries(ctx, code, meetingCode(ke))
            .filter { it.second.isNotBlank() }
            .map { it.first }
            .toSet()
        return roster.all { it.id in marked }
    }

    /** Isi roster lokal dari sumber yang sama dengan layar Presensi Manual bila masih kosong. */
    suspend fun seedRosterIfEmpty(ctx: Context, kelasId: String) {
        val code = classCode(kelasId)
        if (AttendanceStore.roster(ctx, code).isNotEmpty()) return
        val tugas = PengajarRepositoryProvider.provideTugasRepo()
            .tugasPerKelas(kelasId).first()
            .firstOrNull { it.kelasId == kelasId }
        val providerData = tugas?.let {
            PengajarRepositoryProvider.providePengumpulanRepo().statusPengumpulan(it.id).first()
        }
        val data = if (providerData == null ||
            (providerData.sudahMengumpulkan.isEmpty() && providerData.belumMengumpulkan.isEmpty())
        ) {
            FakePengumpulanRepository().statusPengumpulan(kelasId).first()
        } else providerData
        val students = (data.sudahMengumpulkan.map {
            RosterStudent(it.pelajarId, it.namaPelajar)
        } + data.belumMengumpulkan.map {
            RosterStudent(it.uid, it.nama)
        }).distinctBy { it.id }.filter { it.name.isNotBlank() }
        students.forEach { AttendanceStore.addStudent(ctx, code, it.name) }
    }
}
