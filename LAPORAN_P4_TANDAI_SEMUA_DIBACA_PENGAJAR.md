# Laporan P4: Fitur Tandai Semua Dibaca (Pengajar Institusi)

## Status
- **Rencana:** Menambahkan kemampuan untuk menandai semua notifikasi sebagai telah dibaca di Pusat Notifikasi Pengajar.
- **Status:** Disetujui pengguna. Laporan difinalkan sebelum implementasi.

## Investigasi
- **Repository:** `PengajarNotifikasiRepository` saat ini memiliki metode `tandaiSemuaDibaca(pengajarId: String)`. Perlu dipastikan `FakePengajarNotifikasiRepository` memperbarui `MutableStateFlow` (mengubah status `isRead` semua item).
- **ViewModel:** Perlu fungsi `tandaiSemuaDibaca()` yang memanggil repository dan memicu refresh `uiState` (sebenarnya data di-collect, pastikan update terpancar).
- **UI:** Menambahkan `ImageView` (tombol check-all) di Toolbar `activity_notifikasi_institusi.xml`.
- **Icon:** Gunakan `inst_icon_check_double` atau sejenisnya dari aset yang tersedia.

## Rencana Implementasi

### Batch 1: Repository & ViewModel
- Patch `FakePengajarNotifikasiRepository`: Update fungsi `tandaiSemuaDibaca` agar mengubah `isRead` menjadi `true` untuk semua item dalam list `_notifikasiList`.
- Patch `PengajarNotifikasiViewModel`: Tambah fungsi `tandaiSemuaDibaca(pengajarId: String)`. Panggil repository, lalu refresh grouping.

### Batch 2: UI & Toolbar
- Patch `activity_notifikasi_institusi.xml`: Tambahkan tombol `ImageView` di toolbar (kiri/kanan sesuai mockup).
- Patch `PengajarNotifikasiInstitusiActivity`: Tangani klik tombol "Tandai Semua" untuk memanggil `viewModel.tandaiSemuaDibaca`.

### Batch 3: Verifikasi
- Rebuild & Test: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
- Verifikasi visual: Klik tombol, pastikan semua notifikasi di UI berubah statusnya (misal: indikator `isRead` hilang).

## Verifikasi (Akan diisi setelah implementasi)
- [ ] Build & Test: `SUCCESS`
- [ ] Install APK: `SUCCESS`
- [ ] Verifikasi Visual: `...`
- [ ] Commit & Push: `...`
