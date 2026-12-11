package com.example.projectmobile.ui.pengajar.institusi

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class AktivitasPelajarLogicTest {

    @Test
    fun testCasesForAktivitasLogic() {
        val calNow = Calendar.getInstance().apply {
            set(2024, Calendar.JUNE, 10, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calNow.timeInMillis

        val dayInMillis = 86400000L

        // 1. Tugas belum sebelum tenggat (Besok)
        val t1 = AktivitasPelajar(id = "1", jenis = "TUGAS", judul = "T1", tenggat = now + dayInMillis, sudahSelesai = false)
        val p1 = AktivitasPelajarLogic.processItem(t1, now)
        assertEquals(StatusAktivitas.BELUM_DIKERJAKAN, p1.statusItem)
        assertEquals(JenisAktivitas.TUGAS, p1.jenisTampil)
        assertEquals(KategoriRingkasan.BELUM_SELESAI, p1.kategoriRingkasan)

        // 2. Tugas terlambat (Kemarin)
        val t2 = AktivitasPelajar(id = "2", jenis = "TUGAS", judul = "T2", tenggat = now - dayInMillis, sudahSelesai = false)
        val p2 = AktivitasPelajarLogic.processItem(t2, now)
        assertEquals(StatusAktivitas.TERLAMBAT, p2.statusItem)

        // 3. Tugas menunggu penilaian
        val t3 = AktivitasPelajar(id = "3", jenis = "TUGAS", judul = "T3", tenggat = now - dayInMillis, sudahSelesai = true, waktuSelesai = now, nilai = null)
        val p3 = AktivitasPelajarLogic.processItem(t3, now)
        assertEquals(StatusAktivitas.MENUNGGU_PENILAIAN, p3.statusItem)
        assertEquals(KategoriRingkasan.MENUNGGU_PENILAIAN, p3.kategoriRingkasan)

        // 4. Tugas dinilai (menjadi NILAI)
        val t4 = AktivitasPelajar(id = "4", jenis = "TUGAS", judul = "T4", tenggat = now - dayInMillis * 3, sudahSelesai = true, waktuSelesai = now - dayInMillis, nilai = 85)
        val p4 = AktivitasPelajarLogic.processItem(t4, now)
        assertEquals(StatusAktivitas.NILAI, p4.statusItem)
        assertEquals(JenisAktivitas.NILAI, p4.jenisTampil)
        assertEquals(KategoriRingkasan.SELESAI, p4.kategoriRingkasan)

        // 5. Kuis belum
        val k1 = AktivitasPelajar(id = "5", jenis = "KUIS", judul = "K1", tenggat = now + dayInMillis, sudahSelesai = false)
        val pk1 = AktivitasPelajarLogic.processItem(k1, now)
        assertEquals(StatusAktivitas.BELUM_DIKERJAKAN, pk1.statusItem)
        assertEquals(JenisAktivitas.KUIS, pk1.jenisTampil)

        // 6. Kuis terlambat
        val k2 = AktivitasPelajar(id = "6", jenis = "KUIS", judul = "K2", tenggat = now - dayInMillis, sudahSelesai = false)
        val pk2 = AktivitasPelajarLogic.processItem(k2, now)
        assertEquals(StatusAktivitas.TERLAMBAT, pk2.statusItem)

        // 7. Kuis selesai
        val k3 = AktivitasPelajar(id = "7", jenis = "KUIS", judul = "K3", tenggat = now - dayInMillis, sudahSelesai = true, waktuSelesai = now, nilai = 90)
        val pk3 = AktivitasPelajarLogic.processItem(k3, now)
        assertEquals(StatusAktivitas.SELESAI, pk3.statusItem)
        assertEquals(JenisAktivitas.KUIS, pk3.jenisTampil)

        // 8. Materi belum
        val m1 = AktivitasPelajar(id = "8", jenis = "MATERI", judul = "M1", tenggat = 0L, sudahSelesai = false)
        val pm1 = AktivitasPelajarLogic.processItem(m1, now)
        assertEquals(StatusAktivitas.BELUM_DIPELAJARI, pm1.statusItem)
        assertEquals(JenisAktivitas.MATERI, pm1.jenisTampil)

        // 9. Materi sudah
        val m2 = AktivitasPelajar(id = "9", jenis = "MATERI", judul = "M2", tenggat = 0L, sudahSelesai = true, waktuSelesai = now)
        val pm2 = AktivitasPelajarLogic.processItem(m2, now)
        assertEquals(StatusAktivitas.SUDAH_DIPELAJARI, pm2.statusItem)

        // 10. Waktu 0 (TANPA_TANGGAL)
        val z1 = AktivitasPelajar(id = "10", jenis = "TUGAS", judul = "Z1", tenggat = 0L, sudahSelesai = false)
        val pz1 = AktivitasPelajarLogic.processItem(z1, now)
        assertEquals(StatusAktivitas.BELUM_DIKERJAKAN, pz1.statusItem)

        // 11. Batas tengah malam (23:59 dan 00:01 pada hari sama)
        val calNight = Calendar.getInstance().apply {
            set(2024, Calendar.JUNE, 10, 23, 59, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calEarly = Calendar.getInstance().apply {
            set(2024, Calendar.JUNE, 10, 0, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val pNight = AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "11", jenis = "TUGAS", judul = "Night", tenggat = calNight.timeInMillis), now)
        val pEarly = AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "12", jenis = "TUGAS", judul = "Early", tenggat = calEarly.timeInMillis), now)
        val grouped = AktivitasPelajarLogic.groupItems(listOf(pNight, pEarly), now)
        assertEquals(1, grouped.size)

        // 12. Kasus tahun rollover (now = 31 Des 2026 12:00, item = 1 Jan 2027 08:00 -> BESOK)
        val calNewYearEve = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 31, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nyNow = calNewYearEve.timeInMillis
        val calNewYearDay = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nyItem = AktivitasPelajar(id = "13", jenis = "TUGAS", judul = "NY", tenggat = calNewYearDay.timeInMillis)
        val pNy = AktivitasPelajarLogic.processItem(nyItem, nyNow)
        val nyGroups = AktivitasPelajarLogic.groupItems(listOf(pNy), nyNow)
        assertEquals(TipeGrup.BESOK, nyGroups[0].tipeGrup)

        // 13. Kasus tahun rollover terbalik (now = 1 Jan 2027 00:30, item = 31 Des 2026 23:50 -> KEMARIN)
        val calNewYearMorning = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 0, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nyMorningNow = calNewYearMorning.timeInMillis
        val calPrevNight = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 31, 23, 50, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val prevItem = AktivitasPelajar(id = "14", jenis = "TUGAS", judul = "Prev", tenggat = calPrevNight.timeInMillis)
        val pPrev = AktivitasPelajarLogic.processItem(prevItem, nyMorningNow)
        val prevGroups = AktivitasPelajarLogic.groupItems(listOf(pPrev), nyMorningNow)
        assertEquals(TipeGrup.KEMARIN, prevGroups[0].tipeGrup)

        // 14. Urutan campuran: +4 hari, +1 hari (BESOK), hari ini, -1 hari (KEMARIN), -5 hari, tanpa tanggal
        val itemsMixed = listOf(
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m1", jenis = "TUGAS", judul = "Minus5", tenggat = now - dayInMillis * 5), now),
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m2", jenis = "TUGAS", judul = "Plus4", tenggat = now + dayInMillis * 4), now),
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m3", jenis = "TUGAS", judul = "NoDate", tenggat = 0L), now),
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m4", jenis = "TUGAS", judul = "Today", tenggat = now), now),
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m5", jenis = "TUGAS", judul = "Tomorrow", tenggat = now + dayInMillis), now),
            AktivitasPelajarLogic.processItem(AktivitasPelajar(id = "m6", jenis = "TUGAS", judul = "Yesterday", tenggat = now - dayInMillis), now)
        )
        val mixedGroups = AktivitasPelajarLogic.groupItems(itemsMixed, now)
        assertEquals(TipeGrup.TANGGAL, mixedGroups[0].tipeGrup)
        assertEquals(TipeGrup.BESOK, mixedGroups[1].tipeGrup)
        assertEquals(TipeGrup.HARI_INI, mixedGroups[2].tipeGrup)
        assertEquals(TipeGrup.KEMARIN, mixedGroups[3].tipeGrup)
        assertEquals(TipeGrup.TANGGAL, mixedGroups[4].tipeGrup)
        assertEquals(TipeGrup.TANPA_TANGGAL, mixedGroups[5].tipeGrup)
    }
}
