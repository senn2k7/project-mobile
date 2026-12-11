package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PelajarNotifikasiViewModel(
    private val notifRepo: PelajarNotifikasiRepository = PengajarRepositoryProvider.provideNotifikasiPelajarRepo(),
    private val profilRepo: ProfilPelajarRepository = PengajarRepositoryProvider.provideProfilPelajarRepo()
) : ViewModel() {

    private val _filterState = MutableStateFlow(NotifFilter.SEMUA)
    val filterState: StateFlow<NotifFilter> = _filterState.asStateFlow()

    private val _uiState = MutableStateFlow<PengajarUiState<NotifUiModel>>(PengajarUiState.Loading)
    val uiState: StateFlow<PengajarUiState<NotifUiModel>> = _uiState.asStateFlow()

    private var lastPelajarId: String = ""

    init {
        loadData()
    }

    fun setFilter(filter: NotifFilter) {
        _filterState.value = filter
    }

    fun tandaiDibaca(id: String) {
        if (id.isBlank()) return
        viewModelScope.launch { notifRepo.tandaiDibaca(id) }
    }

    fun tandaiSemuaDibaca() {
        val pelajarId = lastPelajarId
        if (pelajarId.isBlank()) return
        viewModelScope.launch { notifRepo.tandaiSemuaDibaca(pelajarId) }
    }

    private fun loadData() {
        viewModelScope.launch {
            profilRepo.getProfilPelajar()
                .flatMapLatest { profil ->
                    if (profil == null || profil.uid.isBlank()) {
                        lastPelajarId = ""
                        flowOf(PengajarUiState.Empty)
                    } else {
                        lastPelajarId = profil.uid
                        combine(
                            notifRepo.getNotifikasi(profil.uid),
                            _filterState
                        ) { list, filter ->
                            val now = System.currentTimeMillis()
                            val summary = PelajarNotifikasiLogic.computeSummary(list)
                            val filtered = PelajarNotifikasiLogic.filterItems(list, filter)
                            val grouped = PelajarNotifikasiLogic.groupItems(filtered, now)

                            if (list.isEmpty()) {
                                PengajarUiState.Empty
                            } else {
                                PengajarUiState.Success(
                                    NotifUiModel(
                                        ringkasan = summary,
                                        activeFilter = filter,
                                        groups = grouped,
                                        unreadCount = summary.belumDibaca
                                    )
                                )
                            }
                        }
                    }
                }
                .catch { e ->
                    emit(PengajarUiState.Error(e.message ?: "Terjadi kesalahan"))
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }
}

class PelajarNotifikasiViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PelajarNotifikasiViewModel::class.java)) {
            return PelajarNotifikasiViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
