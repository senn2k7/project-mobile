# AUDIT_HASIL.md — Laporan Audit Read-Only Aplikasi TemanStudi (Pengajar & Pelajar Mode Institusi)

## 1. Ringkasan Temuan Audit
| Sisi / Kategori | KRITIS | SEDANG | RINGAN | Total |
| :--- | :---: | :---: | :---: | :---: |
| **Sisi Pengajar** | 2 | 3 | 2 | 7 |
| **Sisi Pelajar** | 2 | 3 | 1 | 6 |
| **Batas Antar Sisi / Common** | 1 | 3 | 1 | 5 |
| **TOTAL** | **5** | **9** | **4** | **18** |

---

## 2. Peta Kepemilikan File

### DAFTAR_PENGAJAR (Hanya Dipakai Alur Pengajar Institusi)
- `app/src/main/java/com/example/projectmobile/BuatKelasActivity.kt`
- `app/src/main/java/com/example/projectmobile/BuatKuisActivity.kt`
- `app/src/main/java/com/example/projectmobile/HasilKuisPengajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/KelasMandiriPengajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/KelolaKelasActivity.kt`
- `app/src/main/java/com/example/projectmobile/LengkapiProfilPengajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/NilaiHasilKuisActivity.kt`
- `app/src/main/java/com/example/projectmobile/NilaiPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/PenilaianTugasActivity.kt`
- `app/src/main/java/com/example/projectmobile/PresensiManualActivity.kt`
- `app/src/main/java/com/example/projectmobile/PresensiPengajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/TambahKontenActivity.kt`
- `app/src/main/java/com/example/projectmobile/TeacherClassStore.kt`
- `app/src/main/java/com/example/projectmobile/TugasMandiriPengajarActivity.kt`
- Semua file di `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/`:
  - `PengajarBerandaActivity.kt`, `PengajarBerandaViewModel.kt`, `PengajarBottomNavHelper.kt`, `PengajarBuatKuisActivity.kt`, `PengajarDetailHasilKuisActivity.kt`, `PengajarDetailKelasActivity.kt`, `PengajarDetailTugasActivity.kt`, `PengajarFakeRepositories.kt`, `PengajarFormViewModel.kt`, `PengajarHasilKuisViewModels.kt`, `PengajarKelasAdapter.kt`, `PengajarKelasSayaActivity.kt`, `PengajarKelasSayaViewModel.kt`, `PengajarKuisViewModel.kt`, `PengajarLampiranAdapter.kt`, `PengajarMateriAdapter.kt`, `PengajarModel.kt`, `PengajarNilaiHasilKuisActivity.kt`, `PengajarPengumpulanAdapters.kt`, `PengajarPengumpulanTugasActivity.kt`, `PengajarRepoConfig.kt`, `PengajarRepositories.kt`, `PengajarSuksesActivity.kt`, `PengajarTambahKontenActivity.kt`, `PengajarTugasAdapter.kt`, `PengajarUtils.kt`, `PengajarViewModels.kt`

### DAFTAR_PELAJAR (Hanya Dipakai Alur Pelajar Institusi / Mandiri)
- `app/src/main/java/com/example/projectmobile/BerandaPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/DetailKelasPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/DetailKuisPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/DetailTugasPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/DiskusiPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/HasilKuisPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/KelasPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/KelolaAiAsistenPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/KuisPengerjaanViewModel.kt`
- `app/src/main/java/com/example/projectmobile/LengkapiProfilPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/MulaiKuisPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/PelajarBottomNavHelper.kt`
- `app/src/main/java/com/example/projectmobile/PelajarChatAiAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PelajarDiskusiAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PelajarFileMateriAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PelajarKelasAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PelajarKelasUiModel.kt`
- `app/src/main/java/com/example/projectmobile/PelajarOpsiAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PelajarSession.kt`
- `app/src/main/java/com/example/projectmobile/PelajarTugasAdapter.kt`
- `app/src/main/java/com/example/projectmobile/PencarianPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/PresensiPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/TugasBerhasilPelajarActivity.kt`
- `app/src/main/java/com/example/projectmobile/TugasPelajarInstitusiActivity.kt`
- File Pelajar Mandiri / Legacy:
  - `AiAsistenMandiriActivity.kt`, `DetailHasilKuisActivity.kt`, `DetailKelasPelajarActivity.kt`, `DetailKuisMandiriActivity.kt`, `DetailTugasPelajarActivity.kt`, `HasilKuisMandiriActivity.kt`, `JoinedClassStore.kt`, `KuisPelajarMandiriActivity.kt`, `MulaiKuisMandiriActivity.kt`, `PengumpulanTugasActivity.kt`, `TugasPelajarActivity.kt`

### DAFTAR_BERSAMA (Dipakai Kedua Alur / Sistem Umum)
- `AgendaStore.kt`, `AiAssistantActivity.kt`, `AiEngine.kt`, `AttendanceStore.kt`, `BantuanActivity.kt`, `ClassActionSheet.kt`, `ClassCards.kt`, `ClassStore.kt`, `ClassUi.kt`, `CloudinaryUploader.kt`, `DaftarKelasActivity.kt`, `DetailKelasActivity.kt`, `DetailMateriActivity.kt`, `DetailTugasActivity.kt`, `DiscussionStore.kt`, `DiskusiActivity.kt`, `DiskusiKelasActivity.kt`, `EditProfilActivity.kt`, `FirebaseAuthManager.kt`, `FirebaseManager.kt`, `ForgotPasswordActivity.kt`, `GabungKelasActivity.kt`, `GoogleLoginRecovery.kt`, `HomeActivity.kt`, `InformasiInstitusiActivity.kt`, `KeamananActivity.kt`, `KebijakanPrivasiActivity.kt`, `KelasBerhasilActivity.kt`, `KelasSayaActivity.kt`, `KeluarActivity.kt`, `KuisBerhasilActivity.kt`, `LoginActivity.kt`, `LoginEmailHistory.kt`, `MainActivity.kt`, `MateriStorageApi.kt`, `ModePembelajaran.kt`, `NotifikasiActivity.kt`, `OnboardingActivity.kt`, `PilihPeranActivity.kt`, `PresensiBerhasilActivity.kt`, `ProfilDraftManager.kt`, `ProfilMenuActivity.kt`, `ProfilSayaActivity.kt`, `ProfileStore.kt`, `QuizAttachment.kt`, `QuizImport.kt`, `QuizStore.kt`, `RegisterActivity.kt`, `SuccessScreen.kt`, `TampilanActivity.kt`, `TaskStore.kt`, `TemanStudiApp.kt`, `TentangActivity.kt`, `TugasActivity.kt`, `TugasBerhasilActivity.kt`, `UiKit.kt`, `UserPrefs.kt`

---

## 3. Jalur Navigasi Lengkap

### Jalur Navigasi Pengajar Institusi
1. `MainActivity` -> `LoginActivity` -> `PilihPeranActivity` (Pengajar) -> `ModePembelajaranActivity` (Institusi) -> `PengajarBerandaActivity`
2. **Beranda Pengajar**: `PengajarBerandaActivity`
   - Tab "Beranda": `PengajarBerandaActivity`
   - Tab "Kelas": `PengajarKelasSayaActivity`
   - Tab "Tugas": `PengajarDetailTugasActivity`
   - Tab "AI": `AiAssistantActivity`
   - Tab "Profil": `ProfilMenuActivity`
3. **Kelas Pengajar**: `PengajarKelasSayaActivity`
   - Klik Kartu Kelas -> `PengajarDetailKelasActivity`
   - Tombol "Buat Kelas" -> `BuatKelasActivity` -> `PengajarSuksesActivity`
4. **Detail Kelas Pengajar**: `PengajarDetailKelasActivity`
   - Tab "Materi" -> "Tambah Materi" -> `PengajarTambahKontenActivity` -> `PengajarSuksesActivity`
   - Tab "Tugas" -> "Buat Tugas" -> `PengajarTambahKontenActivity` -> `PengajarSuksesActivity` -> Detail Tugas -> `PengajarPengumpulanTugasActivity`
   - Tab "Kuis" -> "Buat Kuis" -> `PengajarBuatKuisActivity` -> `PengajarSuksesActivity` -> Detail Kuis/Hasil -> `PengajarNilaiHasilKuisActivity` -> `PengajarDetailHasilKuisActivity`
   - Tab "Diskusi": Placeholder (`DiskusiActivity`)
   - Tab "Presensi": Placeholder (`PresensiManualActivity`)
5. **Profil Pengajar**: `ProfilMenuActivity` -> `ProfilSayaActivity` -> `EditProfilActivity` / `KeamananActivity` / `NotifikasiActivity` / `InformasiInstitusiActivity` / `KeluarActivity`

### Jalur Navigasi Pelajar Institusi
1. `MainActivity` -> `LoginActivity` -> `PilihPeranActivity` (Pelajar) -> `ModePembelajaranActivity` (Institusi) -> `BerandaPelajarInstitusiActivity`
2. **Beranda Pelajar**: `BerandaPelajarInstitusiActivity`
   - Tab "Beranda": `BerandaPelajarInstitusiActivity`
   - Tab "Kelas": `KelasPelajarInstitusiActivity`
   - Tab "AI": `KelolaAiAsistenPelajarActivity`
   - Tab "Aktivitas": `TugasPelajarInstitusiActivity`
   - Tab "Profil": `ProfilMenuActivity`
   - Kartu Preview Kelas -> `DetailKelasPelajarInstitusiActivity`
   - Banner AI "Mulai Bertanya" -> `KelolaAiAsistenPelajarActivity`
3. **Kelas Pelajar**: `KelasPelajarInstitusiActivity`
   - Kartu Kelas -> `DetailKelasPelajarInstitusiActivity`
4. **Detail Kelas Pelajar**: `DetailKelasPelajarInstitusiActivity`
   - Tab "Materi": List File Materi (`PelajarFileMateriAdapter`)
   - Tab "Tugas": `TugasPelajarInstitusiActivity`
   - Tab "Kuis": `DetailKuisPelajarInstitusiActivity`
   - Tab "Diskusi": `DiskusiPelajarInstitusiActivity`
   - Tab "Presensi": Placeholder Toast TODO
   - Tombol "Tanyakan Materi ke AI": `KelolaAiAsistenPelajarActivity`
5. **Kuis Pelajar**: `DetailKuisPelajarInstitusiActivity` -> `MulaiKuisPelajarActivity` -> `HasilKuisPelajarActivity`
6. **Tugas Pelajar**: `TugasPelajarInstitusiActivity` -> `DetailTugasPelajarInstitusiActivity` -> `TugasBerhasilPelajarActivity`
7. **AI Asisten Pelajar**: `KelolaAiAsistenPelajarActivity`
8. **Profil Pelajar**: `ProfilMenuActivity` -> `ProfilSayaActivity` -> `EditProfilActivity` / `KeamananActivity` / `KeluarActivity`

---

## 4. Bukti Pencarian Teks Dummy

| Kata / Teks Dummy | File : Baris | Keputusan / Evaluasi |
| :--- | :--- | :--- |
| `"Membuat UI Login Android"` | `PengajarFakeRepositories.kt:212` | **BOLEH** (File Fake) |
| `"Membuat UI Login Android"` | `DetailTugasPelajarInstitusiActivity.kt:47` | **PELANGGARAN** (Hardcoded fallback di non-Fake code) |
| `"Membuat UI Login Android"` | `TugasBerhasilPelajarActivity.kt:21` | **PELANGGARAN** (Hardcoded fallback di non-Fake code) |
| `"Membuat UI Login Android"` | `res/layout/activity_pengajar_detail_tugas.xml:110` | **PELANGGARAN** (Hardcoded `android:text` data di layout) |
| `"Pemrograman Mobile"` | `PengajarFakeRepositories.kt:37` | **BOLEH** (File Fake) |
| `"Pemrograman Mobile"` | `PelajarTugasAdapter.kt:47` | **PELANGGARAN** (Hardcoded data di Adapter) |
| `"Pemrograman Mobile"` | `TugasPelajarInstitusiActivity.kt:71` | **PELANGGARAN** (Hardcoded intent extra di Activity) |
| `"Pemrograman Mobile"` | `res/layout/activity_pengajar_detail_kelas.xml:111` | **PELANGGARAN** (Hardcoded `android:text` data di layout) |
| `"Sistem Cerdas"` | `PengajarFakeRepositories.kt:53,442` | **BOLEH** (File Fake) |
| `"Sistem Cerdas"` | `DetailKuisPelajarInstitusiActivity.kt:29` | **PELANGGARAN** (Hardcoded fallback di non-Fake code) |
| `"Sistem Cerdas"` | `MulaiKuisPelajarActivity.kt:50` | **PELANGGARAN** (Hardcoded fallback di non-Fake code) |
| `"Basis Data"` | `PengajarFakeRepositories.kt:69` | **BOLEH** (File Fake) |
| `"Budi"` / `"teacher_budi"` | `PengajarFakeRepositories.kt:13,45,61,77` | **BOLEH** (File Fake) |
| `"pelajar_me"` | `PengajarFakeRepositories.kt:24,316` | **BOLEH** (File Fake) |
| `"pelajar_me"` | `PelajarSession.kt:10` | **BOLEH** (Session helper ID untuk mode Fake) |
| `"Nadia"` | `PengajarFakeRepositories.kt:351` | **BOLEH** (File Fake) |

---

## 5. Sumber Data Per Layar

### Sisi Pengajar Institusi
- `PengajarBerandaActivity`: Membaca dari `PengajarKelasRepository`, `TugasRepository`, `HasilKuisRepository` lewat `PengajarBerandaViewModel`.
- `PengajarKelasSayaActivity`: Membaca dari `PengajarKelasRepository` lewat `PengajarKelasSayaViewModel`.
- `PengajarDetailKelasActivity`: Membaca dari `PengajarKelasRepository`, `MateriRepository`, `TugasRepository`, `KuisRepository` lewat `DetailKelasViewModel`.
- `PengajarDetailTugasActivity`: Membaca dari `TugasRepository` lewat `PengajarDetailTugasViewModel`.
- `PengajarPengumpulanTugasActivity`: Membaca dari `PengumpulanRepository` lewat `PengajarPengumpulanTugasViewModel`.
- `PengajarBuatKuisActivity`: Membaca/Menulis ke `KuisRepository` lewat `PengajarKuisViewModel`.
- `PengajarNilaiHasilKuisActivity`: Membaca dari `HasilKuisRepository` lewat `PengajarHasilKuisViewModel`.
- `PengajarDetailHasilKuisActivity`: Membaca dari `HasilKuisRepository` lewat `PengajarHasilKuisViewModel`.
- `PengajarTambahKontenActivity`: Membaca/Menulis ke `MateriRepository` & `TugasRepository` lewat `PengajarFormViewModel`.
- `PengajarSuksesActivity`: Membaca UI parameter dari Intent extras secara langsung (tanpa ViewModel).

### Sisi Pelajar Institusi
- `BerandaPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `PengajarKelasRepository`, `TugasRepository`, `KuisRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `KelasPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `PengajarKelasRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `DetailKelasPelajarInstitusiActivity`: Membaca dari `PengajarKelasRepository` & `MateriRepository` lewat `DetailKelasViewModel`.
- `TugasPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `TugasRepository` & `PengumpulanRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `DetailTugasPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `TugasRepository` & `PengumpulanRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `TugasBerhasilPelajarActivity`: Membaca Intent extras secara langsung (tanpa ViewModel).
- `DetailKuisPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `KuisRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `MulaiKuisPelajarActivity`: Membaca dari `KuisRepository` & `HasilKuisRepository` lewat `KuisPengerjaanViewModel`.
- `HasilKuisPelajarActivity`: Membaca Intent extras secara langsung (tanpa ViewModel).
- `DiskusiPelajarInstitusiActivity`: Membaca langsung via `lifecycleScope` dari `PengajarKelasRepository` & `DiskusiRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*
- `KelolaAiAsistenPelajarActivity`: Membaca langsung via `lifecycleScope` dari `PengajarKelasRepository` & `ChatAiRepository` (tanpa ViewModel). *(PELANGGARAN: Tidak menggunakan ViewModel)*

---

## 6. Temuan Audit Detail (Arsitektur, Batas Sisi, Tampilan, Fitur Khusus)

### A. Temuan KRITIS
1. **[KRITIS] Import Firebase di Repository Interface File**
   - **File : Baris**: `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarRepositories.kt:4`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §4 (*"UI dan ViewModel TIDAK boleh import Firebase / Repository interface tidak boleh import Firebase"*).
   - **Deskripsi**: File `PengajarRepositories.kt` yang menampung interface repository utama melakukan `import com.google.firebase.firestore.FirebaseFirestore`.
   - **Saran Perbaikan**: Pindahkan import Firebase hanya ke file implementasi `Firestore*Repository` khusus, bukan pada file interface.

2. **[KRITIS] Pelanggaran Batas Sisi — Komponen Pelajar Menggunakan Provider "Pengajar"**
   - **File : Baris**: `BerandaPelajarInstitusiActivity.kt:33`, `KelasPelajarInstitusiActivity.kt:25`, `TugasPelajarInstitusiActivity.kt:25`, `DetailKelasPelajarInstitusiActivity.kt:37`, `KelolaAiAsistenPelajarActivity.kt:25`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §9 (*"Semua file berawalan/terkait 'Pengajar' masuk DAFTAR_PENGAJAR_DILARANG — JANGAN disentuh/diimport oleh alur pelajar"*).
   - **Deskripsi**: Seluruh Activity Pelajar mengimpor dan memanggil `PengajarRepositoryProvider` yang berlokasi di package `ui.pengajar.institusi`. Sesi pelajar sebelumnya juga telah menambahkan method provider baru (`provideChatAiRepo`, `provideDiskusiRepo`, `provideProfilPelajarRepo`) di dalam `PengajarRepositories.kt`.
   - **Saran Perbaikan**: Buat file provider netral (misal `AppRepositoryProvider.kt` di package `com.example.projectmobile`) atau catat `PengajarRepositoryProvider` sebagai pengecualian resmi provider terpusat untuk kedua alur.

3. **[KRITIS] CardView Item RecyclerView Tidak Memiliki Touch Feedback / Clickable**
   - **File : Baris**: `item_kelas_pelajar.xml:1`, `item_tugas_pelajar_institusi.xml:1`, `item_file_materi_pelajar.xml:1`
   - **Aturan yang Dilanggar**: `BUG_DIKENAL.md` §2 (*"Bug CardView Item Tidak Responsif Klik — Wajib diberi clickable, focusable, dan foreground selectableItemBackground"*).
   - **Deskripsi**: Root `CardView` pada item layout `item_kelas_pelajar.xml`, `item_tugas_pelajar_institusi.xml`, dan `item_file_materi_pelajar.xml` tidak memiliki atribut `android:clickable="true"`, `android:focusable="true"`, dan `android:foreground="?attr/selectableItemBackground"`.
   - **Saran Perbaikan**: Tambahkan atribut interaksi klik pada root `CardView` di ketiga layout tersebut.

4. **[KRITIS] Hardcoded Data Text di Layout XML Pengajar**
   - **File : Baris**: `activity_pengajar_detail_kelas.xml:111`, `activity_pengajar_detail_tugas.xml:110,121`, `activity_pengajar_tugas.xml:105`, `item_kelas_pengajar.xml:48`, `item_tugas_pengajar.xml:52`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §6 (*"DILARANG: teks data (nama, judul, tanggal, angka, status) di android:text layout"*).
   - **Deskripsi**: Layout XML pengajar menyertakan teks data langsung pada `android:text` (seperti `android:text="Pemrograman Mobile"`).
   - **Saran Perbaikan**: Ganti `android:text` data tersebut dengan `tools:text` untuk tampilan preview IDE saja.

5. **[KRITIS] Hardcoded Data Text di Adapter Pelajar**
   - **File : Baris**: `PelajarTugasAdapter.kt:47`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §6 (*"DILARANG: teks data di Adapter atau kode di luar Fake"*).
   - **Deskripsi**: `PelajarTugasAdapter` mengisi teks mata kuliah secara hardcode: `tvMataKuliah.text = "Pemrograman Mobile"`.
   - **Saran Perbaikan**: Ambil nama mata kuliah dinamis dari `Tugas` / `KelasRepository`.

---

### B. Temuan SEDANG
6. **[SEDANG] Sebagian Besar Layar Pelajar Tidak Menggunakan ViewModel**
   - **File : Baris**: `BerandaPelajarInstitusiActivity.kt`, `KelasPelajarInstitusiActivity.kt`, `TugasPelajarInstitusiActivity.kt`, `DetailTugasPelajarInstitusiActivity.kt`, `DetailKuisPelajarInstitusiActivity.kt`, `DiskusiPelajarInstitusiActivity.kt`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §4 (*"MVVM: Activity/Fragment -> ViewModel (StateFlow) -> Repository"*).
   - **Deskripsi**: Layar-layar pelajar tersebut membaca data repository langsung dari `Activity` menggunakan `lifecycleScope.launch` tanpa melalui `ViewModel` dengan `StateFlow`.
   - **Saran Perbaikan**: Bungkus pemanggilan repository ke dalam `ViewModel` (dengan `UiState` StateFlow).

7. **[SEDANG] Tidak Ada Indikator State Loading dan Error yang Membedakan pada Layar Pelajar**
   - **File : Baris**: `BerandaPelajarInstitusiActivity.kt:123`, `KelasPelajarInstitusiActivity.kt:82`, `TugasPelajarInstitusiActivity.kt:143`
   - **Aturan yang Dilanggar**: `ATURAN_AI.md` §5 & §6 (*"UiState: Loading, Success, Empty, Error / Saat data kosong tetap tampilkan header, bedakan dari loading"*).
   - **Deskripsi**: Saat `Flow` belum mengeluarkan data atau terjadi error, layar langsung menampilkan UI empty state (`tvEmpty`) tanpa pembeda antara kondisi "Sedang Memuat" vs "Data Kosong" vs "Gagal/Error".
   - **Saran Perbaikan**: Gunakan `UiState` berlapis (Loading, Success, Empty, Error) pada ViewModel.

8. **[SEDANG] Fallback Default Senyap pada Extras Intent Wajib**
   - **File : Baris**: `DetailKuisPelajarInstitusiActivity.kt:28,29`, `MulaiKuisPelajarActivity.kt:34,50`, `DetailTugasPelajarInstitusiActivity.kt:47,48`
   - **Aturan yang Dilanggar**: `BUG_DIKENAL.md` §4 (*"Default Senyap — Dilarang keras menggunakan fallback nilai diam-diam pada parameter wajib"*).
   - **Deskripsi**: Activity menggunakan fallback `"k1"`, `"Kuis Sistem Cerdas"`, `"Membuat UI Login Android"`, `"Pemrograman Mobile"` ketika Intent extra kosong.
   - **Saran Perbaikan**: Jika Intent extra wajib kosong, tampilkan Toast error dan panggil `finish()` secara eksplisit.

9. **[SEDANG] Duplikasi Definisi FakeChatAiRepository di File Fake**
   - **File : Baris**: `PengajarFakeRepositories.kt:554`
   - **Aturan yang Dilanggar**: Aturan kebersihan kode dan kompilasi Kotlin.
   - **Deskripsi**: Terdapat sisa komentar duplikasi `class FakeChatAiRepository : FakeChatAiRepository() {}` sebelum deklarasi kelas yang sebenarnya.
   - **Saran Perbaikan**: Bersihkan baris komentar duplikat tersebut.

---

### C. Temuan RINGAN
10. **[RINGAN] Tab Presensi Masih Berupa Placeholder Toast**
    - **File : Baris**: `DetailKelasPelajarInstitusiActivity.kt:166`
    - **Aturan yang Dilanggar**: `ATURAN_AI.md` §1 & CATATAN_TAHAP.md (Fitur Presensi disengaja belum dikerjakan).
    - **Deskripsi**: Tab Presensi pada Detail Kelas Pelajar hanya memunculkan `Toast "Presensi (TODO)"`.
    - **Saran Perbaikan**: Dikerjakan pada sesi terpisah khusus Presensi saat desain Figma tersedia.

11. **[RINGAN] Tombol Lampiran AI Asisten Berupa Toast TODO**
    - **File : Baris**: `KelolaAiAsistenPelajarActivity.kt:80-99`
    - **Aturan yang Dilanggar**: `ATURAN_AI.md` §9 (*"Tombol lampiran AI tampil sesuai desain tapi aksinya Toast TODO"*).
    - **Deskripsi**: Aksinya menampilkan Toast TODO karena izin kamera/galeri memang belum diimplementasikan.
    - **Saran Perbaikan**: Dikerjakan pada sesi terpisah khusus izin media.

12. **[RINGAN] Tanggal Pertemuan di Fake Repository Hardcode Fixed Epoch**
    - **File : Baris**: `PengajarFakeRepositories.kt:45,61,77`
    - **Aturan yang Dilanggar**: `ATURAN_AI.md` §5 (*"Fake: tanggal dibuat relatif terhadap waktu sekarang"*).
    - **Deskripsi**: Field `tanggalPertemuan` pada `allKelas` di `FakePengajarKelasRepository` menggunakan angka fixed epoch `1747008000000L` alih-alih `Calendar` relatif terhadap `currentTime`.
    - **Saran Perbaikan**: Gunakan `Calendar.getInstance()` relatif terhadap waktu sekarang.

13. **[RINGAN] Status Bar dan Navigation Bar Color Set Manual di Setiap Activity**
    - **File : Baris**: Hampir di seluruh Activity Pelajar & Pengajar (`onCreate`).
    - **Aturan yang Dilanggar**: Konsistensi Theming Android.
    - **Deskripsi**: Pemanggilan `window.statusBarColor = Color.rgb(...)` ditulis berulang di setiap `onCreate`.
    - **Saran Perbaikan**: Pindahkan konfigurasi status bar ke `styles.xml` / `Theme.TemanStudi`.

---

## 7. Hasil Build Gradle
Command: `./gradlew :app:assembleDebug`
```json
{
  "status": "Build finished successfully."
}
```
*Aplikasi terkompilasi dengan sukses tanpa error kompilasi.*

---

## 8. Daftar Hal yang TIDAK TERBUKTI (Perlu Dicek Manual di Perangkat / Emulator)
1. **Tampilan Visual Presisi Piksel (Density Screen)**: Perlu dipastikan di emulator apakah ukuran font `9sp` & `10sp` pada kartu statistik dan kartu kelas terlihat cukup jelas dan tidak terpotong pada berbagai kepadatan layar (*DPI*).
2. **Respon Sentuhan Haptic & Ripple Effect CardView**: Efek *selectableItemBackground* saat kartu ditekan pada fisik/emulator.
3. **Perilaku Keyboard Virtual (Soft Input Mode)**: Penyesuaian `adjustResize` saat mengetik pesan pada `KelolaAiAsistenPelajarActivity` dan `DiskusiPelajarInstitusiActivity`.
4. **Rotasi Layar pada Kuis**: Konfirmasi bahwa `MulaiKuisPelajarActivity` yang dikunci ke `portrait` di Manifest tidak mengalami *re-creation* atau gangguan *timer* saat orientasi dipaksa.
