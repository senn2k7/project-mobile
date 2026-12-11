package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AktivitasRingkasan(
    val belumSelesai: Int,
    val menungguPenilaian: Int,
    val selesai: Int
)

data class AktivitasItemUi(
    val id: String,
    val sumberId: String,
    val judul: String,
    val mataKuliah: String,
    val kelasId: String,
    val pertemuanKe: Int,
    val tenggat: Long,
    val nilai: Int?,
    val nilaiMaks: Int,
    val benar: Int,
    val total: Int,
    val lulus: Boolean,
    val jenisTampil: JenisAktivitas,
    val statusItem: StatusAktivitas
)

data class AktivitasGroup(
    val tipeGrup: TipeGrup,
    val dateStartMillis: Long,
    val items: List<AktivitasItemUi>
)

data class AktivitasUiModel(
    val ringkasan: AktivitasRingkasan,
    val activeFilter: FilterAktivitas,
    val groups: List<AktivitasGroup>
)

@OptIn(ExperimentalCoroutinesApi::class)
class AktivitasPelajarViewModel(
    private val aktivitasRepo: AktivitasPelajarRepository = PengajarRepositoryProvider.provideAktivitasPelajarRepo(),
    private val profilRepo: ProfilPelajarRepository = PengajarRepositoryProvider.provideProfilPelajarRepo()
) : ViewModel() {

    private val _filterState = MutableStateFlow(FilterAktivitas.SEMUA)
    val filterState: StateFlow<FilterAktivitas> = _filterState.asStateFlow()

    private val _uiState = MutableStateFlow<PengajarUiState<AktivitasUiModel>>(PengajarUiState.Loading)
    val uiState: StateFlow<PengajarUiState<AktivitasUiModel>> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun setFilter(filter: FilterAktivitas) {
        _filterState.value = filter
    }

    private fun loadData() {
        viewModelScope.launch {
            profilRepo.getProfilPelajar()
                .flatMapLatest { profil ->
                    if (profil == null || profil.uid.isBlank()) {
                        flowOf(PengajarUiState.Empty)
                    } else {
                        combine(
                            aktivitasRepo.aktivitasPelajar(profil.uid),
                            _filterState
                        ) { list, filter ->
                            val now = System.currentTimeMillis()
                            val processed = list.map { AktivitasPelajarLogic.processItem(it, now) }
                            val ringkasan = AktivitasPelajarLogic.computeSummary(processed)

                            val filtered = AktivitasPelajarLogic.filterItems(processed, filter)
                            val grouped = AktivitasPelajarLogic.groupItems(filtered, now)

                            val groupUiList = grouped.map { g ->
                                AktivitasGroup(
                                    tipeGrup = g.tipeGrup,
                                    dateStartMillis = g.dateStartMillis,
                                    items = g.items.map { p ->
                                        AktivitasItemUi(
                                            id = p.raw.id,
                                            sumberId = p.raw.sumberId,
                                            judul = p.raw.judul,
                                            mataKuliah = p.raw.mataKuliah,
                                            kelasId = p.raw.kelasId,
                                            pertemuanKe = p.raw.pertemuanKe,
                                            tenggat = p.raw.tenggat,
                                            nilai = p.raw.nilai,
                                            nilaiMaks = p.raw.nilaiMaks,
                                            benar = p.raw.benar,
                                            total = p.raw.total,
                                            lulus = p.raw.lulus,
                                            jenisTampil = p.jenisTampil,
                                            statusItem = p.statusItem
                                        )
                                    }
                                )
                            }

                            if (processed.isEmpty()) {
                                PengajarUiState.Empty
                            } else {
                                PengajarUiState.Success(
                                    AktivitasUiModel(
                                        ringkasan = ringkasan,
                                        activeFilter = filter,
                                        groups = groupUiList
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

class AktivitasPelajarViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AktivitasPelajarViewModel::class.java)) {
            return AktivitasPelajarViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
