# LAPORAN AUDIT UI PENGAJAR INSTITUSI

Acuan: `ui/pengajar/institusi/` (12 Activity), manifest, layout XML, token `inst_*` di `inst_colors.xml` (28 warna tersedia), 58 drawable `inst_bg_*`.

## 1. UI yang BELUM ADA sama sekali (paling penting)

**A. Pusat Notifikasi pengajar institusi — LAYAR BELUM ADA**
- Tombol lonceng di beranda buka `NotifikasiActivity`, padahal itu halaman *Preferensi* (saklar on/off), bukan daftar notifikasi. `PengajarBerandaActivity.kt:58-60`
- Badge angka belum-dibaca sudah jalan dari repo (`PengajarBerandaViewModel.unreadCount`), tapi tidak ada layar daftar yang membaca repo notifikasi pengajar.
- Repo sudah siap: `PengajarNotifikasiRepository` (`PengajarRepositories.kt:68`), fake + empty repo, provider `provideNotifikasiRepo()`. Tinggal layarnya.
- Pelajar institusi sudah punya `NotifikasiInstitusiActivity` + `NotifikasiDetailInstitusiActivity` (daftar, filter Semua/Belum/Dibaca, counter pill, tandai semua dibaca, detail). Pengajar belum punya padanannya.
- Bahan visual sudah tersedia: `inst_bg_notif_card_read/unread`, `inst_bg_pill_counter`, `inst_bg_chip_filter_*`, `inst_bg_notif_dot`, strings `notifikasi_*` (12 string ada di `strings.xml`).

**B. UI penilaian pengumpulan tugas — BELUM ADA**
- Klik item pengumpulan hanya Toast `"(TODO)"`. `PengajarPengumpulanTugasActivity.kt:83,89`
- Layout pengumpulan hanya berisi: chips filter (Semua/Sudah/Belum), 2 daftar, search, statistik. Tidak ada input nilai, komentar, tombol simpan/kirim penilaian.
- Ini tugas inti pengajar (menilai), jadi prioritas setelah notifikasi.

## 2. Tombol mati / placeholder (UI ada, fungsi belum)

- Menu ⋮ Detail Kelas → Toast "Menu Kelas" saja. `PengajarDetailKelasActivity.kt:111-113`
- Menu ⋮ Detail Tugas → Toast "Menu Tugas"; tombol Edit Tugas → Toast "Edit Tugas (TODO)". `PengajarDetailTugasActivity.kt:118,154`
- Menu kartu kelas (beranda + kelas saya) → Toast saja. `PengajarBerandaActivity.kt:47-49`, `PengajarKelasSayaActivity.kt:54`
- Menu item materi → Toast "Menu Materi"; klik item materi → Toast saja (tidak ada layar detail materi pengajar). `PengajarDetailKelasActivity.kt:137,139-141`
- Klik lampiran tugas → Toast saja, tidak membuka file. `PengajarDetailTugasActivity.kt` (lampiran adapter)
- Tombol "Edit Deskripsi" di detail kelas: ada di layout, tidak ada listener di Activity — tombol mati. `activity_pengajar_detail_kelas.xml:225-233`
- Search bar beranda (`etSearchBeranda`): tidak ada listener. Search di Kelas Saya dan Pengumpulan sudah terhubung, yang di beranda belum.

## 3. Tab Tugas di Detail Kelas tidak menampilkan daftar

`PengajarDetailKelasActivity.renderTugas()` (baris 249-267): kalau tugas tidak kosong, RecyclerView disembunyikan dan hanya teks "N tugas tersedia" yang tampil. Tab Materi menampilkan list dengan benar, tab Tugas tidak bisa diklik ke detail tugas. Padahal `PengajarTugasAdapter` sudah ada (dipakai `TugasActivity` di tab bawah). Perbaiki: render list tugas di tab ini pakai adapter yang sama.

## 4. Hutang style token (aturan proyek: semua nilai visual pakai `inst_*`)

Layout masih hardcode hex (token padanannya sudah ada semua di `inst_colors.xml`):
- `activity_pengajar_detail_kelas.xml` (18 teks hardcode, 0 string-ref): `#F5FAFF`, `#19365F`, `#7186A5`, `#1D5EFF`, `#DCE7F4`, divider `#E2E8F0`.
- `activity_pengajar_detail_tugas.xml` (17 teks hardcode, 0 string-ref), `activity_pengajar_kelas_saya.xml` (7/0), `activity_pengajar_pengumpulan_tugas.xml` (11/0).
- `@color/white` masih 21× di layout pengajar — harus `@color/inst_white`.
- `sans-serif-medium` masih dipakai (beranda 8×, detail kelas 14×) — aturan proyek melarang.
- String hardcode di layout: "Kelas Diampu", "Tugas Aktif", "Perlu Dinilai", "Belum ada kelas", "Detail Kelas", "Edit Deskripsi", "Presensi Manual", dll. Beranda paling rapi (pakai `@string`), sisanya belum.

Kotlin masih hardcode warna (harus `ContextCompat.getColor(..., R.color.inst_*)`):
- Status/nav bar `Color.rgb(245,250,255)` di 5 Activity.
- `PengajarDetailHasilKuisActivity`: banyak `Color.rgb(25,54,95)` + `parseColor` hex.
- `PengajarKelasSayaActivity` tabs dan badge tugas di DetailTugas: `parseColor` hex → token.

## 5. Inkonsistensi lain

- **Layar sukses tidak pakai komponen bersama:** `SuccessScreen.build()` sudah dipakai mode mandiri, tapi pengajar institusi masih pakai `PengajarSuksesActivity` terpisah.
- **Manifest masih menyimpan layar lama duplikat:** `DetailKelasActivity`, `BuatKuisActivity`, `KuisBerhasilActivity`, dll. alur institusi baru tidak mereferensikan layar lama ini.
- **Paritas dengan pelajar:** pelajar institusi punya tab Aktivitas; shell pengajar tidak punya feed aktivitas.

## Prioritas pengerjaan yang disarankan

1. **P1 — layar baru:** Pusat Notifikasi pengajar institusi (+detail), lalu UI penilaian pengumpulan (nilai + komentar + simpan).
2. **P2 — perbaiki yang mati:** tab Tugas detail kelas render list; search beranda dihubungkan; Edit Deskripsi & Edit Tugas dihidupkan; menu ⋮ kelas/materi/tugas dibuat.
3. **P3 — rapikan token:** 4 layout + Kotlin hex → `inst_*`, `@color/white` → `inst_white`, `sans-serif-medium` → `sans-serif`, string hardcode → `strings.xml`.
4. **P4 — bersih-bersih:** migrasi `PengajarSuksesActivity` ke `SuccessScreen.build()`; putuskan nasib layar lama di manifest.
