package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DaftarKuisPelajarViewModel(
    private val kuisRepo: KuisRepository = PengajarRepositoryProvider.provideKuisRepo(),
    private val hasilRepo: HasilKuisRepository = PengajarRepositoryProvider.provideHasilKuisRepo()
) : ViewModel() {

    private val _state = MutableStateFlow<PengajarUiState<List<Kuis>>>(PengajarUiState.Loading)
    val state: StateFlow<PengajarUiState<List<Kuis>>> = _state.asStateFlow()

    private val _statusMap = MutableStateFlow<Map<String, StatusPengerjaanKuis>>(emptyMap())
    val statusMap: StateFlow<Map<String, StatusPengerjaanKuis>> = _statusMap.asStateFlow()

    fun load(kelasId: String) {
        viewModelScope.launch {
            _state.value = PengajarUiState.Loading
            try {
                val list = kuisRepo.kuisPerKelas(kelasId).first()
                if (list.isEmpty()) {
                    _state.value = PengajarUiState.Empty
                    _statusMap.value = emptyMap()
                    return@launch
                }
                _state.value = PengajarUiState.Success(list)
                val map = mutableMapOf<String, StatusPengerjaanKuis>()
                for (kuis in list) {
                    val hasil = hasilRepo.hasilUntukPelajar(kuis.id).first()
                    val progres = hasilRepo.progresUntukPelajar(kuis.id).first()
                    map[kuis.id] = statusPengerjaanKuis(hasil != null, progres)
                }
                _statusMap.value = map
            } catch (e: Exception) {
                _state.value = PengajarUiState.Error(e.message ?: "Gagal memuat kuis")
            }
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DaftarKuisPelajarViewModel() as T
        }
    }
}
