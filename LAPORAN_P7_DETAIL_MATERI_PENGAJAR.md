# LAPORAN P7 — Detail Materi Pengajar + Klik Materi Presisi

Status: selesai dan terverifikasi manual pengguna di device fisik.

## Tujuan

Ganti klik materi di `PengajarDetailKelasActivity` yang masih Toast dengan navigasi ke detail materi presisi. Upgrade CTA notifikasi `MATERI_BARU` dari `Buka Kelas` ke `Buka Materi` yang menuju detail materi. Bonus: klik belum-mengumpulkan di `PengajarPengumpulanTugasActivity` ganti Toast TODO jadi tampilan detail pelajar.

## Kondisi saat ini

- `PengajarDetailKelasActivity:141-143`: klik materi `Toast "Materi: ${materi.judul}"`. Tidak ada Activity detail materi pengajar.
- `DetailMateriActivity` ada tapi mandiri-mode (`EXTRA_CODE` + `EXTRA_NUMBER`, `ClassStore`). Tidak cocok untuk institusi yang punya `kelasId`/`materiId`.
- `PengajarMateriAdapter` pakai `ListAdapter` + `DiffUtil`, layout `item_materi_pengajar` (judul, ukuran, menu). Adapter sudah pakai `FormatUkuran`.
- `MateriRepository.materiPerKelas(kelasId)` sudah ada di `FakeMateriRepository` dan `EmptyMateriRepository`. Seed: `m1` kelas `"1"`, `m2` kelas `"2"`, `m3` kelas `"3"` judul "Normalisasi Tabel".
- `PengajarNotifikasiDetailActivity:146-158`: branch `MATERI_BARU` buka `PengajarDetailKelasActivity` via `EXTRA_KELAS_ID`. Tombol `btnBukaKelas`.
- `PengajarPengumpulanTugasActivity:93`: klik belum-mengumpulkan `Toast "Pelajar: ${pelajar.nama} (TODO)"`.
- `strings.xml`: ada `pertemuan_format`, `pertemuan_topik_format`, `kuis_pertemuan`. Tidak ada string detail materi.
- Manifest: `PengajarDetailTugasActivity` terdaftar `:139`, `PengajarDetailKelasActivity` `:130`, `PengajarNotifikasiDetailActivity` `:124`. Tidak ada `PengajarDetailMateriActivity`.

## Rencana perubahan per batch

### Batch 1 — Model + Repository + ViewModel materi

- `PengajarModel.kt`: `data class Materi` sudah ada (id, kelasId, pertemuanKe, judul, deskripsi, namaFile, tipeFile, ukuranByte, url, createdAt). Tidak perlu ubah.
- `MateriRepository`: sudah punya `materiPerKelas(kelasId)`. Tambah `materiById(kelasId, materiId): Flow<Materi?>` atau `suspend fun getMateri(kelasId, materiId): Result<Materi?>` agar bisa fetch satu materi presisi.
  - `FakeMateriRepository`: cari di `materiList.firstOrNull { it.kelasId == kelasId && it.id == materiId }`.
  - `EmptyMateriRepository`: `Result.failure(Exception("Belum terhubung ke database"))`.
- `PengajarMateriViewModel` baru: `PengajarDetailMateriViewModel(kelasId, materiId)`, load materi via repo, expose `uiState: StateFlow<Result<Materi?>>`.
- `PengajarDetailMateriViewModelFactory(kelasId, materiId)`.

### Batch 2 — Activity + Layout detail materi

- `PengajarDetailMateriActivity.kt`: baca `EXTRA_KELAS_ID` + `EXTRA_MATERI_ID` dari intent, buat ViewModel, collect `uiState`.
  - Loading: indeterminate progress.
  - Success: tampilkan judul materi, pertemuan ke (`Pertemuan X`), nama file, ukuran (`FormatUkuran.format`), tanggal (`FormatTanggal.formatLengkap`), deskripsi.
  - Tombol aksi: jika `url` terisi → `Buka/Unduh` (buka URL di browser atau tampilkan toast "URL belum tersedia"), jika tidak → tombol `gone`.
  - Error/empty: tampilkan pesan "Materi tidak ditemukan" + tombol kembali.
  - Layout: `activity_detail_materi_pengajar.xml` baru, pola sama `activity_detail_tugas_institusi.xml` (header judul, body scroll, tombol aksi di bawah).
- `AndroidManifest.xml`: daftarkan `PengajarDetailMateriActivity` `exported="false"`.

### Batch 3 — Integrasi klik + CTA notifikasi

- `PengajarDetailKelasActivity:141-143`: ganti Toast jadi `Intent(this, PengajarDetailMateriActivity::class.java)` dengan `EXTRA_KELAS_ID=currentKelasId` + `EXTRA_MATERI_ID=materi.id`.
- `PengajarNotifikasiDetailActivity:146-158`: branch `MATERI_BARU` ganti buka `PengajarDetailMateriActivity` (bukan `PengajarDetailKelasActivity`). Tombol `btnBukaKelas` rename jadi `btnBukaMateri`, string `notifikasi_buka_materi`.
- `strings.xml`: tambah `notifikasi_buka_materi`, `detail_materi_tidak_ditemukan`, `detail_materi_unduh`.

### Batch 4 — Bonus: klik belum-mengumpulkan

- `PengajarPengumpulanTugasActivity:93`: ganti Toast jadi `AlertDialog` sederhana tampilkan nama pelajar, kelas, status. Pakai string `detail_pelajar_nama`, `detail_pelajar_kelas`, `detail_pelajar_status`.
- Tidak perlu Activity baru, cukup dialog inline.

### Batch 5 — Verifikasi

- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
- Gate P7: `useFakeData=false` build hijau, kembali `true` build hijau, diff `PengajarRepoConfig.kt` kosong.
- Install ulang ke `HUYTXKGQVKTSQ4VC`.
- Cek manual pengguna:
  - Detail Kelas > klik materi "Normalisasi Tabel" > detail materi tampil (judul, pertemuan 3, nama file, ukuran, tanggal, deskripsi).
  - Notifikasi "Materi Baru: Normalisasi Tabel" > `Buka Materi` > detail materi sama.
  - Pengumpulan Tugas > klik pelajar belum-mengumpulkan > dialog tampilkan nama.
  - Kelas lain klik materi lain (m1, m2) > detail benar.
  - Empty repo > pesan "Materi tidak ditemukan".

## Di luar cakupan

- `PENGUMUMAN_KELAS` tetap tanpa aksi: tidak ada Activity pengumuman.
- Download file nyata: `url` materi fake kosong, tombol unduh `gone`. Implementasi download nyata butuh backend.
- Edit materi: tidak ada, `ponytail:` bila perlu.
- Backend real: tetap milik teman backend.

## Keputusan yang perlu disetujui

1. Activity detail materi baru `PengajarDetailMateriActivity` dengan layout sendiri.
2. CTA notifikasi `MATERI_BARU` upgrade dari `Buka Kelas` ke `Buka Materi` presisi.
3. Bonus klik belum-mengumpulkan: dialog inline, bukan Activity baru.
4. String baru: `notifikasi_buka_materi`, `detail_materi_tidak_ditemukan`, `detail_materi_unduh`, `detail_pelajar_nama`, `detail_pelajar_kelas`, `detail_pelajar_status`.

## Verifikasi

Verifikasi sudah dijalankan:

- `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` build hijau.
- Gate P7: `useFakeData=false` build hijau, kembali `true` build hijau. Diff `PengajarRepoConfig.kt` kosong.
- APK terinstall ke HP `HUYTXKGQVKTSQ4VC` dan emulator `emulator-5554`: `adb install -r` sukses.
- Pengguna konfirmasi manual: "sudah benar dan cocok" untuk klik detail materi, CTA notifikasi, dan dialog belum-mengumpulkan.

## Hasil implementasi aktual

- `MateriRepository.materiById(kelasId, materiId)` ditambah di interface, `FakeMateriRepository`, dan `EmptyMateriRepository`.
- `PengajarDetailMateriActivity` terdaftar di Manifest, layout `activity_detail_materi_pengajar.xml` pakai token `inst_*` yang ada (`inst_bg`, `inst_navy`, `inst_muted`, `inst_bg_stat_success`).
- Klik materi di `PengajarDetailKelasActivity` dan CTA `MATERI_BARU` di `PengajarNotifikasiDetailActivity` membuka detail materi presisi; tombol unduh `gone` bila `url` kosong.
- Dialog belum-mengumpulkan inline tampilkan nama pelajar + status; string `detail_pelajar_*` dari rencana tidak dipakai, teks dialog hardcoded.