# STYLE_RENCANA_INSTITUSI.md — Rencana Penyelarasan Gaya UI Institusi ke Style Guide Mandiri (Revisi)

Dokumen ini berisi rencana pelaksanaan penyelarasan gaya visual seluruh layar Mode Institusi (Pengajar dan Pelajar) agar konsisten dengan token dan spesifikasi pada `STYLE_GUIDE_MANDIRI.md`.

---

## 1. Ringkasan Style Guide Mandiri (Maksimal 10 Baris)

1. **Latar Belakang**: Latar belakang seluruh layar menggunakan `#F5FAFF` (`UiKit.BG` — [UiKit.kt:34](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L34)).
2. **Warna Teks**: Teks utama/header Navy `#19365F` (`UiKit.NAVY` — [UiKit.kt:35](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L35)), teks sekunder/deskripsi Muted `#7186A5` (`UiKit.MUTED` — [UiKit.kt:36](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L36)).
3. **Aksen & Border**: Warna aksen utama Primary Blue `#1D5EFF` (`UiKit.PRIMARY` — [UiKit.kt:37](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L37)), garis tepi/stroke `1dp` solid `#DCE7F4` (`UiKit.BORDER` — [UiKit.kt:38](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L38)).
4. **Status Warna**: Sukses `#1FAF6E` (`UiKit.SUCCESS`), Peringatan `#FFA72C`, Bahaya/Terlambat `#FF4D6A` (`UiKit.DANGER`), Soft Blue `#E8F0FF` (`UiKit.SOFT` — [UiKit.kt:39](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L39)), Tab Inaktif `#EEF2F8` (`UiKit.DISABLED` — [UiKit.kt:44](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L44)).
5. **Tipografi**: Font Sans-Serif; Judul Layar `20sp` Bold (`UiKit.topBar` — [UiKit.kt:280](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L280)), Subjudul/Section `14sp–16sp` Bold, Teks Isi `13sp–14sp` Regular, Label `10sp–11.5sp`, Teks Tombol `16sp` Bold.
6. **Bentuk Kartu**: Sudut kartu daftar `12dp` ([ClassCards.kt:60](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassCards.kt#L60)), sudut wadah besar `16dp` ([UiKit.kt:170](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L170)), garis tepi `1dp` solid `#DCE7F4` tanpa bayangan (`cardElevation = 0dp`).
7. **Bentuk Tombol & Input**: Sudut tombol dan kolom input `10dp`, tinggi tombol utama `52dp` ([UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)), tinggi kolom input `48dp` ([UiKit.kt:340](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L340)).
8. **Chip & Dialog**: Chip / Badge berupa pill shape (`100dp` — [ClassUi.kt:15](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L15)), Bottom Sheet sudut atas membulat `20dp` ([ClassActionSheet.kt:20](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassActionSheet.kt#L20)).
9. **Bottom Navigation**: Mode Mandiri tidak memiliki bottom nav lima tab; `UiKit.bottomBar` (tombol aksi bawah — [UiKit.kt:300](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L300)) digunakan sebagai acuan visual border top `1dp` solid `#DCE7F4` latar putih.
10. **Zero Hardcoded Data**: Tidak ada data contoh (nama, angka, tanggal, status) di XML layout, `strings.xml`, atau kode UI.

---

## 2. Pemetaan Komponen & Resource `inst_`

Seluruh warna dan dimensi didaftarkan di `res/values/inst_colors.xml` dan `res/values/inst_dimens.xml`. Tidak ada nilai Hex atau Dp tinggi yang di-hardcode di dalam file drawable shape.

### A. Resource Nilai (`inst_colors.xml` & `inst_dimens.xml`)
- `inst_colors.xml`:
  - `inst_bg` = `#F5FAFF`
  - `inst_navy` = `#19365F`
  - `inst_muted` = `#7186A5`
  - `inst_primary` = `#1D5EFF`
  - `inst_border` = `#DCE7F4`
  - `inst_soft` = `#E8F0FF`
  - `inst_success` = `#1FAF6E`
  - `inst_success_soft` = `#E6F7EF`
  - `inst_danger` = `#FF4D6A`
  - `inst_danger_soft` = `#FFE9EC`
  - `inst_disabled` = `#EEF2F8`
  - `inst_warning` = `#FFA72C`
- `inst_dimens.xml`:
  - `inst_radius_card_list` = `12dp`
  - `inst_radius_card_large` = `16dp`
  - `inst_radius_btn_input` = `10dp`
  - `inst_radius_chip_pill` = `100dp`
  - `inst_radius_tab` = `10dp`
  - `inst_radius_bottom_sheet` = `20dp`
  - `inst_height_btn_primary` = `52dp`
  - `inst_height_input` = `48dp`
  - `inst_height_bottom_nav` = `70dp`

### B. Pemetaan Shape Drawable (`inst_*.xml`)
| Komponen UI | Status Resource | Nilai Token Target Mandiri |
| :--- | :--- | :--- |
| **Kartu Daftar (List Card)** | Buat `inst_bg_card_list.xml` | Latar `@color/inst_white`, Border `1dp @color/inst_border`, Corner `@dimen/inst_radius_card_list`. |
| **Wadah Besar (Container)** | Buat `inst_bg_card_large.xml` | Latar `@color/inst_white`, Border `1dp @color/inst_border`, Corner `@dimen/inst_radius_card_large`. |
| **Tombol Primer** | Buat `inst_bg_btn_primary.xml` | Latar `@color/inst_primary`, Corner `@dimen/inst_radius_btn_input`. |
| **Tombol Sekunder / Outline** | Buat `inst_bg_btn_outline.xml` | Latar `@color/inst_white`, Border `1dp @color/inst_border`, Corner `@dimen/inst_radius_btn_input`. |
| **Tombol Nonaktif / Disabled** | Buat `inst_bg_btn_disabled.xml` | Latar `@color/inst_disabled`, Corner `@dimen/inst_radius_btn_input`. |
| **Tombol Bahaya / Danger** | Buat `inst_bg_btn_danger.xml` | Latar `@color/inst_danger_soft`, Corner `@dimen/inst_radius_btn_input`. |
| **Chip / Badge Soft Blue** | Buat `inst_bg_chip_soft.xml` | Latar `@color/inst_soft`, Corner `@dimen/inst_radius_chip_pill`. |
| **Chip Sukses / Lulus** | Buat `inst_bg_chip_success.xml` | Latar `@color/inst_success_soft`, Corner `@dimen/inst_radius_chip_pill`. |
| **Chip Bahaya / Terlambat** | Buat `inst_bg_chip_danger.xml` | Latar `@color/inst_danger_soft`, Corner `@dimen/inst_radius_chip_pill`. |
| **Tab Aktif / Inaktif** | Buat `inst_bg_tab_active.xml` & `inst_bg_tab_inactive.xml` | Aktif: Latar `@color/inst_primary`, Corner `10dp`. Inaktif: Latar `@color/inst_disabled`, Corner `10dp`. |
| **Kolom Input / Search** | Buat `inst_bg_input.xml` | Latar `@color/inst_white`, Border `1dp @color/inst_border`, Corner `@dimen/inst_radius_btn_input`. |
| **Kartu Statistik** | Buat `inst_bg_stat_card.xml` | Latar `@color/inst_white`, Border `1dp @color/inst_border`, Corner `12dp`. |
| **Bottom Navigation** | Buat `inst_bg_bottom_nav.xml` | LayerDrawable: Latar `@color/inst_white`, Top Border `1dp @color/inst_border`. |
| **Bottom Sheet / Dialog** | Buat `inst_bg_bottom_sheet.xml` | Latar `@color/inst_white`, Top Corner `@dimen/inst_radius_bottom_sheet` (`20dp`). |
| **Chat Bubble User & Bot** | Buat `inst_bg_chat_user.xml` & `inst_bg_chat_bot.xml` | User: `@color/inst_primary`, Corner `12dp`. Bot: `@color/inst_soft`, Corner `12dp`. |

---

## 3. Analisis Layar Pengajar Terprogram

Berikut adalah layar Pengajar Institusi yang komponen UI-nya dibangun murni secara terprogram dalam kode Kotlin (tanpa file XML layout utama terpisah):

1. **`PengajarBuatKuisActivity.kt`**:
   - *Status*: UI dibangun terprogram menggunakan `ScrollView`, `LinearLayout`, `TextView`, `EditText`.
   - *Baris Gaya Yang Diubah*:
     - `PengajarBuatKuisActivity.kt:69,70,168`: `Color.rgb(245, 250, 255)` -> `UiKit.BG` (`#F5FAFF`).
     - `PengajarBuatKuisActivity.kt:184,192,200`: `Color.rgb(25, 54, 95)` -> `UiKit.NAVY` (`#19365F`).
     - `PengajarBuatKuisActivity.kt:230,247,266,286,323,350,375`: `UiKit.rounded(..., Color.WHITE, 12, Color.parseColor("#DCE7F4"))` -> `UiKit.rounded(..., Color.WHITE, 10, UiKit.BORDER)`.
     - `PengajarBuatKuisActivity.kt:448`: Tombol simpan `UiKit.rounded(..., Color.parseColor("#1D5EFF"), 12)` -> `UiKit.primaryButton` / `UiKit.rounded(..., UiKit.PRIMARY, 10)`.
   - *Jaminan*: Seluruh panggilan ViewModel (`viewModel.simpanKuis`), event listener, dan logika kuis **TETAP SAMA 100% UNTOUCHED**.

2. **`PengajarTambahKontenActivity.kt`**:
   - *Status*: UI dibangun terprogram untuk form tambah materi/tugas.
   - *Baris Gaya Yang Diubah*:
     - `PengajarTambahKontenActivity.kt:45,46`: `window.statusBarColor` / `navigationBarColor` -> `UiKit.BG`.
     - `PengajarTambahKontenActivity.kt:120`: Tombol simpan -> `UiKit.primaryButton` (Height `52dp`, Corner `10dp`).
   - *Jaminan*: Logika penambahan materi/tugas, input listener, dan repository calls **TETAP SAMA 100% UNTOUCHED**.

3. **`PengajarNilaiHasilKuisActivity.kt`**:
   - *Status*: UI dibangun terprogram untuk rekap nilai kuis.
   - *Baris Gaya Yang Diubah*:
     - `PengajarNilaiHasilKuisActivity.kt:35,36`: Latar belakang -> `UiKit.BG`.
     - `PengajarNilaiHasilKuisActivity.kt:160,185`: Teks warna -> `UiKit.NAVY` & `UiKit.MUTED`.
     - `PengajarNilaiHasilKuisActivity.kt:210`: Kartu rekap -> `UiKit.card` (`#FFFFFF`, Corner `16dp`, Border `#DCE7F4`).
   - *Jaminan*: ViewModel, StateFlow collection, dan navigasi detail hasil **TETAP SAMA 100% UNTOUCHED**.

4. **`PengajarDetailHasilKuisActivity.kt`**:
   - *Status*: UI dibangun terprogram untuk detail pengerjaan kuis tiap pelajar.
   - *Baris Gaya Yang Diubah*:
     - `PengajarDetailHasilKuisActivity.kt:43,44`: Latar belakang -> `UiKit.BG`.
     - `PengajarDetailHasilKuisActivity.kt:144,210`: `UiKit.rounded(..., Color.WHITE, 16)` -> `UiKit.card` (Corner `16dp`, Border `#DCE7F4`).
   - *Jaminan*: Pemrosesan soal, jawaban, dan skor **TETAP SAMA 100% UNTOUCHED**.

5. **`PengajarSuksesActivity.kt`**:
   - *Status*: UI dibangun terprogram mengadaptasi layar sukses reusable (`SuccessScreen.kt`).
   - *Baris Gaya Yang Diubah*:
     - `PengajarSuksesActivity.kt:30,31`: Latar belakang -> `UiKit.BG`.
     - `PengajarSuksesActivity.kt:94-96`: Menggunakan token `SuccessScreen.build` (Checkmark `96dp` `#1FAF6E`, Title `22sp` Bold `#19365F`).
   - *Jaminan*: Intent extra, data summary, dan event listener tombol **TETAP SAMA 100% UNTOUCHED**.

---

## 4. Tabel Rencana Per Layar (Sisi Pelajar & Pengajar)

### A. Sisi Pelajar Institusi

| Layar | Elemen | Nilai Saat Ini (File:Baris) | Nilai Target (Token Guide) | File Yang Diubah | Catatan / Tafsiran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Beranda Pelajar** | Latar Belakang | `#F7FBFF` (`activity_beranda_pelajar_institusi.xml:7`) | `@color/inst_bg` (`#F5FAFF`) | `activity_beranda_pelajar_institusi.xml` | Penyelarasan warna latar |
| | Kartu Statistik | `70dp` (`activity_beranda_pelajar_institusi.xml:120`) | `inst_bg_stat_card.xml` (Corner `12dp`, Border `1dp`) | `activity_beranda_pelajar_institusi.xml` | Penyelarasan border & padding |
| | Kartu Kelas | `@drawable/bg_beranda_pelajar_card` (`activity_beranda_pelajar_institusi.xml:132`) | `inst_bg_card_list.xml` (Corner `12dp`) | `item_kelas_pelajar.xml` | Menggunakan resource `inst_` |
| | Banner AI | `@drawable/bg_beranda_pelajar_ai_banner` (`activity_beranda_pelajar_institusi.xml:365`) | `inst_bg_btn_primary.xml` (Latar `#1D5EFF`, Corner `12dp`) | `activity_beranda_pelajar_institusi.xml` | TAFSIRAN: Beranda AI Banner |
| | Bottom Nav | `PelajarBottomNavHelper.kt:20` | `inst_bg_bottom_nav.xml` (Height `70dp`, Top Border `1dp`) | `PelajarBottomNavHelper.kt` | Penyelarasan border & warna aktif `#1D5EFF` |
| **Kelas Pelajar** | Header Title | `24sp` bold (`activity_kelas_pelajar_institusi.xml:21`) | `20sp` bold `#19365F` (`UiKit.topBar`) | `activity_kelas_pelajar_institusi.xml` | Penyelarasan top bar |
| | Input Search | `@drawable/bg_kelas_pelajar_search` (`activity_kelas_pelajar_institusi.xml:41`) | `inst_bg_input.xml` (Height `48dp`, Corner `10dp`) | `activity_kelas_pelajar_institusi.xml` | Penyelarasan input |
| | Filter Chips | `@drawable/bg_kelas_pelajar_tab_active` (`activity_kelas_pelajar_institusi.xml:95`) | `inst_bg_tab_active.xml` & `inst_bg_tab_inactive.xml` | `activity_kelas_pelajar_institusi.xml` | Penyelarasan tab |
| | Kartu Kelas List | `@drawable/bg_beranda_pelajar_card` (`item_kelas_pelajar.xml:15`) | `inst_bg_card_list.xml` (Corner `12dp`) | `item_kelas_pelajar.xml` | Penyelarasan kartu |
| **Detail Kelas Pelajar** | Main Card | `@drawable/bg_detail_kelas_pelajar_card` (`activity_detail_kelas_pelajar_institusi.xml:74`) | `inst_bg_card_large.xml` (Corner `16dp`) | `activity_detail_kelas_pelajar_institusi.xml` | Penyelarasan container utama |
| | Icon Box | `54dp x 54dp` (`activity_detail_kelas_pelajar_institusi.xml:88`) | `48dp x 48dp` (Corner `12dp`, `#1D5EFF`) | `activity_detail_kelas_pelajar_institusi.xml` | TAFSIRAN: Badge ikon kelas |
| | Tabs Bar | `@drawable/bg_detail_kelas_pelajar_tab_bar` (`activity_detail_kelas_pelajar_institusi.xml:188`) | `inst_bg_tab_active.xml` & `inst_bg_tab_inactive.xml` | `activity_detail_kelas_pelajar_institusi.xml` | Penyelarasan tab bar |
| | File Item | `@drawable/bg_detail_kelas_pelajar_file_card` (`item_file_materi_pelajar.xml:15`) | `inst_bg_card_list.xml` (Corner `12dp`) | `item_file_materi_pelajar.xml` | Penyelarasan item file |
| | Tombol Aksi | `@drawable/bg_detail_kelas_pelajar_btn_primary` (`activity_detail_kelas_pelajar_institusi.xml:374`) | `inst_bg_btn_primary.xml` & `inst_bg_btn_outline.xml` | `activity_detail_kelas_pelajar_institusi.xml` | Penyelarasan tinggi tombol `52dp` |
| **Tugas Pelajar** | Filter Tabs | `@drawable/bg_tugas_pelajar_tab_active` (`activity_tugas_pelajar_institusi.xml:70`) | `inst_bg_tab_active.xml` & `inst_bg_tab_inactive.xml` | `activity_tugas_pelajar_institusi.xml` | Penyelarasan tab |
| | Kartu Tugas | `@drawable/bg_tugas_pelajar_card` (`item_tugas_pelajar_institusi.xml:15`) | `inst_bg_card_list.xml` (Corner `12dp`) | `item_tugas_pelajar_institusi.xml` | Penyelarasan kartu tugas |
| | Status Badge | `@drawable/bg_tugas_pelajar_badge_red` (`item_tugas_pelajar_institusi.xml:100`) | `inst_bg_chip_danger.xml`, `inst_bg_chip_soft.xml`, `inst_bg_chip_success.xml` | `item_tugas_pelajar_institusi.xml` | TAFSIRAN: Badge status tugas |
| **Detail Tugas Pelajar** | Card Container | `CardView` elevation 1dp (`activity_detail_tugas_pelajar_institusi.xml:35`) | `inst_bg_card_large.xml` (Corner `16dp`) | `activity_detail_tugas_pelajar_institusi.xml` | Penyelarasan container |
| | Form Input | `EditText` (`activity_detail_tugas_pelajar_institusi.xml:70`) | `inst_bg_input.xml` (Height `48dp`, Corner `10dp`) | `activity_detail_tugas_pelajar_institusi.xml` | Penyelarasan input jawaban |
| | Tombol Kumpul | `TextView` (`activity_detail_tugas_pelajar_institusi.xml:90`) | `inst_bg_btn_primary.xml` (Height `52dp`, Corner `10dp`) | `activity_detail_tugas_pelajar_institusi.xml` | Penyelarasan tombol |
| **Tugas Berhasil** | Success Badge | `ImageView` (`activity_tugas_berhasil_pelajar.xml:25`) | Circle `#1FAF6E` `96dp x 96dp` (`SuccessScreen.kt`) | `activity_tugas_berhasil_pelajar.xml` | Penyelarasan screen sukses |
| **Detail Kuis Pelajar** | Info Card | `CardView` (`activity_detail_kuis_pelajar_institusi.xml:35`) | `inst_bg_card_large.xml` (Corner `16dp`) | `activity_detail_kuis_pelajar_institusi.xml` | Penyelarasan container kuis |
| **Mulai Kuis Pelajar** | Timer Bar | `LinearLayout` (`activity_mulai_kuis_pelajar.xml:25`) | `inst_bg_card_list.xml` (Corner `12dp`) | `activity_mulai_kuis_pelajar.xml` | Penyelarasan bar timer kuis |
| | Option Items | `@drawable/bg_stat_blue` (`item_opsi_jawaban_pelajar.xml:15`) | `inst_bg_card_list.xml` & `inst_bg_chip_soft.xml` | `item_opsi_jawaban_pelajar.xml` | Penyelarasan opsi kuis |
| **Hasil Kuis Pelajar** | Score Badge | `TextView` (`activity_hasil_kuis_pelajar.xml:30`) | `inst_bg_card_large.xml` (Text `22sp` Bold `#19365F`) | `activity_hasil_kuis_pelajar.xml` | Penyelarasan skor kuis |
| **Diskusi Pelajar** | Message Bubbles | `item_pesan_diskusi_saya.xml:12` & `item_pesan_diskusi_orang_lain.xml:12` | `inst_bg_chat_user.xml` & `inst_bg_chat_bot.xml` | `item_pesan_diskusi_saya.xml` & `item_pesan_diskusi_orang_lain.xml` | Penyelarasan bubble chat |
| | Input Chat Bar | `activity_diskusi_pelajar_institusi.xml:80` | `inst_bg_input.xml` (Height `48dp`, Corner `10dp`) | `activity_diskusi_pelajar_institusi.xml` | Penyelarasan bar input chat |
| **Kelola AI Pelajar** | Chat Bubbles | `item_pesan_ai_user.xml:10` & `item_pesan_ai_bot.xml:10` | `inst_bg_chat_user.xml` & `inst_bg_chat_bot.xml` | `item_pesan_ai_user.xml` & `item_pesan_ai_bot.xml` | Penyelarasan bubble AI |
| | Attachment Popup | `activity_kelola_ai_asisten_pelajar.xml:120` | `inst_bg_bottom_sheet.xml` (Top Corner `20dp`) | `activity_kelola_ai_asisten_pelajar.xml` | TAFSIRAN: Popup lampiran AI |

### B. Sisi Pengajar Institusi

| Layar | Elemen | Nilai Saat Ini (File:Baris) | Nilai Target (Token Guide) | File Yang Diubah | Catatan / Tafsiran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Beranda Pengajar** | Latar Belakang | `#F5FAFF` (`activity_pengajar_beranda.xml:7`) | `@color/inst_bg` (`#F5FAFF`) | `activity_pengajar_beranda.xml` | Sudah sesuai token |
| | Kartu Statistik | `CardView` (`activity_pengajar_beranda.xml:35`) | `inst_bg_stat_card.xml` (Corner `12dp`) | `activity_pengajar_beranda.xml` | Penyelarasan kartu statistik |
| | Bottom Nav | `PengajarBottomNavHelper.kt:20` | `inst_bg_bottom_nav.xml` (Height `70dp`, Top Border `1dp`) | `ui/pengajar/institusi/PengajarBottomNavHelper.kt` | Penyelarasan border top & warna aktif `#1D5EFF` |
| **Kelas Saya Pengajar**| Header Title | `TextView` (`activity_pengajar_kelas_saya.xml:20`) | `20sp` bold `#19365F` (`UiKit.topBar`) | `activity_pengajar_kelas_saya.xml` | Penyelarasan top bar |
| | Kartu Kelas List | `item_kelas_pengajar.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_kelas_pengajar.xml` | Penyelarasan kartu kelas pengajar |
| **Detail Kelas Pengajar**| Main Card | `CardView` (`activity_pengajar_detail_kelas.xml:40`) | `inst_bg_card_large.xml` (Corner `16dp`) | `activity_pengajar_detail_kelas.xml` | Penyelarasan container utama |
| | Materi Item | `item_materi_pengajar.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_materi_pengajar.xml` | Penyelarasan item materi |
| **Tambah Konten** | Form Programmatic | `PengajarTambahKontenActivity.kt:120` | `inst_bg_btn_primary.xml` & `inst_bg_input.xml` | `ui/pengajar/institusi/PengajarTambahKontenActivity.kt` | Penyelarasan form terprogram |
| **Tugas Pengajar** | Kartu Tugas | `item_tugas_pengajar.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_tugas_pengajar.xml` | Penyelarasan kartu tugas pengajar |
| **Detail Tugas Pengajar**| Container | `CardView` (`activity_pengajar_detail_tugas.xml:35`) | `inst_bg_card_large.xml` (Corner `16dp`) | `activity_pengajar_detail_tugas.xml` | Penyelarasan container |
| | Lampiran Item | `item_lampiran_tugas.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_lampiran_tugas.xml` | Penyelarasan item lampiran |
| **Pengumpulan Tugas** | List Item Sudah | `item_pengumpulan_sudah.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_pengumpulan_sudah.xml` | Penyelarasan item sudah kumpul |
| | List Item Belum | `item_pengumpulan_belum.xml:10` | `inst_bg_card_list.xml` (Corner `12dp`) | `item_pengumpulan_belum.xml` | Penyelarasan item belum kumpul |
| **Buat Kuis Pengajar** | Form Programmatic | `PengajarBuatKuisActivity.kt:230,448` | `inst_bg_btn_primary.xml` & `inst_bg_input.xml` | `ui/pengajar/institusi/PengajarBuatKuisActivity.kt` | Penyelarasan form kuis terprogram |
| **Nilai Hasil Kuis** | Programmatic UI | `PengajarNilaiHasilKuisActivity.kt:210` | `inst_bg_card_large.xml` (Corner `16dp`) | `ui/pengajar/institusi/PengajarNilaiHasilKuisActivity.kt` | Penyelarasan rekap kuis |
| **Detail Hasil Kuis** | Programmatic UI | `PengajarDetailHasilKuisActivity.kt:144` | `inst_bg_card_large.xml` (Corner `16dp`) | `ui/pengajar/institusi/PengajarDetailHasilKuisActivity.kt` | Penyelarasan detail hasil kuis |
| **Pengajar Sukses** | Programmatic UI | `PengajarSuksesActivity.kt:94` | `SuccessScreen.build` (`#1FAF6E` `96dp`) | `ui/pengajar/institusi/PengajarSuksesActivity.kt` | Penyelarasan screen sukses pengajar |

---

## 5. Layar Yang Dikeluarkan / Pengecualian Resmi
- **`activity_buat_kelas.xml` & `activity_kelas_berhasil.xml`**: Dikeluarkan dari seluruh batch institusi karena dipakai oleh alur Mandiri Pengajar (`BuatKelasActivity.kt` & `KelasBerhasilActivity.kt`). Dicatat sebagai **"Layar Bersama / Mandiri — Tidak Diubah"**.

---

## 6. Usulan 5 Batch Pengerjaan (Maksimal 10 File Per Batch)

### BATCH 1 — Fondasi Values `inst_`, Drawables Shape, & Bottom Nav Helpers (10 File)
1. `app/src/main/res/values/inst_colors.xml`
2. `app/src/main/res/values/inst_dimens.xml`
3. `app/src/main/res/drawable/inst_bg_card_list.xml`
4. `app/src/main/res/drawable/inst_bg_card_large.xml`
5. `app/src/main/res/drawable/inst_bg_btn_primary.xml`
6. `app/src/main/res/drawable/inst_bg_btn_outline.xml`
7. `app/src/main/res/drawable/inst_bg_input.xml`
8. `app/src/main/res/drawable/inst_bg_bottom_nav.xml`
9. `app/src/main/java/com/example/projectmobile/PelajarBottomNavHelper.kt`
10. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarBottomNavHelper.kt`

### BATCH 2 — Layar Beranda Pelajar & Pengajar Institusi (2 File)
1. `app/src/main/res/layout/activity_beranda_pelajar_institusi.xml`
2. `app/src/main/res/layout/activity_pengajar_beranda.xml`

### BATCH 3 — Layar Pelajar Institusi (Kelas, Detail Kelas, Tugas, Detail Tugas, Sukses Tugas) (8 File)
1. `app/src/main/res/layout/activity_kelas_pelajar_institusi.xml`
2. `app/src/main/res/layout/item_kelas_pelajar.xml`
3. `app/src/main/res/layout/activity_detail_kelas_pelajar_institusi.xml`
4. `app/src/main/res/layout/item_file_materi_pelajar.xml`
5. `app/src/main/res/layout/activity_tugas_pelajar_institusi.xml`
6. `app/src/main/res/layout/item_tugas_pelajar_institusi.xml`
7. `app/src/main/res/layout/activity_detail_tugas_pelajar_institusi.xml`
8. `app/src/main/res/layout/activity_tugas_berhasil_pelajar.xml`

### BATCH 4 — Layar Pelajar Institusi (Kuis, Diskusi & AI Asisten) (10 File)
1. `app/src/main/res/layout/activity_detail_kuis_pelajar_institusi.xml`
2. `app/src/main/res/layout/activity_mulai_kuis_pelajar.xml`
3. `app/src/main/res/layout/item_opsi_jawaban_pelajar.xml`
4. `app/src/main/res/layout/activity_hasil_kuis_pelajar.xml`
5. `app/src/main/res/layout/activity_diskusi_pelajar_institusi.xml`
6. `app/src/main/res/layout/item_pesan_diskusi_saya.xml`
7. `app/src/main/res/layout/item_pesan_diskusi_orang_lain.xml`
8. `app/src/main/res/layout/activity_kelola_ai_asisten_pelajar.xml`
9. `app/src/main/res/layout/item_pesan_ai_bot.xml`
10. `app/src/main/res/layout/item_pesan_ai_user.xml`

### BATCH 5 — Layar Pengajar Institusi (Kelas Saya, Detail Kelas, Tambah Konten, Tugas, Detail Tugas, Pengumpulan, Buat Kuis, Nilai Hasil Kuis, Detail Hasil Kuis, Sukses) (10 File)
1. `app/src/main/res/layout/activity_pengajar_kelas_saya.xml`
2. `app/src/main/res/layout/item_kelas_pengajar.xml`
3. `app/src/main/res/layout/activity_pengajar_detail_kelas.xml`
4. `app/src/main/res/layout/item_materi_pengajar.xml`
5. `app/src/main/res/layout/activity_pengajar_tugas.xml`
6. `app/src/main/res/layout/item_tugas_pengajar.xml`
7. `app/src/main/res/layout/activity_pengajar_detail_tugas.xml` & `item_lampiran_tugas.xml`
8. `app/src/main/res/layout/activity_pengajar_pengumpulan_tugas.xml` & `item_pengumpulan_sudah.xml` & `item_pengumpulan_belum.xml`
9. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarBuatKuisActivity.kt` & `PengajarTambahKontenActivity.kt`
10. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarNilaiHasilKuisActivity.kt` & `PengajarDetailHasilKuisActivity.kt` & `PengajarSuksesActivity.kt`
