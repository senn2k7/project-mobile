package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PengajarNotifikasiViewModel(
    private val repository: PengajarNotifikasiRepository = PengajarRepositoryProvider.provideNotifikasiRepo()
) : ViewModel() {
    val notifikasi = repository.getNotifikasi("teacher_budi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun tandaiDibaca(id: String) {
        viewModelScope.launch {
            repository.tandaiDibaca(id)
        }
    }
}
