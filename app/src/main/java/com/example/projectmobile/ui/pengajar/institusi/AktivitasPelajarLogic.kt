package com.example.projectmobile.ui.pengajar.institusi

import java.util.Calendar

enum class JenisAktivitas {
    TUGAS, KUIS, MATERI, NILAI;

    companion object {
        fun fromRaw(raw: String): JenisAktivitas {
            return when (raw) {
                "TUGAS" -> TUGAS
                "KUIS" -> KUIS
                "MATERI" -> MATERI
                else -> throw IllegalArgumentException("Unknown raw jenis aktivitas: $raw")
            }
        }
    }
}

enum class StatusAktivitas {
    BELUM_DIKERJAKAN, TERLAMBAT, MENUNGGU_PENILAIAN, SELESAI, BELUM_DIPELAJARI, SUDAH_DIPELAJARI, NILAI
}

enum class KategoriRingkasan {
    BELUM_SELESAI, MENUNGGU_PENILAIAN, SELESAI
}

enum class TipeGrup {
    BESOK, HARI_INI, KEMARIN, TANGGAL, TANPA_TANGGAL
}

enum class FilterAktivitas {
    SEMUA, TUGAS, KUIS, MATERI, NILAI;

    companion object {
        fun fromString(str: String): FilterAktivitas {
            return when (str.uppercase()) {
                "SEMUA" -> SEMUA
                "TUGAS" -> TUGAS
                "KUIS" -> KUIS
                "MATERI" -> MATERI
                "NILAI" -> NILAI
                else -> SEMUA
            }
        }
    }
}

data class ProcessedItem(
    val raw: AktivitasPelajar,
    val jenisTampil: JenisAktivitas,
    val statusItem: StatusAktivitas,
    val kategoriRingkasan: KategoriRingkasan,
    val refTime: Long
)

data class AktivitasGroupRaw(
    val tipeGrup: TipeGrup,
    val dateStartMillis: Long,
    val items: List<ProcessedItem>
)

object AktivitasPelajarLogic {

    fun startOfDay(millis: Long): Long {
        if (millis <= 0L) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun processItem(item: AktivitasPelajar, now: Long): ProcessedItem {
        val refTime = if (item.sudahSelesai && item.waktuSelesai > 0L) item.waktuSelesai else item.tenggat

        val jenisRaw = JenisAktivitas.fromRaw(item.jenis)
        var jenisTampil = jenisRaw
        val statusItem: StatusAktivitas
        val kategoriRingkasan: KategoriRingkasan

        when (jenisRaw) {
            JenisAktivitas.TUGAS -> {
                if (!item.sudahSelesai) {
                    statusItem = if (item.tenggat <= 0L || now <= item.tenggat) {
                        StatusAktivitas.BELUM_DIKERJAKAN
                    } else {
                        StatusAktivitas.TERLAMBAT
                    }
                    kategoriRingkasan = KategoriRingkasan.BELUM_SELESAI
                } else {
                    if (item.nilai == null) {
                        statusItem = StatusAktivitas.MENUNGGU_PENILAIAN
                        kategoriRingkasan = KategoriRingkasan.MENUNGGU_PENILAIAN
                    } else {
                        jenisTampil = JenisAktivitas.NILAI
                        statusItem = StatusAktivitas.NILAI
                        kategoriRingkasan = KategoriRingkasan.SELESAI
                    }
                }
            }
            JenisAktivitas.KUIS -> {
                if (!item.sudahSelesai) {
                    statusItem = if (item.tenggat <= 0L || now <= item.tenggat) {
                        StatusAktivitas.BELUM_DIKERJAKAN
                    } else {
                        StatusAktivitas.TERLAMBAT
                    }
                    kategoriRingkasan = KategoriRingkasan.BELUM_SELESAI
                } else {
                    statusItem = StatusAktivitas.SELESAI
                    kategoriRingkasan = KategoriRingkasan.SELESAI
                }
            }
            JenisAktivitas.MATERI -> {
                if (!item.sudahSelesai) {
                    statusItem = StatusAktivitas.BELUM_DIPELAJARI
                    kategoriRingkasan = KategoriRingkasan.BELUM_SELESAI
                } else {
                    statusItem = StatusAktivitas.SUDAH_DIPELAJARI
                    kategoriRingkasan = KategoriRingkasan.SELESAI
                }
            }
            JenisAktivitas.NILAI -> {
                statusItem = StatusAktivitas.NILAI
                kategoriRingkasan = KategoriRingkasan.SELESAI
            }
        }

        return ProcessedItem(
            raw = item,
            jenisTampil = jenisTampil,
            statusItem = statusItem,
            kategoriRingkasan = kategoriRingkasan,
            refTime = refTime
        )
    }

    fun computeSummary(processedItems: List<ProcessedItem>): AktivitasRingkasan {
        var belum = 0
        var menunggu = 0
        var selesai = 0
        for (item in processedItems) {
            when (item.kategoriRingkasan) {
                KategoriRingkasan.BELUM_SELESAI -> belum++
                KategoriRingkasan.MENUNGGU_PENILAIAN -> menunggu++
                KategoriRingkasan.SELESAI -> selesai++
            }
        }
        return AktivitasRingkasan(
            belumSelesai = belum,
            menungguPenilaian = menunggu,
            selesai = selesai
        )
    }

    fun filterItems(processedItems: List<ProcessedItem>, filter: FilterAktivitas): List<ProcessedItem> {
        if (filter == FilterAktivitas.SEMUA) {
            return processedItems
        }
        return processedItems.filter { it.jenisTampil == JenisAktivitas.valueOf(filter.name) }
    }

    fun groupItems(processedItems: List<ProcessedItem>, now: Long): List<AktivitasGroupRaw> {
        val todayStart = startOfDay(now)

        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val tomorrowStart = tomorrowCal.timeInMillis

        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_MONTH, -1)
        }
        val yesterdayStart = yesterdayCal.timeInMillis

        val map = mutableMapOf<Pair<TipeGrup, Long>, MutableList<ProcessedItem>>()

        for (item in processedItems) {
            val (tipeGrup, dateStart) = if (item.refTime <= 0L) {
                Pair(TipeGrup.TANPA_TANGGAL, 0L)
            } else {
                val itemDayStart = startOfDay(item.refTime)
                when (itemDayStart) {
                    tomorrowStart -> Pair(TipeGrup.BESOK, tomorrowStart)
                    todayStart -> Pair(TipeGrup.HARI_INI, todayStart)
                    yesterdayStart -> Pair(TipeGrup.KEMARIN, yesterdayStart)
                    else -> Pair(TipeGrup.TANGGAL, itemDayStart)
                }
            }
            map.getOrPut(Pair(tipeGrup, dateStart)) { mutableListOf() }.add(item)
        }

        val sortedKeys = map.keys.sortedWith(Comparator { p1, p2 ->
            val (g1, d1) = p1
            val (g2, d2) = p2
            if (g1 == TipeGrup.TANPA_TANGGAL && g2 == TipeGrup.TANPA_TANGGAL) return@Comparator 0
            if (g1 == TipeGrup.TANPA_TANGGAL) return@Comparator 1
            if (g2 == TipeGrup.TANPA_TANGGAL) return@Comparator -1
            d2.compareTo(d1)
        })

        return sortedKeys.map { key ->
            val (tipeGrup, dateStart) = key
            val list = map[key]!!.sortedByDescending { it.refTime }
            AktivitasGroupRaw(
                tipeGrup = tipeGrup,
                dateStartMillis = dateStart,
                items = list
            )
        }
    }
}
