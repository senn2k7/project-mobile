# CATATAN_TAHAP.md — Arsip Ringkasan Sesi Pelajar Mode Institusi (Sesi 0 s.d. 7)

## 0. Peta Sesi Ringkas
- **Sesi 0**: Pemetaan peta layar & struktur navigasi Mode Pelajar Institusi.
- **Sesi 1**: Beranda Pelajar & Kelas Saya (XML, `PelajarBottomNavHelper`, Agenda Mendatang dinamis).
- **Sesi 2**: Detail Kelas Pelajar Institusi (XML, *Single Source of Truth* berbasis `kelasId`).
- **Sesi 3**: Tugas Pelajar, Detail Tugas, & Pengumpulan (XML, status tugas reaktif dari repository).
- **Sesi 4**: Kuis Pelajar (Detail Kuis, Mulai Kuis dengan *timer* tahan rotasi, Hasil Kuis).
- **Sesi 5**: Diskusi Kelas Pelajar (UI chat statis reaktif) & `ProfilPelajarRepository` terpisah (`uid = "pelajar_me"`).
- **Sesi 6**: Kelola AI Asisten Pelajar (UI chat AI, konteks dinamis, balasan placeholder).
- **Sesi 7**: Audit Final Menyeluruh (Validasi navigasi, singleton repository, orientasi portrait, zero default senyap).
- **Sesi Penyelarasan Gaya (Koreksi K1)**: Penambahan token warna & dimensi acuan Beranda Mandiri, penyelarasan `inst_bg_bottom_nav.xml` (putih polos tanpa border, elevation 8dp via dimen), serta update `PelajarBottomNavHelper.kt` & `PengajarBottomNavHelper.kt` menggunakan ikon outline `ic_nav_*`, label 11sp, dan layout WRAP_CONTENT.
- **Sesi Penyelarasan Gaya (Koreksi K2)**: Penyelarasan layout Beranda Pelajar Institusi (`activity_beranda_pelajar_institusi.xml`) sesuai token `ACUAN_BERANDA_MANDIRI.md` (Avatar 52dp, Header 20sp bold, Search Bar 52dp radius 14dp, Lonceng 44dp radius 22dp, Tile statistik icon box pastel dengan ikon berwarna, Chip "Lihat Semua" 13sp bold `#1D5EFF` pill `#E8F2FF`). Zero perubahan pada file Kotlin atau android:id / android:text.
- **Sesi Penyelarasan Gaya (Koreksi K4a)**: Pembaruan token dimensi tombol (14dp), input (12dp), height form (52dp), warna `inst_hint_input` (`#9AABC4`), update drawable radius `inst_bg_btn_primary.xml` (14dp), `inst_bg_btn_outline.xml` (14dp), `inst_bg_input.xml` (12dp), penambahan `inst_bg_bottom_nav_line.xml` (layer-list border top 1dp), serta penambahan dua gaya bottom nav pada `PelajarBottomNavHelper.kt` & `PengajarBottomNavHelper.kt` (Beranda: elevasi 8dp, padding 16/8/16/8dp; Tab lain: `inst_bg_bottom_nav_line`, elevasi 0f, padding 8/9/8/8dp). Zero perubahan pada tab, urutan, listener, atau layout XML.
- **Sesi Penyelarasan Gaya (Koreksi K4 - Layar "Kelas Saya" Pelajar Institusi)**: Penyelarasan gaya `activity_kelas_pelajar_institusi.xml` dan `item_kelas_pelajar.xml` menggunakan token warna/drawable `inst_` tanpa merubah atribut layout, padding, margin, textSize, weight, gravity, id, text, atau Kotlin. Ditambahkan drawable `inst_bg_box_r12.xml`, `inst_bg_chip_filter_active.xml`, `inst_bg_chip_filter_inactive.xml`, `inst_bg_progress_kelas.xml`, dan `inst_bg_card_kelas.xml`.
- **Sesi Penyelarasan Gaya (Koreksi K5 - Layar Detail Kelas Pelajar Institusi)**: Penyelarasan gaya `activity_detail_kelas_pelajar_institusi.xml`, `item_file_materi_pelajar.xml`, penambahan drawable `inst_bg_tab_bar.xml`, `inst_bg_btn_success.xml`, `inst_bg_badge_header.xml`, `inst_bg_chip_info.xml`, penambahan dimen `inst_radius_badge` (16dp) di `inst_dimens.xml`, serta penyesuaian radius avatar dosen di `DetailKelasPelajarInstitusiActivity.kt` menjadi 20. Sesuai acuan bagian 10 dengan zero perubahan id, text, urutan elemen, atau logika.
- **Sesi Penyelarasan Gaya (Koreksi K7 - Layar Detail Tugas & Tugas Berhasil Pelajar Institusi)**: Penyelarasan gaya `activity_detail_tugas_pelajar_institusi.xml`, `activity_tugas_berhasil_pelajar.xml`, dan `item_lampiran_tugas.xml` menggunakan token warna/drawable `inst_` (pembuatan drawable baru `inst_bg_icon_r14.xml` dan `inst_bg_success_circle.xml`), serta penyesuaian warna `window.statusBarColor` / `navigationBarColor` di `DetailTugasPelajarInstitusiActivity.kt` dan `TugasBerhasilPelajarActivity.kt`. Sesuai aturan ketat dengan zero diff pada atribut layout/margin/padding/textSize/id/text.
- **Sesi Penyelarasan Gaya (Koreksi K8 - Layar Diskusi Pelajar Institusi)**: Penyelarasan gaya `activity_diskusi_pelajar_institusi.xml`, `item_pesan_diskusi_saya.xml`, dan `item_pesan_diskusi_orang_lain.xml`, pembuatan drawable baru `inst_bg_avatar_soft.xml`, `inst_bg_chat_input.xml`, `inst_bg_send_oval.xml`, `inst_bg_bubble_other.xml`, penambahan dimen `inst_radius_chat_input` (24dp) di `inst_dimens.xml`, serta penyesuaian gaya di `DiskusiPelajarInstitusiActivity.kt` dan `PelajarDiskusiAdapter.kt`. *Catatan*: Layar Kuis Pelajar dilewati sesuai instruksi. Sesuai acuan dengan zero diff pada atribut tata letak/layout.
- Fitur Presensi sisi pelajar mode institusi dibatalkan; tab Presensi dihapus dari Detail Kelas pelajar.
- **Sesi Penyelarasan Gaya (Koreksi K9 - Layar Kelola AI Asisten Pelajar)**: Penyelarasan gaya `activity_kelola_ai_asisten_pelajar.xml`, `item_pesan_ai_bot.xml`, dan `item_pesan_ai_user.xml` menggunakan token warna/drawable `inst_` (pembuatan drawable baru `inst_bg_pastel_blue.xml`). Sesuai acuan dengan zero diff pada file Kotlin serta zero diff pada atribut tata letak/layout XML.
- K9b: chip saran AI Asisten pelajar dipindah ke atas kolom pesan, mengikuti mandiri.
- K9c: bottom nav ditambahkan di layar Kelola AI Asisten pelajar.
- K9d: penyelarasan detail Kelola AI Asisten pelajar institusi dengan AI Asisten pelajar mandiri (penghapusan opsi video, penyelarasan tombol kirim ic_send, tombol +, ikon konteks, avatar bot, dan penghapusan elevasi pembatas bawah).
- Batch 1 Fitur Aktivitas Pelajar Institusi: Pembuatan model `AktivitasPelajar`, interface/Empty/Fake repository `AktivitasPelajarRepository`, dan pendaftaran provider `provideAktivitasPelajarRepo()` di `PengajarRepositories.kt`.
- Tombol Buka Materi dihapus dari Detail Kelas pelajar institusi.
- Batch 2 Fitur Aktivitas Pelajar Institusi: Pembuatan logika murni (`AktivitasPelajarLogic.kt`) dan `AktivitasPelajarViewModel.kt` (termasuk `UiModel` dan `ViewModelFactory`).
- Batch 3 Fitur Aktivitas Pelajar Institusi: Pembuatan `AktivitasPelajarInstitusiActivity.kt`, `PelajarAktivitasAdapter.kt`, layout XML pendukung (`activity_aktivitas_pelajar_institusi.xml`, `item_aktivitas_group_header.xml`, `item_aktivitas_pelajar_institusi.xml`), drawable baru (`inst_bg_badge_neutral.xml`, `inst_bg_chip_status_muted.xml`, `inst_bg_tile_icon_red.xml`), dan string daya (`strings.xml`).

---

# CATATAN_TAHAP.md — Sesi 6: Kelola AI Asisten Pelajar (Selesai)

## 1. Status Selesai (Sesi 6)
- **Kelola AI Asisten Pelajar** (`KelolaAiAsistenPelajarActivity.kt`) telah selesai diimplementasikan menggunakan layout XML resmi (`activity_kelola_ai_asisten_pelajar.xml`) dan `PelajarChatAiAdapter` dengan 2 *ViewType* (bubble kanan untuk user, bubble kiri untuk bot).
- **Model PesanChatAi & ChatAiRepository**:
  - Model `PesanChatAi` ditambahkan, serta `ChatAiRepository` (interface + Empty + Fake dengan *Singleton* `by lazy` di `PengajarRepositoryProvider`).
- **Single Source of Truth untuk Konteks Belajar**:
  - `KelolaAiAsistenPelajarActivity` menerima `EXTRA_KELAS_ID` dan memanggil `kelasRepo.kelasById(kelasId)` untuk merender mata kuliah dan pertemuan secara dinamis. Jika dibuka dari tab AI langsung, merender `"Belum memilih materi"`.
- **Interaksi UI**:
  - Tombol lampiran (klip kertas) memunculkan *popup card* pilihan lampiran (Foto, Video, Dokumen, Ambil Foto, Pilih dari perangkat).
  - Tombol `+` (buat chat baru) dan tombol saran pertanyaan berfungsi dengan baik.
  - Balasan AI menggunakan placeholder natural (`"Maaf, aku belum bisa menjawab pertanyaan ini sekarang..."`).
- **Repository Configuration**:
  - `PengajarRepoConfig.useFakeData = false` (Default Empty Repository).

## 2. Definisi Selesai (Checklist BUG_DIKENAL.md)
a) **Build lancar**: Build sukses (`app:assembleDebug` passed).
b) **Jalur Navigasi**:
   - `MainActivity` -> `LoginActivity` -> `PilihPeranActivity` (Pelajar) -> `ModePembelajaranActivity` (Institusi) -> `BerandaPelajarInstitusiActivity` -> Detail Kelas -> Tombol `"Tanyakan Materi ke AI"` atau Tab AI (`PelajarBottomNavHelper`) -> `KelolaAiAsistenPelajarActivity`.
c) **Bukti Pencarian**: String data dummy steril dari file produksi non-Fake.
d) **Default Repository = Empty**: `PengajarRepoConfig.useFakeData = false`.
e) **CATATAN_TAHAP.md & BUG_DIKENAL.md diperbarui**.

## 3. TODO BESAR YANG BELUM DIKERJAKAN
### Fitur Presensi (belum dikerjakan - disengaja, menunggu desain Figma)
- Sisi Pengajar: tab "Presensi" di `PengajarDetailKelasActivity`, serta baris "Presensi Manual" dan "Presensi dengan QR Code" — masih placeholder tanpa aksi.
- Sisi Pelajar: tab "Presensi" di `DetailKelasPelajarInstitusiActivity` — masih placeholder tanpa aksi (jika sudah ada tab-nya) atau belum ada sama sekali.
- Belum ada model data, repository, atau desain Figma untuk presensi.
- Dikerjakan di sesi terpisah nanti, mengikuti pola kerja yang sama (Tahap 0 peta kondisi -> lapor -> eksekusi -> verifikasi manual -> audit).
