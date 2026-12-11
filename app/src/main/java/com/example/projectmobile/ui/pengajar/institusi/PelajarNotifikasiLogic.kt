package com.example.projectmobile.ui.pengajar.institusi

import java.util.Calendar

enum class NotifFilter { SEMUA, BELUM_DIBACA, DIBACA }
enum class TipeGrupNotif { HARI_INI, KEMARIN, TANGGAL }

data class NotifRingkasan(
    val total: Int,
    val belumDibaca: Int,
    val sudahDibaca: Int
)

data class NotifGroup(
    val tipeGrup: TipeGrupNotif,
    val dateStartMillis: Long,
    val items: List<NotifikasiPelajar>
)

data class NotifUiModel(
    val ringkasan: NotifRingkasan,
    val activeFilter: NotifFilter,
    val groups: List<NotifGroup>,
    val unreadCount: Int
)

object PelajarNotifikasiLogic {

    fun computeSummary(list: List<NotifikasiPelajar>): NotifRingkasan {
        val unread = list.count { !it.sudahDibaca }
        return NotifRingkasan(
            total = list.size,
            belumDibaca = unread,
            sudahDibaca = list.size - unread
        )
    }

    fun filterItems(list: List<NotifikasiPelajar>, filter: NotifFilter): List<NotifikasiPelajar> {
        return when (filter) {
            NotifFilter.SEMUA -> list
            NotifFilter.BELUM_DIBACA -> list.filter { !it.sudahDibaca }
            NotifFilter.DIBACA -> list.filter { it.sudahDibaca }
        }
    }

    fun groupItems(list: List<NotifikasiPelajar>, now: Long): List<NotifGroup> {
        if (list.isEmpty()) return emptyList()

        val todayStart = startOfDay(now)
        val yesterdayStart = startOfDayMinusDays(todayStart, 1)

        data class Bucket(val tipe: TipeGrupNotif, val key: Long, val items: MutableList<NotifikasiPelajar>)

        val buckets = mutableListOf<Bucket>()

        for (item in list.sortedByDescending { it.createdAt }) {
            val createdStart = startOfDay(item.createdAt)
            val tipe = when (createdStart) {
                todayStart -> TipeGrupNotif.HARI_INI
                yesterdayStart -> TipeGrupNotif.KEMARIN
                else -> TipeGrupNotif.TANGGAL
            }
            val existing = buckets.find { it.key == createdStart && it.tipe == tipe }
            if (existing != null) {
                existing.items.add(item)
            } else {
                buckets.add(Bucket(tipe, createdStart, mutableListOf(item)))
            }
        }

        return buckets
            .sortedByDescending { it.key }
            .map { NotifGroup(it.tipe, it.key, it.items.sortedByDescending { item -> item.createdAt }) }
    }

    fun startOfDay(ms: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = ms
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfDayMinusDays(dayStart: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = dayStart
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return cal.timeInMillis
    }
}
