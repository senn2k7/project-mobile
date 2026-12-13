package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class PengajarNotifGroup(
    val tipeGrup: TipeGrupNotif,
    val dateStartMillis: Long,
    val items: List<NotifikasiPengajar>
)

data class PengajarNotifUiModel(
    val items: List<NotifikasiPengajar>,
    val groups: List<PengajarNotifGroup>,
    val unreadCount: Int,
    val activeFilter: NotifFilter
)

class PengajarNotifikasiViewModel(
    private val repository: PengajarNotifikasiRepository = PengajarRepositoryProvider.provideNotifikasiRepo()
) : ViewModel() {

    private val _filter = MutableStateFlow(NotifFilter.SEMUA)

    val uiState = combine(
        repository.getNotifikasi("teacher_budi"),
        _filter
    ) { list, filter ->
        val unreadCount = list.count { !it.sudahDibaca }
        val filtered = when (filter) {
            NotifFilter.SEMUA -> list
            NotifFilter.BELUM_DIBACA -> list.filter { !it.sudahDibaca }
            NotifFilter.DIBACA -> list.filter { it.sudahDibaca }
        }
        PengajarUiState.Success(
            PengajarNotifUiModel(
                items = filtered,
                groups = groupItems(filtered),
                unreadCount = unreadCount,
                activeFilter = filter
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PengajarUiState.Loading)

    fun setFilter(filter: NotifFilter) {
        _filter.value = filter
    }

    fun tandaiDibaca(id: String) {
        viewModelScope.launch {
            repository.tandaiDibaca(id)
        }
    }

    fun tandaiSemuaDibaca() {
        viewModelScope.launch {
            repository.tandaiSemuaDibaca("teacher_budi")
        }
    }

    private fun groupItems(list: List<NotifikasiPengajar>): List<PengajarNotifGroup> {
        if (list.isEmpty()) return emptyList()

        val todayStart = startOfDay(System.currentTimeMillis())
        val yesterdayStart = startOfDayMinusDays(todayStart, 1)

        data class Bucket(
            val tipe: TipeGrupNotif,
            val key: Long,
            val items: MutableList<NotifikasiPengajar>
        )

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
            .map { bucket ->
                PengajarNotifGroup(
                    tipeGrup = bucket.tipe,
                    dateStartMillis = bucket.key,
                    items = bucket.items.sortedByDescending { it.createdAt }
                )
            }
    }

    private fun startOfDay(ms: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = ms
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun startOfDayMinusDays(dayStart: Long, days: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = dayStart
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        return calendar.timeInMillis
    }
}
