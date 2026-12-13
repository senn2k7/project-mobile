# LAPORAN P2: PERBAIKAN UI PENGAJAR INSTITUSI

## Ruang Lingkup
Perbaikan tombol mati, daftar tugas di detail kelas, search beranda, edit deskripsi kelas, dan edit tugas pada modul Pengajar Institusi (`ui/pengajar/institusi/`).

## Perubahan per Batch

### Batch A — Tab Tugas di Detail Kelas
- `PengajarDetailKelasActivity.kt`: Inisialisasi `tugasAdapter: PengajarTugasAdapter`, pasang ke `rvDetailKelas` pada `renderTugas()`, dan arahkan klik item ke `PengajarDetailTugasActivity` dengan `EXTRA_TUGAS_ID`.

### Batch B — Search Beranda
- `PengajarBerandaViewModel.kt`: Tambah `_searchQuery` (`StateFlow<String>`) dan `setSearchQuery(query)`. Saat kosong menampilkan top-3 kelas; saat ada query memfilter berdasarkan `namaMataKuliah` atau `namaKelas`.
- `PengajarBerandaActivity.kt`: Pasang `TextWatcher` pada `etSearchBeranda` untuk memanggil `viewModel.setSearchQuery(...)`.

### Batch C — Edit Deskripsi Kelas & Menu Detail Kelas
- `PengajarRepositories.kt`: Tambah `suspend fun updateDeskripsi(kelasId: String, deskripsi: String): Result<Unit>` pada `PengajarKelasRepository` dan `EmptyPengajarKelasRepository`.
- `PengajarFakeRepositories.kt`: Ubah `allKelas` di `FakePengajarKelasRepository` menjadi reaktif dengan `MutableStateFlow` dan implementasi `updateDeskripsi(...)`.
- `PengajarViewModels.kt`: Tambah `DetailKelasViewModel.updateDeskripsi(deskripsi)`.
- `PengajarDetailKelasActivity.kt`: Hubungkan `btnEditDeskripsi` dan `btnMenu` ("Edit Deskripsi") ke dialog `showEditDeskripsiDialog()`.

### Batch D — Edit Tugas
- `PengajarRepositories.kt`: Tambah `suspend fun updateTugas(tugasId: String, input: InputTugas): Result<Unit>` pada `TugasRepository` dan `EmptyTugasRepository`.
- `PengajarFakeRepositories.kt`: Ubah `tugasList` di `FakeTugasRepository` menjadi reaktif dengan `MutableStateFlow` dan implementasi `updateTugas(...)`.
- `PengajarFormViewModel.kt`: Tambah `editingTugasId`, `editLoaded`, `loadTugasForEdit(tugasId)`, dan cabang `updateTugas` saat `unggah()`.
- `PengajarTambahKontenActivity.kt`: Tambah `EXTRA_TUGAS_ID`, prefill `etJudul`, `etDeskripsi`, dan `spinnerPertemuan`, serta simpan perubahan.
- `PengajarDetailTugasActivity.kt`: Hubungkan `btnEditTugas` ke `PengajarTambahKontenActivity` (tab Tugas + `EXTRA_TUGAS_ID`) dan refresh data pada `onResume()`.

## Verifikasi
- Uji kompilasi dan unit test dengan `PengajarRepoConfig.useFakeData = false`: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` -> `BUILD SUCCESSFUL`.
- Kembalikan `PengajarRepoConfig.useFakeData = true` untuk pengecekan UI manual.
- Uji build + unit test + install ke perangkat fisik `HUYTXKGQVKTSQ4VC` -> `Success`, verifikasi manual oleh pengguna selesai.

## Catatan Jalur Database (Backend)
- `EmptyPengajarKelasRepository.updateDeskripsi` dan `EmptyTugasRepository.updateTugas` masih mengembalikan `Result.failure(Exception("Belum terhubung ke database"))` sampai implementasi Firestore ditambahkan oleh tim backend.
