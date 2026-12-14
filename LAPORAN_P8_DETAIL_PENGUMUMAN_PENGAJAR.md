# Laporan P8 — Detail Pengumuman Pengajar Institusi

Status: Selesai & Berhasil (Build sukses, pengujian unit test dan assembly hijau).

## Ringkasan Perubahan

1. **PengajarDetailPengumumanActivity & Layout**:
   - Menambahkan `PengajarDetailPengumumanActivity.kt` beserta layout XML `activity_detail_pengumuman_pengajar.xml` menggunakan acuan styling institusi (`inst_*`).
   - Mendaftarkan Activity baru ke `AndroidManifest.xml` dengan atribut `exported="false"` dan `screenOrientation="portrait"`.

2. **Perbaikan Seed & Aksi Kontekstual Notifikasi**:
   - Memperbarui data dummy pada `PengajarFakeRepositories.kt` untuk tipe notifikasi `PENGUMUMAN_KELAS` agar memiliki `sumberId="pengumuman_1"` dan `kelasId="3"` yang valid.
   - Menambahkan penanganan aksi kontekstual `PENGUMUMAN_KELAS` pada `PengajarNotifikasiDetailActivity.setupContextualActions` yang menampilkan tombol `"Buka Pengumuman"` dan membuka detail presisi.

3. **String Resources**:
   - Menambahkan string baru: `notifikasi_buka_pengumuman` dan `detail_pengumuman_tidak_ditemukan`.

## Verifikasi Build

- `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` berhasil dengan status `BUILD SUCCESSFUL`.
