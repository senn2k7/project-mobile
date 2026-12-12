package com.example.projectmobile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.projectmobile.ui.pengajar.institusi.HasilKuis
import com.example.projectmobile.ui.pengajar.institusi.Kuis
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import com.example.projectmobile.ui.pengajar.institusi.ProfilPelajar
import com.example.projectmobile.ui.pengajar.institusi.Soal
import com.example.projectmobile.ui.pengajar.institusi.JawabanSoal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KuisPengerjaanViewModel(
    private val kuisId: String,
    private val kuisRepo: com.example.projectmobile.ui.pengajar.institusi.KuisRepository = PengajarRepositoryProvider.provideKuisRepo(),
    private val hasilRepo: com.example.projectmobile.ui.pengajar.institusi.HasilKuisRepository = PengajarRepositoryProvider.provideHasilKuisRepo(),
    private val profilRepo: com.example.projectmobile.ui.pengajar.institusi.ProfilPelajarRepository = PengajarRepositoryProvider.provideProfilPelajarRepo()
) : ViewModel() {

    data class PengerjaanState(
        val kuis: Kuis? = null,
        val soalList: List<Soal> = emptyList(),
        val currentIndex: Int = 0,
        val jawabanList: List<JawabanSoal> = emptyList(),
        val waktuTersisaDetik: Int = 0,
        val isLoading: Boolean = true,
        val isFinished: Boolean = false,
        val error: String? = null,
        val hasilId: String? = null,
        val waktuMulai: Long = 0L
    ) {
        val jawabanBenar: Int get() = jawabanList.count { it.benar }
        val nilai: Int get() = if (soalList.isEmpty()) 0 else jawabanBenar * 100 / soalList.size
        val belumDijawab: Int get() = jawabanList.count { it.kodeDipilih.isBlank() }
    }

    private val _state = MutableStateFlow(PengerjaanState())
    val state: StateFlow<PengerjaanState> = _state.asStateFlow()
    private var timerJob: Job? = null

    init { load() }

    private fun load() {
        viewModelScope.launch {
            try {
                val kuis = kuisRepo.kuisById(kuisId).first()
                if (kuis == null) { _state.value = PengerjaanState(isLoading = false, error = "Kuis tidak ditemukan"); return@launch }
                val soalList = kuis.soal.sortedBy { it.nomor }
                if (soalList.isEmpty()) { _state.value = PengerjaanState(kuis = kuis, isLoading = false, error = "Soal kuis belum tersedia"); return@launch }
                val progres = hasilRepo.progresUntukPelajar(kuisId).first()
                val jawabanList = soalList.map { soal -> progres.firstOrNull { it.soalId == soal.id } ?: JawabanSoal(soalId = soal.id) }
                val indexAwal = jawabanList.indexOfFirst { it.kodeDipilih.isBlank() }.let { if (it < 0) 0 else it }
                val durasiDetik = kuis.durasiMenit.coerceAtLeast(1) * 60
                _state.value = PengerjaanState(kuis = kuis, soalList = soalList, currentIndex = indexAwal, jawabanList = jawabanList, waktuTersisaDetik = durasiDetik, isLoading = false, waktuMulai = System.currentTimeMillis())
                startTimer(durasiDetik)
            } catch (e: Exception) {
                _state.value = PengerjaanState(isLoading = false, error = e.message ?: "Gagal memuat kuis")
            }
        }
    }

    private fun startTimer(totalDetik: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var sisa = totalDetik
            while (sisa > 0) {
                delay(1000L)
                sisa -= 1
                _state.value = _state.value.copy(waktuTersisaDetik = sisa)
                if (sisa <= 0) submit()
            }
        }
    }

    fun pilihJawaban(kode: String) {
        val s = _state.value
        if (s.isFinished || s.soalList.isEmpty()) return
        val soal = s.soalList[s.currentIndex]
        val benar = if (soal.tipe == "isian") kode.trim().equals(soal.jawabanIsian, ignoreCase = true) else kode.equals(soal.kunciJawaban, ignoreCase = true)
        val updated = s.jawabanList.toMutableList()
        updated[s.currentIndex] = JawabanSoal(soalId = soal.id, kodeDipilih = kode, benar = benar)
        _state.value = s.copy(jawabanList = updated)
    }

    fun next() { val s = _state.value; if (s.currentIndex < s.soalList.lastIndex) _state.value = s.copy(currentIndex = s.currentIndex + 1) }
    fun previous() { val s = _state.value; if (s.currentIndex > 0) _state.value = s.copy(currentIndex = s.currentIndex - 1) }

    fun simpanProgres() {
        val s = _state.value; val kuis = s.kuis ?: return
        if (s.isFinished) return
        viewModelScope.launch {
            val profil: ProfilPelajar? = profilRepo.getProfilPelajar().first()
            hasilRepo.simpanProgresKuis(HasilKuis(kuisId = kuis.id, kelasId = kuis.kelasId, pelajarId = profil?.uid ?: "", namaPelajar = profil?.nama ?: "", nim = profil?.nim ?: "", status = "belum_selesai", waktuMulai = s.waktuMulai, jawaban = s.jawabanList))
        }
    }

    fun submit() {
        val s = _state.value; val kuis = s.kuis ?: return
        if (s.isFinished || s.soalList.isEmpty()) return
        timerJob?.cancel()
        _state.value = s.copy(isFinished = true)
        viewModelScope.launch {
            val profil: ProfilPelajar? = profilRepo.getProfilPelajar().first()
            val nilai = s.nilai
            val hasil = HasilKuis(kuisId = kuis.id, kelasId = kuis.kelasId, pelajarId = profil?.uid ?: "", namaPelajar = profil?.nama ?: "", nim = profil?.nim ?: "", nilai = nilai, nilaiMaks = 100, status = "selesai", durasiPengerjaanMenit = kuis.durasiMenit, waktuMulai = s.waktuMulai, waktuSelesai = System.currentTimeMillis(), jawaban = s.jawabanList, lulus = nilai >= kuis.nilaiMinimal)
            val result = hasilRepo.simpanHasilKuis(hasil)
            _state.value = _state.value.copy(hasilId = result.getOrNull())
        }
    }

    override fun onCleared() { timerJob?.cancel(); super.onCleared() }
}

class KuisPengerjaanViewModelFactory(private val kuisId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(KuisPengerjaanViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return KuisPengerjaanViewModel(kuisId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
