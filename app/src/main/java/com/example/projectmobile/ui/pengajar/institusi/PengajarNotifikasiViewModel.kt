package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PengajarNotifUiModel(
    val items: List<NotifikasiPengajar>,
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
}
