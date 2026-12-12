package com.example.projectmobile.ui.pengajar.institusi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PengajarKuisViewModel(
    private val kelasRepo: KelasRepository = PengajarRepositoryProvider.provideKelasRepo(),
    private val kuisRepo: KuisRepository = PengajarRepositoryProvider.provideKuisRepo(),
    private val materiRepo: MateriRepository = PengajarRepositoryProvider.provideMateriRepo()
) : ViewModel() {

    private val _classList = MutableStateFlow<List<PengajarKelas>>(emptyList())
    val classList: StateFlow<List<PengajarKelas>> = _classList.asStateFlow()

    private val _selectedKelasId = MutableStateFlow("")
    val selectedKelasId: StateFlow<String> = _selectedKelasId.asStateFlow()

    private val _pertemuanList = MutableStateFlow<List<Materi>>(emptyList())
    val pertemuanList: StateFlow<List<Materi>> = _pertemuanList.asStateFlow()

    private val _pertemuanKe = MutableStateFlow(0)
    val pertemuanKe: StateFlow<Int> = _pertemuanKe.asStateFlow()

    private val _judul = MutableStateFlow("")
    val judul: StateFlow<String> = _judul.asStateFlow()

    private val _instruksi = MutableStateFlow("")
    val instruksi: StateFlow<String> = _instruksi.asStateFlow()

    private val _durasiMenit = MutableStateFlow(20)
    val durasiMenit: StateFlow<Int> = _durasiMenit.asStateFlow()

    private val _jadwalMulai = MutableStateFlow(0L)
    val jadwalMulai: StateFlow<Long> = _jadwalMulai.asStateFlow()

    private val _jadwalSelesai = MutableStateFlow(0L)
    val jadwalSelesai: StateFlow<Long> = _jadwalSelesai.asStateFlow()

    private val _soalList = MutableStateFlow<List<Soal>>(emptyList())
    val soalList: StateFlow<List<Soal>> = _soalList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successResult = MutableStateFlow<Pair<String, String>?>(null)
    val successResult: StateFlow<Pair<String, String>?> = _successResult.asStateFlow()

    init {
        loadKelas()
    }

    fun loadKelas() {
        viewModelScope.launch {
            kelasRepo.getKelasList().collectLatest { list ->
                _classList.value = list
                if (list.isNotEmpty() && _selectedKelasId.value.isBlank()) {
                    _selectedKelasId.value = list[0].id
                    loadPertemuan(list[0].id)
                }
            }
        }
    }

    fun setSelectedKelas(id: String) {
        if (_selectedKelasId.value == id) return
        _selectedKelasId.value = id
        loadPertemuan(id)
    }

    private fun loadPertemuan(kelasId: String) {
        if (kelasId.isBlank()) return
        viewModelScope.launch {
            materiRepo.materiPerKelas(kelasId).collectLatest { list ->
                _pertemuanList.value = list.sortedBy { it.pertemuanKe }
            }
        }
    }

    fun setPertemuan(p: Int) {
        _pertemuanKe.value = p.coerceAtLeast(0)
    }

    fun setJudul(j: String) {
        _judul.value = j
    }

    fun setInstruksi(i: String) {
        _instruksi.value = i
    }

    fun setDurasi(d: Int) {
        _durasiMenit.value = d.coerceIn(MIN_DURATION, MAX_DURATION)
        if (_jadwalMulai.value > 0) {
            _jadwalSelesai.value = _jadwalMulai.value + _durasiMenit.value * 60 * 1000L
        } else if (_jadwalSelesai.value > 0) {
            _jadwalMulai.value = _jadwalSelesai.value - _durasiMenit.value * 60 * 1000L
        }
    }

    fun setJadwalMulai(millis: Long) {
        _jadwalMulai.value = millis
        syncDurasiDariJadwal()
    }

    fun setJadwalSelesai(millis: Long) {
        _jadwalSelesai.value = millis
        syncDurasiDariJadwal()
    }

    private fun syncDurasiDariJadwal() {
        if (_jadwalMulai.value > 0 && _jadwalSelesai.value > _jadwalMulai.value) {
            _durasiMenit.value = ((_jadwalSelesai.value - _jadwalMulai.value) / (60 * 1000L))
                .toInt().coerceIn(MIN_DURATION, MAX_DURATION)
        }
    }

    fun setSoalList(list: List<Soal>) {
        _soalList.value = list
    }

    fun tambahSoal(tipe: String) {
        _soalList.value = _soalList.value + Soal(
            id = "draft_${System.currentTimeMillis()}_${_soalList.value.size}",
            nomor = _soalList.value.size + 1,
            tipe = tipe,
            opsi = List(4) { OpsiSoal(kode = "ABCD"[it].toString(), teks = "") },
            kunciJawaban = "A"
        )
    }

    fun hapusSoal(id: String) {
        _soalList.value = _soalList.value.filterNot { it.id == id }
            .mapIndexed { idx, s -> s.copy(nomor = idx + 1) }
    }

    fun updateSoal(soal: Soal) {
        _soalList.value = _soalList.value.map { if (it.id == soal.id) soal else it }
    }

    fun simpan(status: String) {
        if (_selectedKelasId.value.isBlank()) {
            _errorMessage.value = "Silakan pilih kelas terlebih dahulu."
            return
        }
        if (_judul.value.isBlank()) {
            _errorMessage.value = "Judul kuis wajib diisi."
            return
        }
        if (_soalList.value.isEmpty()) {
            _errorMessage.value = "Tambahkan minimal satu soal."
            return
        }
        for ((index, soal) in _soalList.value.withIndex()) {
            val nomor = index + 1
            if (soal.pertanyaan.isBlank()) {
                _errorMessage.value = "Soal $nomor: pertanyaan belum diisi."
                return
            }
            if (soal.tipe == "isian") {
                if (soal.jawabanIsian.isBlank()) {
                    _errorMessage.value = "Soal $nomor: jawaban isian belum diisi."
                    return
                }
            } else {
                val terisi = soal.opsi.count { it.teks.isNotBlank() }
                if (terisi < 2) {
                    _errorMessage.value = "Soal $nomor: isi minimal dua pilihan."
                    return
                }
                val kunciIndex = "ABCD".indexOf(soal.kunciJawaban)
                if (kunciIndex < 0 || soal.opsi.getOrNull(kunciIndex)?.teks.isNullOrBlank()) {
                    _errorMessage.value = "Soal $nomor: tandai jawaban yang benar."
                    return
                }
            }
        }
        if (_jadwalMulai.value > 0 && _jadwalSelesai.value > 0 && _jadwalSelesai.value <= _jadwalMulai.value) {
            _errorMessage.value = "Jadwal selesai harus setelah jadwal mulai."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val soalFinal = _soalList.value.mapIndexed { idx, soal ->
                if (soal.tipe == "isian") {
                    val keys = soal.jawabanIsian.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                    soal.copy(
                        nomor = idx + 1,
                        pertanyaan = soal.pertanyaan.trim(),
                        opsi = emptyList(),
                        kunciJawaban = "A",
                        jawabanIsian = keys.joinToString("|")
                    )
                } else {
                    val kept = soal.opsi.mapIndexed { oIdx, o -> oIdx to o.teks.trim() }
                        .filter { it.second.isNotEmpty() }
                    val kunciLama = "ABCD".indexOf(soal.kunciJawaban)
                    val kunciBaru = kept.indexOfFirst { it.first == kunciLama }
                    soal.copy(
                        nomor = idx + 1,
                        pertanyaan = soal.pertanyaan.trim(),
                        opsi = kept.mapIndexed { newIdx, pair ->
                            OpsiSoal(kode = "ABCD"[newIdx].toString(), teks = pair.second)
                        },
                        kunciJawaban = if (kunciBaru >= 0) "ABCD"[kunciBaru].toString() else "A",
                        jawabanIsian = ""
                    )
                }
            }

            val input = InputKuis(
                kelasId = _selectedKelasId.value,
                pertemuanKe = _pertemuanKe.value,
                judul = _judul.value.trim(),
                instruksi = _instruksi.value.trim(),
                durasiMenit = _durasiMenit.value,
                nilaiMinimal = 0,
                jumlahSoal = soalFinal.size,
                fileSoal = null,
                status = status,
                jadwalMulai = _jadwalMulai.value,
                jadwalSelesai = _jadwalSelesai.value,
                soal = soalFinal
            )

            val result = kuisRepo.simpanKuis(input, status)
            _isLoading.value = false

            if (result.isSuccess) {
                _successResult.value = Pair("kuis", result.getOrDefault("k1"))
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Gagal menyimpan kuis"
            }
        }
    }

    companion object {
        const val MIN_DURATION = 1
        const val MAX_DURATION = 720
    }
}
