# LAPORAN P3 — Detail Notifikasi Pengajar Institusi

Tanggal: 14 Desember 2026  
Status: **Implementasi selesai; menunggu cek visual pengguna. Belum di-commit.**

## Hasil implementasi

### Batch 1 — Model data
- `NotifikasiPengajar.sumberId` dan `TipeNotifikasiPengajar` sudah ada; tidak ada perubahan model/repository yang diperlukan.
- `PengajarNotifikasiInstitusiActivity` sekarang meneruskan `notif.sumberId` melalui `EXTRA_NOTIF_SUMBER_ID`.
- `PengajarNotifikasiDetailActivity` membaca `sumberId` dari intent. Detail tetap memakai snapshot intent agar tidak bergantung pada refetch repository.

### Batch 2 — UI detail
- Layout existing `activity_notifikasi_detail_institusi.xml` dipertahankan karena sudah memakai `inst_bg`, `inst_navy`, `inst_muted`, `inst_bg_card_large`, dan `inst_bg_icon_r14`.
- Ditambahkan dua tombol aksi tersembunyi di bawah kartu (`btnBukaTugas`, `btnLihatPengumpulan`) dengan background `@drawable/inst_bg_btn_primary`, token `inst_white`, `minHeight="48dp"`, text 16sp bold, dan foreground ripple.
- String tombol memakai resource baru `notifikasi_buka_tugas` dan `notifikasi_lihat_pengumpulan`; tidak ada teks hardcoded di layout/Kotlin.
- Bila tidak ada tujuan yang aman, kedua tombol tetap `GONE`, sehingga tidak ada ruang kosong yang terlihat.

### Batch 3 — Aksi kontekstual
- `TUGAS_BARU` dan `PENGINGAT_DEADLINE` dengan `sumberId` tidak kosong menampilkan **Buka Tugas** ke `PengajarDetailTugasActivity` memakai `EXTRA_TUGAS_ID`.
- `TUGAS_DIKUMPULKAN` dengan `sumberId` tidak kosong menampilkan **Lihat Pengumpulan** ke `PengajarPengumpulanTugasActivity` memakai `EXTRA_TUGAS_ID`.
- `NILAI_DIBUTUHKAN`, `MATERI_BARU`, `PENGUMUMAN_KELAS`, tipe tidak dikenal, dan `sumberId` kosong tidak menampilkan tombol.

Batas yang disengaja untuk `NILAI_DIBUTUHKAN`: `PengajarNilaiHasilKuisActivity` membutuhkan `EXTRA_KELAS_ID`, sedangkan `sumberId` pada data fake adalah ID kuis (`"k3"`), bukan `kelasId`. `EXTRA_KUIS_ID` pada destination tersebut juga belum dibaca oleh `NilaiHasilKuisViewModel`, yang memilih `list[0]`. Menghubungkannya sekarang dapat membuka konteks kuis yang salah. Perlu membawa `kelasId` secara eksplisit pada model notifikasi dan membuat ViewModel memilih kuis berdasarkan `EXTRA_KUIS_ID` sebelum aksi nilai ditambahkan.

Catatan data fake: item ID 3 dengan judul pengumpulan masih memakai `TipeNotifikasiPengajar.TUGAS_BARU` (`sumberId="t2"`), sehingga aksinya adalah **Buka Tugas**, bukan **Lihat Pengumpulan**.

## Verifikasi

- `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` → `BUILD SUCCESSFUL in 11s`, 43 actionable tasks.
- Cek manual pengguna belum dilakukan setelah batch ini.
- Gate pra-commit `useFakeData=false` → build hijau → kembali `true` → build hijau belum dijalankan pada tahap ini.

## Checklist cek manual pengguna

- Buka Pusat Notifikasi Pengajar Institusi; pastikan tidak crash.
- Buka notifikasi **Tugas Baru: UI Login**; pastikan tombol **Buka Tugas** tampil di bawah kartu dan membuka Detail Tugas.
- Buka notifikasi **Nilai Keluar: Basis Data**; pastikan tidak ada tombol aksi.
- Buka notifikasi **Pengumpulan Baru**; pastikan tombol **Buka Tugas** tampil.
- Buka notifikasi **Pengumuman Institusi**; pastikan tidak ada tombol aksi.
- Pastikan teks tombol putih terbaca pada background primary dan tidak ada teks `@string/...` yang tampil mentah.
- Pastikan tombol tidak tampak saat tidak relevan.

## 1. Kondisi saat ini

Halaman Pusat Notifikasi Pengajar Institusi sudah memiliki:
- Filter `SEMUA`, `BELUM_DIBACA`, `DIBACA`.
- Grouping `HARI_INI`, `KEMARIN`, `TANGGAL`.
- Aksi "Tandai semua dibaca".
- Navigasi ke `PengajarNotifikasiDetailActivity` melalui listener di `PengajarNotifikasiAdapter`.

Saat ini, `PengajarNotifikasiDetailActivity` menerima data dasar via intent (ID, Judul, Isi, Tipe, Waktu). Namun, tampilan dan interaksi di dalam activity detail ini masih mendasar dan belum sepenuhnya menggunakan komponen desain sistem institusi (`inst_*`).

## 2. Rencana perubahan per batch

### Batch 1 — Analisis Data & Model
File: `PengajarNotifikasiRepository.kt` & `PengajarFakeRepositories.kt`
- Memastikan `NotifikasiPengajar` memiliki `sumberId` yang memadai untuk membedakan asal notifikasi (tugas, kuis, pengumuman).
- Mengevaluasi apakah data detail perlu diambil ulang dari server/repository saat activity dibuka atau cukup menggunakan data yang sudah ada di model notifikasi.

### Batch 2 — UI Detail Menggunakan Token Institusi
File: `activity_pengajar_notifikasi_detail.xml` (atau buat baru jika perlu)
- Mengganti layout dasar dengan komponen `inst_*` yang konsisten dengan halaman pelajar.
- Menggunakan `inst_colors`, `inst_text_styles`, dan spacing `inst_*`.
- Menambahkan header detail yang informatif (misal: badge tipe notifikasi menggunakan chip `inst_bg_chip_action`).

### Batch 3 — Aksi Kontekstual
File: `PengajarNotifikasiDetailActivity.kt`
- Menambahkan tombol aksi ("Buka Tugas", "Lihat Nilai") yang menavigasi ke Activity tujuan berdasarkan `sumberId`.
- Implementasi navigasi yang aman (cek `sumberId` sebelum melakukan `startActivity`).

## 3. Rencana Verifikasi

1. `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
2. Instalasi ke perangkat fisik.
3. Cek manual:
   - Navigasi dari notifikasi ke detail berjalan lancar.
   - Detail notifikasi menampilkan informasi sesuai data.
   - Tombol aksi berfungsi dan menavigasi ke fitur terkait.
   - Tidak ada masalah layout (spasi, warna, radius) pada layar detail.
4. Gate pra-commit: `useFakeData=false` → build hijau → kembali `true` → build hijau.

## 4. Keputusan yang diperlukan

1. Apakah setuju menggunakan `PengajarNotifikasiDetailActivity` yang sudah ada, atau perlu activity baru?
2. Apakah ada aksi spesifik yang diharapkan pada layar detail ini selain navigasi ke fitur terkait?
3. Apakah setuju untuk segera migrasi tampilan ke desain sistem institusi pada batch ini?

Setujui laporan ini agar saya bisa lanjut ke implementasi Batch 1.
