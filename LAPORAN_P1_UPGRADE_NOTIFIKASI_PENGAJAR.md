# LAPORAN P1 — Upgrade Pusat Notifikasi Pengajar Institusi

## Ringkasan
Upgrade UI/UX Pusat Notifikasi Pengajar Institusi agar memiliki fitur yang setara dengan Pelajar (filter Semua/Belum/Dibaca, grouping HARI_INI/KEMARIN/TANGGAL, dan counter belum dibaca).

## Rencana Perubahan
1. **Model & Repo (Batch 1):**
   - Update `PengajarNotifikasiRepository` agar mendukung status filter dan hitungan.
   - Tambahkan `PengajarNotifikasiViewModelFactory` agar injeksi repository konsisten.
   - Implementasi logika `NotifUiModel` pada `PengajarNotifikasiViewModel`.

2. **UI (Batch 2):**
   - Upgrade `activity_pengajar_notifikasi_institusi.xml` (tambah chip filter, counter pill, tombol tandai semua dibaca).
   - Update `PengajarNotifikasiInstitusiActivity` (listener filter, counter, tandai semua, recycler view dengan adapter yang mendukung row header/item).

## Verifikasi
- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` — sukses.
- Gate pra-commit: `useFakeData=false` → build sukses → kembali `true` → build sukses; diff `PengajarRepoConfig.kt` kosong.
- UI manual: filter Semua/Belum Dibaca/Dibaca, counter belum dibaca, tombol tandai semua dibaca, dan jarak pill status ke chip Semua sudah dicek di perangkat dan dinyatakan benar oleh pengguna.
- Status P1: filter, counter, empty state, dan tandai semua dibaca sudah diterapkan.
- Belum termasuk P1 ini: grouping HARI_INI/KEMARIN/TANGGAL. Item tersebut menjadi pekerjaan P2 terpisah.
