package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class PengajarDetailMateriViewModel(
    private val kelasId: String,
    private val materiId: String,
    private val repo: MateriRepository = PengajarRepositoryProvider.provideMateriRepo()
) : ViewModel() {

    private val _uiState = MutableStateFlow<Result<Materi?>>(Result.success(null))
    val uiState: StateFlow<Result<Materi?>> = _uiState.asStateFlow()

    init {
        loadMateri()
    }

    private fun loadMateri() {
        viewModelScope.launch {
            repo.materiById(kelasId, materiId).collectLatest { materi ->
                _uiState.value = Result.success(materi)
            }
        }
    }
}

class PengajarDetailMateriViewModelFactory(
    private val kelasId: String,
    private val materiId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PengajarDetailMateriViewModel(kelasId, materiId) as T
    }
}