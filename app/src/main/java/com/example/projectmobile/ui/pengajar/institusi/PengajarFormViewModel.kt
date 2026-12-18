package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class PengajarFormViewModel(
    private val kelasRepo: KelasRepository = PengajarRepositoryProvider.provideKelasRepo(),
    private val materiRepo: MateriRepository = PengajarRepositoryProvider.provideMateriRepo(),
    private val tugasRepo: TugasRepository = PengajarRepositoryProvider.provideTugasRepo()
) : ViewModel() {

    private val _classList = MutableStateFlow<List<PengajarKelas>>(emptyList())
    val classList: StateFlow<List<PengajarKelas>> = _classList.asStateFlow()

    private val _selectedTab = MutableStateFlow(0) // 0: Materi, 1: Tugas
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedKelasId = MutableStateFlow("")
    val selectedKelasId: StateFlow<String> = _selectedKelasId.asStateFlow()

    private val _pertemuanKe = MutableStateFlow(1)
    val pertemuanKe: StateFlow<Int> = _pertemuanKe.asStateFlow()

    // State dipisah agar Materi dan Tugas tidak tercampur (Sesuai permintaan pengguna)
    private val _materiJudul = MutableStateFlow("")
    val materiJudul: StateFlow<String> = _materiJudul.asStateFlow()

    private val _materiDeskripsi = MutableStateFlow("")
    val materiDeskripsi: StateFlow<String> = _materiDeskripsi.asStateFlow()

    private val _tugasJudul = MutableStateFlow("")
    val tugasJudul: StateFlow<String> = _tugasJudul.asStateFlow()

    private val _tugasDeskripsi = MutableStateFlow("")
    val tugasDeskripsi: StateFlow<String> = _tugasDeskripsi.asStateFlow()

    private val _fileLampiran = MutableStateFlow<FileLampiranInput?>(null)
    val fileLampiran: StateFlow<FileLampiranInput?> = _fileLampiran.asStateFlow()

    private val _lampiranList = MutableStateFlow<List<FileLampiranInput>>(emptyList())
    val lampiranList: StateFlow<List<FileLampiranInput>> = _lampiranList.asStateFlow()

    private val _lampiranUris = MutableStateFlow<List<Uri>>(emptyList())
    val lampiranUris: StateFlow<List<Uri>> = _lampiranUris.asStateFlow()

    private val _fileUri = MutableStateFlow<Uri?>(null)
    val fileUri: StateFlow<Uri?> = _fileUri.asStateFlow()

    private val _uploads = MutableStateFlow<List<FileUpload>>(emptyList())
    val uploads: StateFlow<List<FileUpload>> = _uploads.asStateFlow()

    fun showError(message: String) {
        _errorMessage.value = message
    }

    fun setUploads(uploads: List<FileUpload>) {
        _uploads.value = uploads
    }

    private val _tenggat = MutableStateFlow(System.currentTimeMillis() + 86400000L * 3)
    val tenggat: StateFlow<Long> = _tenggat.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successResult = MutableStateFlow<Pair<String, String>?>(null) // Pair(type, id)
    val successResult: StateFlow<Pair<String, String>?> = _successResult.asStateFlow()

    private val _editingTugasId = MutableStateFlow<String?>(null)
    val editingTugasId: StateFlow<String?> = _editingTugasId.asStateFlow()

    private val _editLoaded = MutableStateFlow<Tugas?>(null)
    val editLoaded: StateFlow<Tugas?> = _editLoaded.asStateFlow()

    fun loadTugasForEdit(tugasId: String, kelasId: String?) {
        if (tugasId.isBlank() || _editingTugasId.value == tugasId) return
        _editingTugasId.value = tugasId
        viewModelScope.launch {
            val kelas = kelasId ?: ""
            val tugas = tugasRepo.tugasById(tugasId, kelas).firstOrNull() ?: return@launch
            _selectedTab.value = 1
            _selectedKelasId.value = tugas.kelasId
            _pertemuanKe.value = tugas.pertemuanKe
            _tugasJudul.value = tugas.judul
            _tugasDeskripsi.value = tugas.deskripsi
            _tenggat.value = tugas.tenggat
            _editLoaded.value = tugas
        }
    }

    private var kelasListLoaded = false

    fun ensureClassList() {
        if (kelasListLoaded) return
        kelasListLoaded = true
        loadKelas()
    }

    fun loadKelas() {
        viewModelScope.launch {
            kelasRepo.getKelasList().collectLatest { list ->
                _classList.value = list
                if (list.isNotEmpty() && _selectedKelasId.value.isBlank()) {
                    _selectedKelasId.value = list[0].id
                }
            }
        }
    }

    fun setSelectedTab(tab: Int) {
        _selectedTab.value = tab
        _errorMessage.value = null
    }

    fun setSelectedKelas(id: String) {
        _selectedKelasId.value = id
    }

    fun setPertemuan(p: Int) {
        _pertemuanKe.value = p
    }

    fun setJudul(j: String) {
        if (_selectedTab.value == 0) {
            _materiJudul.value = j
        } else {
            _tugasJudul.value = j
        }
    }

    fun setDeskripsi(d: String) {
        if (d.length <= 500) {
            if (_selectedTab.value == 0) {
                _materiDeskripsi.value = d
            } else {
                _tugasDeskripsi.value = d
            }
        }
    }

    fun setFileLampiran(file: FileLampiranInput?, uri: Uri? = null) {
        if (file != null) {
            val ext = file.nama.substringAfterLast('.', "").lowercase()
            val allowed = listOf("pdf", "docx", "pptx", "zip")
            if (!allowed.contains(ext)) {
                _errorMessage.value = "Format file tidak diizinkan. Gunakan PDF, DOCX, PPTX, atau ZIP."
                return
            }
            if (file.ukuranByte > 10 * 1024 * 1024L) { // 10 MB
                _errorMessage.value = "Ukuran file melebihi batas maksimal 10 MB."
                return
            }
            _errorMessage.value = null
        }
        _fileLampiran.value = file
        _fileUri.value = uri
    }

    fun addLampiran(file: FileLampiranInput, uri: Uri) {
        val ext = file.nama.substringAfterLast('.', "").lowercase()
        val allowed = listOf("pdf", "docx", "pptx", "zip")
        if (!allowed.contains(ext)) {
            _errorMessage.value = "Format file tidak diizinkan."
            return
        }
        if (file.ukuranByte > 10 * 1024 * 1024L) {
            _errorMessage.value = "Ukuran file melebihi 10 MB."
            return
        }
        _errorMessage.value = null
        _lampiranList.value = _lampiranList.value + file
        _lampiranUris.value = _lampiranUris.value + uri
    }

    fun removeLampiran(index: Int) {
        val list = _lampiranList.value.toMutableList()
        val uris = _lampiranUris.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            uris.removeAt(index)
            _lampiranList.value = list
            _lampiranUris.value = uris
        }
    }

    fun setTenggat(t: Long) {
        _tenggat.value = t
    }

    fun unggah() {
        if (_selectedKelasId.value.isBlank()) {
            _errorMessage.value = "Silakan pilih kelas terlebih dahulu."
            return
        }
        
        val activeJudul = if (_selectedTab.value == 0) _materiJudul.value else _tugasJudul.value
        if (activeJudul.isBlank()) {
            _errorMessage.value = "Judul tidak boleh kosong."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            if (_selectedTab.value == 0) {
                // Materi
                val input = InputMateri(
                    kelasId = _selectedKelasId.value,
                    pertemuanKe = _pertemuanKe.value,
                    judul = _materiJudul.value,
                    deskripsi = _materiDeskripsi.value,
                    file = _fileLampiran.value,
                    uploads = _uploads.value
                )
                val result = materiRepo.buatMateri(input)
                _isLoading.value = false
                if (result.isSuccess) {
                    _successResult.value = Pair("materi", result.getOrDefault("m1"))
                } else {
                    _errorMessage.value = result.exceptionOrNull()?.message ?: "Gagal mengunggah materi"
                }
            } else {
                // Tugas
                val input = InputTugas(
                    kelasId = _selectedKelasId.value,
                    pertemuanKe = _pertemuanKe.value,
                    judul = _tugasJudul.value,
                    deskripsi = _tugasDeskripsi.value,
                    tenggat = _tenggat.value,
                    lampiranList = _lampiranList.value,
                    uploads = _uploads.value
                )
                val editId = _editingTugasId.value
                if (editId != null) {
                    val result = tugasRepo.updateTugas(editId, input)
                    _isLoading.value = false
                    if (result.isSuccess) {
                        _successResult.value = Pair("tugas_edit", editId)
                    } else {
                        _errorMessage.value = result.exceptionOrNull()?.message ?: "Gagal memperbarui tugas"
                    }
                } else {
                    val result = tugasRepo.buatTugas(input)
                    _isLoading.value = false
                    if (result.isSuccess) {
                        _successResult.value = Pair("tugas", result.getOrDefault("t1"))
                    } else {
                        _errorMessage.value = result.exceptionOrNull()?.message ?: "Gagal mengunggah tugas"
                    }
                }
            }
        }
    }
}
