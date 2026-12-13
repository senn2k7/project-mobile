# LAPORAN P6 — Aksi Materi Baru + Waktu Relatif dari Detail Notifikasi Pengajar

Status: Selesai. Cek visual pengguna cocok. Ter-commit dan di-push.

## Tujuan

Hubungkan CTA terakhir notifikasi pengajar yang masih mati: `MATERI_BARU`. Perbaiki bonus kecil di file yang sama: waktu item daftar masih hardcoded.

## Kondisi saat ini

- `TipeNotifikasiPengajar.MATERI_BARU` belum punya branch di `PengajarNotifikasiDetailActivity.setupContextualActions`, jatuh ke `else -> Unit`. Komentar di fungsi itu menyebut materi tanpa aksi.
- Seed notifikasi fake (`PengajarFakeRepositories.kt:704-707`) belum ada item `MATERI_BARU`. Pola seed posisional: `sumberId` field ke-7, `kelasId` field ke-8 (P5).
- Pilihan tujuan: tidak ada Activity detail materi pengajar dengan extra `materiId`. Tujuan terverifikasi: `PengajarDetailKelasActivity` membaca `EXTRA_KELAS_ID` (companion :32, fallback `"1"`).
- Materi fake sudah ada: `m1` kelas `"1"`, `m2` kelas `"2"`, `m3` kelas `"3"` judul "Normalisasi Tabel" (`PengajarFakeRepositories.kt:168-203`, class `FakeMateriRepository`).
- `PengajarNotifikasiAdapter.kt:74`: `tvWaktu.text = "1 jam yang lalu" // ponytail: use FormatTanggal`. Semua item tampil sama. `FormatTanggal` (`PengajarUtils.kt:43-63`) baru punya format absolut: `formatLengkap`, `formatTanpaTahun`, `formatTanggalOnly`. Belum ada format relatif.
- `PENGUMUMAN_KELAS`: tidak ada Activity tujuan. Tetap tanpa aksi, komentar dipertahankan.

## Rencana perubahan per batch

### Batch 1 — format waktu relatif

- `PengajarUtils.kt`: tambah `FormatTanggal.formatRelatif(timestamp)`:
  - `< 60 detik`: "Baru saja"
  - `< 60 menit`: "X menit yang lalu"
  - `< 24 jam`: "X jam yang lalu"
  - `< 7 hari`: "X hari yang lalu"
  - selain itu: fallback `formatTanpaTahun(timestamp)` (tanggal absolut, tahun tidak perlu di item daftar)
  - `timestamp <= 0`: `"-"` mengikuti fungsi lain di object yang sama.
- `PengajarNotifikasiAdapter.kt`: ganti baris 74 pakai `FormatTanggal.formatRelatif(item.waktu)` atau field waktu yang sama persis dari model. Hapus komentar ponytail.
- Catatan scope: `FormatTanggal` dipakai lintas modul? Periksa pemanggil sebelum ubah signature. Batch ini hanya tambah fungsi baru, tidak ubah fungsi lama, aman.

### Batch 2 — seed + plumbing materi

- `PengajarFakeRepositories.kt`: tambah seed notifikasi baru:
  - `id="5"`, judul `"Materi Baru: Normalisasi Tabel"` (selaras `m3`), isi sesuai pola seed lain, tipe `MATERI_BARU`, `sudahDibaca=false`, waktu `now - 30 menit` (grup Hari Ini), `sumberId="m3"`, `kelasId="3"`.
  - Efek samping disengaja: filter Belum Dibaca bertambah 1 item, counter berubah. Dicek manual.
- Tidak ada perubahan model/repository interface: `kelasId` sudah field terakhir `NotifikasiPengajar` sejak P5.

### Batch 3 — tombol + branch detail

- `strings.xml`: tambah `notifikasi_buka_kelas` = `"Buka Kelas"` di samping `notifikasi_lihat_nilai:180`.
- `activity_notifikasi_detail_institusi.xml`: tambah `TextView@btnBukaKelas` meniru `btnLihatNilai`: `gone` default, `@drawable/inst_bg_btn_primary`, `foreground` selectable, `minHeight 48dp`, `inst_white`, 16sp bold, di bawah `btnLihatNilai`.
- `PengajarNotifikasiDetailActivity.kt`:
  - Cari `btnBukaKelas` di `setupContextualActions`.
  - Branch baru `MATERI_BARU`: tampil hanya bila `kelasId.isNotBlank()` (fungsi sudah return awal bila `sumberId` blank). Klik buka `PengajarDetailKelasActivity` dengan `EXTRA_KELAS_ID=kelasId`.
  - Perbarui komentar fungsi: hapus materi dari daftar tanpa aksi, sisakan `PENGUMUMAN_KELAS` saja plus alasan.
- Perilaku lama tidak berubah: branch tugas, pengumpulan, nilai identik.

### Batch 4 — verifikasi

- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
- Gate P6: `useFakeData=false` build hijau, kembali `true` build hijau, diff `PengajarRepoConfig.kt` kosong.
- Install ulang ke `HUYTXKGQVKTSQ4VC`.
- Cek manual pengguna:
  - Daftar: waktu item 1 "1 jam yang lalu", item 2 "2 jam yang lalu", item 3 "1 hari yang lalu" (26 jam), item 4 tanggal absolut, item 5 baru "30 menit yang lalu" (perkiraan, sesuai seed).
  - Item "Materi Baru: Normalisasi Tabel" > `Buka Kelas` > tujuan detail kelas Basis Data (`kelasId="3"`), bukan kelas `"1"`.
  - `Buka Tugas`, `Lihat Pengumpulan`, `Lihat Nilai` lama tetap jalan.
  - `PENGUMUMAN_KELAS` tetap tanpa tombol.

## Di luar cakupan

- Preview materi presisi per `materiId`: tidak ada destination terverifikasi. `ponytail:` naikkan bila `PengajarDetailMateriActivity` (atau setara) dengan extra materi dibuat.
- `PENGUMUMAN_KELAS` tetap tanpa aksi sampai ada Activity pengumuman.
- Klik pelajar belum-mengumpulkan di `PengajarPengumpulanTugasActivity.kt:93` masih Toast `TODO`. Follow-up terpisah.
- Backend real tetap milik teman backend, repository `Empty*` tidak berubah.

## Keputusan yang perlu disetujui

1. Label tombol: `Buka Kelas` (`notifikasi_buka_kelas`).
2. Destination materi = detail kelas pemilik (`kelasId`) dengan guard `isNotBlank`, bukan preview materi presisi.
3. Format relatif hanya untuk item daftar; detail notifikasi tetap absolut seperti sekarang.
4. Seed materi baru waktu `now - 30 menit` agar masuk grup Hari Ini dan filter Belum Dibaca.

## Verifikasi

- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL in 34s (setelah fix `item.createdAt`).
- Gate pra-commit: `useFakeData=false` BUILD SUCCESSFUL in 2s; kembali `true` BUILD SUCCESSFUL in 3s; diff `PengajarRepoConfig.kt` kosong.
- Cek visual pengguna: cocok ("sudah benar dan cocok").
- Fetch `origin/main`: tidak ada commit baru (0/0), tidak perlu pull/merge.

Hasil batch:

- Batch 1: `FormatTanggal.formatRelatif` baru di `PengajarUtils.kt`; `tvWaktu` adapter pakai `item.createdAt`, komentar ponytail dihapus.
- Batch 2: seed notifikasi id `5` `MATERI_BARU`, `sumberId="m3"`, `kelasId="3"`, 30 menit lalu.
- Batch 3: string `notifikasi_buka_kelas`, tombol `btnBukaKelas` `gone` default, branch `MATERI_BARU` buka `PengajarDetailKelasActivity` bila `kelasId` terisi. Komentar: `PENGUMUMAN_KELAS` tetap tanpa aksi; `ponytail:` preview materi presisi menunggu detail materi pengajar.
