# RENCANA_AKTIVITAS_PELAJAR.md — Rencana Pembangunan Halaman Aktivitas Saya Pelajar Mode Institusi (Tahap A)

## 0. Ringkasan Aturan Utama (Maksimal 10 Baris)
1. **Pengembangan Fitur Baru**: Mengikuti ATURAN_AI.md §4–§9 (Arsitektur, ViewModel, Repository, StateFlow, DI). §10 (Gaya) tidak berlaku untuk alur logika/model.
2. **Penggunaan Token UI**: Komponen UI memakai token `inst_*` dari `ACUAN_BERANDA_MANDIRI.md` dan `ACUAN_KELAS_MANDIRI.md` (bagian 8, 10, 11).
3. **Steril Hardcode Data**: DILARANG memasukkan data dummy/contoh Figma ke layout, `strings.xml`, atau kode produksi. State awal kosong, angka ringkasan 0.
4. **Peran Gambar Figma**: Mengacu pada struktur elemen, urutan, pengelompokan tanggal, dan variasi chip. DILARANG mengambil nilai warna, radius, padding, atau font dari Figma.
5. **Akses Data**: Menggunakan provider `PengajarRepositoryProvider` dengan flag `PengajarRepoConfig.useFakeData`. Mode Empty bernilai `flowOf(emptyList())` tanpa fallback senyap.
6. **Perubahan Kode**: Hanya file `RENCANA_AKTIVITAS_PELAJAR.md` yang dibuat pada Tahap A ini. Zero perubahan pada file Kotlin/XML/Manifest lain sebelum persetujuan Tahap B.

---

## 1. Langkah 1: Peta Layar Tujuan Navigasi (Screen Target Mapping)

| Jenis Aktivitas | Activity Institusi Pelajar | Intent Extras yang Dibutuhkan | File:Baris Pembaca Intent Extra | Titik Masuk yang Sudah Mengirimnya |
| :--- | :--- | :--- | :--- | :--- |
| **Tugas** | `DetailTugasPelajarInstitusiActivity` | `EXTRA_TUGAS_ID` (String)<br>`EXTRA_TASK_TITLE` (String)<br>`EXTRA_COURSE_NAME` (String)<br>`EXTRA_ROLE` (String)<br>`EXTRA_MODE_PEMBELAJARAN` (String) | `DetailTugasPelajarInstitusiActivity.kt:46-48` | `TugasPelajarInstitusiActivity.kt:70-74` |
| **Kuis** | `DetailKuisPelajarInstitusiActivity` | `EXTRA_KUIS_ID` (String)<br>`EXTRA_QUIZ_TITLE` (String)<br>`EXTRA_MEETING` (String)<br>`EXTRA_ROLE` (String)<br>`EXTRA_MODE_PEMBELAJARAN` (String) | `DetailKuisPelajarInstitusiActivity.kt:25-27` | `DetailKelasPelajarInstitusiActivity.kt:151-155` |
| **Materi** | `DetailKelasPelajarInstitusiActivity` | `EXTRA_KELAS_ID` (String)<br>`EXTRA_ROLE` (String)<br>`EXTRA_MODE_PEMBELAJARAN` (String) | `DetailKelasPelajarInstitusiActivity.kt:53` | `BerandaPelajarInstitusiActivity.kt`, `KelasPelajarInstitusiActivity.kt` |
| **Nilai Kuis** | `HasilKuisPelajarActivity` | `EXTRA_QUIZ_TITLE` (String)<br>`EXTRA_NILAI` (Int)<br>`EXTRA_BENAR` (Int)<br>`EXTRA_TOTAL` (Int)<br>`EXTRA_LULUS` (Boolean) | `HasilKuisPelajarActivity.kt:22-25` | `MulaiKuisPelajarActivity.kt:230` |
| **Nilai Tugas** | **TIDAK ADA** | Saat ini belum ada Activity khusus pelajar institusi untuk melihat lembar nilai & feedback tugas yang dinilai (hanya ada form pengumpulan `DetailTugasPelajarInstitusiActivity`). Fallback: Membuka `DetailTugasPelajarInstitusiActivity`. | `DetailTugasPelajarInstitusiActivity.kt:46` | N/A |

---

## 2. Langkah 2: Evaluasi Data & Repository yang Sudah Ada

### A. Repository & Method Pelajar Terkait
1. **`TugasRepository`** (`PengajarRepositories.kt:33`):
   - Method: `tugasUntukPelajar(pelajarId: String): Flow<List<Tugas>>`
   - Model `Tugas`: `id`, `kelasId`, `judul`, `deskripsi`, `pertemuanKe`, `ikon`, `tipe`, `tenggat`, `totalPelajar`, `jumlahMengumpulkan`, `status`, `createdAt`.
2. **`PengumpulanRepository`** (`PengajarRepositories.kt:52`):
   - Method: `getPengumpulanPelajar(pelajarId: String): Flow<List<Pengumpulan>>`
   - Model `Pengumpulan`: `id`, `tugasId`, `pelajarId`, `namaPelajar`, `fotoUrl`, `waktuKumpul`, `namaFile`, `tipeFile`, `ukuranByte`, `url`, `jawabanText`, `nilai`.
3. **`KuisRepository`** (`PengajarRepositories.kt:38`):
   - Method: `kuisMendatang(pelajarId: String): Flow<List<Kuis>>` / `kuisPerKelas(kelasId: String): Flow<List<Kuis>>`
   - Model `Kuis`: `id`, `kelasId`, `pertemuanKe`, `judul`, `instruksi`, `durasiMenit`, `nilaiMinimal`, `jumlahSoal`, `status`, `createdAt`, `tenggat`.
4. **`HasilKuisRepository`** (`PengajarRepositories.kt:45`):
   - Method: `hasilById(id: String): Flow<HasilKuis?>` / `hasilPerKuis(kuisId: String): Flow<List<HasilKuis>>`
   - Model `HasilKuis`: `id`, `kuisId`, `kelasId`, `pelajarId`, `namaPelajar`, `nim`, `fotoUrl`, `nilai`, `nilaiMaks`, `status`, `waktuMulai`, `waktuSelesai`, `jawaban`, `lulus`.
5. **`MateriRepository`** (`PengajarRepositories.kt:25`):
   - Method: `materiPerKelas(kelasId: String): Flow<List<Materi>>`
   - Model `Materi`: `id`, `kelasId`, `pertemuanKe`, `judul`, `deskripsi`, `namaFile`, `tipeFile`, `ukuranByte`, `url`, `createdAt`.
6. **`KelasRepository`** (`PengajarRepositories.kt:20`):
   - Method: `getKelasDiikuti(searchQuery: String, pelajarId: String): Flow<List<PengajarKelas>>` / `kelasById(id: String): Flow<Kelas?>`
   - Model `Kelas`: `id`, `namaMataKuliah`, `namaKelas`, `kodeKelas`, `dosenPengampu`, `tanggalPertemuan`, `pertemuanKe`.
7. **`ProfilPelajarRepository`** (`PengajarRepositories.kt:16`):
   - Method: `getProfilPelajar(): Flow<ProfilPelajar?>`
   - Model `ProfilPelajar`: `uid` (default `"pelajar_me"`), `nama`, `nim`, `fotoUrl`.

### B. Provider & Pengaturan DI
- **Location Provider**: `PengajarRepositoryProvider` (`PengajarRepositories.kt`).
- **Flag Pengaturan**: `PengajarRepoConfig.useFakeData` (Boolean, default `false`).
- **Pola ViewModel**: ViewModel menggunakan `StateFlow<PengajarUiState<T>>` yang mengamati Flow dari repository via `viewModelScope`.

---

## 3. Langkah 3: Analisis Konflik Tab Bottom Navigation

- **Temuan Konflik**:
  Pada `TugasPelajarInstitusiActivity.kt:76`, dipanggil `PelajarBottomNavHelper.create(this, "Aktivitas")`. Ini menyebabkan tab "Aktivitas" aktif saat membuka halaman Tugas, alih-alih tab "Kelas" atau halaman Aktivitas itu sendiri.
- **Titik Masuk `TugasPelajarInstitusiActivity`**:
  Didatangi dari `DetailKelasPelajarInstitusiActivity.kt:144` ketika pelajar menekan tab "Tugas".
- **Usulan Koreksi**:
  Ubah kunci tab di `TugasPelajarInstitusiActivity.kt` dari `"Aktivitas"` menjadi `"Kelas"`. Dengan demikian, tab `"Aktivitas"` pada `PelajarBottomNavHelper` secara eksklusif menjadi kunci aktif untuk `AktivitasPelajarInstitusiActivity`.
- **Efek pada Helper**:
  Saat pelajar berada di `AktivitasPelajarInstitusiActivity` dan menekan tab "Aktivitas" yang sedang aktif, helper akan mengabaikan navigasi ulang (perilaku *"ketukan tab aktif diabaikan"*), sesuai standar navigasi aplikasi.

---

## 4. Langkah 4: Usulan Arsitektur & Model Aktivitas Pelajar

### A. Data Class `AktivitasPelajar`
```kotlin
data class AktivitasPelajar(
    val id: String = "",
    val jenis: String = "", // "TUGAS", "KUIS", "MATERI", "NILAI"
    val judul: String = "",
    val mataKuliah: String = "",
    val keterangan: String = "",
    val statusText: String = "",
    val statusType: String = "", // "BELUM", "MENUNGGU", "SELESAI", "NILAI"
    val waktuTimestamp: Long = 0L,
    val idTujuan: String = "",
    val kelasId: String = ""
)
```

### B. Interface & Repository `AktivitasPelajarRepository`
- Interface: `fun getAktivitasPelajar(pelajarId: String): Flow<List<AktivitasPelajar>>`
- `EmptyAktivitasPelajarRepository`: mengembalikan `flowOf(emptyList())` tanpa fallback senyap.
- `FakeAktivitasPelajarRepository`: menggabungkan data dari fake repository tugas, kuis, materi, pengumpulan, dan hasil kuis dengan tanggal relatif terhadap `System.currentTimeMillis()`.

### C. ViewModel `AktivitasPelajarViewModel`
- Menggunakan `StateFlow<PengajarUiState<AktivitasUiModel>>`.
- Mengelompokkan item ke grup tanggal secara dinamis (`Hari Ini`, `Kemarin`, `dd MMM yyyy`).
- Menghitung statistik kartu ringkasan (`jumlahBelumSelesai`, `jumlahMenungguPenilaian`, `jumlahSelesai`).

### D. Matriks Pemetaan Status (Source × Condition → Status Tampil → Kategori Ringkasan)

| Sumber Data | Kondisi Data | Status Tampil (Text) | Kategori Ringkasan Kartu |
| :--- | :--- | :--- | :--- |
| **Tugas** | Belum kumpul & `now < tenggat` | Belum Dikerjakan | Belum Selesai |
| **Tugas** | Belum kumpul & `now >= tenggat` | Terlambat | Belum Selesai |
| **Tugas** | Sudah kumpul & `nilai == null` | Menunggu Penilaian | Menunggu Penilaian |
| **Tugas** | Sudah kumpul & `nilai != null` | Nilai `{nilai}` | Selesai |
| **Kuis** | Belum dikerjakan & `now < tenggat` | Belum Dikerjakan | Belum Selesai |
| **Kuis** | Belum dikerjakan & `now >= tenggat` | Terlambat | Belum Selesai |
| **Kuis** | Sudah dikerjakan & `nilai != null` | Nilai `{nilai}` | Selesai |
| **Materi** | Belum dibuka/dipelajari | Belum Dipelajari | Belum Selesai |
| **Materi** | Sudah dibaca/dipelajari | Sudah Dipelajari | Selesai |

---

## 5. Langkah 5: Usulan Pembagian Batch File Baru (Maksimal 10 File per Batch)

### Batch 1: Model & Repository
1. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/AktivitasPelajarModel.kt`
2. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/AktivitasPelajarRepository.kt` (interface + Empty)
3. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/FakeAktivitasPelajarRepository.kt`

### Batch 2: ViewModel, Activity, Layout, & Adapter
4. `app/src/main/java/com/example/projectmobile/AktivitasPelajarViewModel.kt`
5. `app/src/main/java/com/example/projectmobile/AktivitasPelajarInstitusiActivity.kt`
6. `app/src/main/res/layout/activity_aktivitas_pelajar_institusi.xml`
7. `app/src/main/java/com/example/projectmobile/PelajarAktivitasAdapter.kt`
8. `app/src/main/res/layout/item_aktivitas_group_header.xml`
9. `app/src/main/res/layout/item_aktivitas_pelajar_institusi.xml`

### Batch 3: Integrasi Navigasi, Provider, String, & Manifest
- Modifikasi aditif pada: `PelajarBottomNavHelper.kt`, `PengajarRepositoryProvider.kt`, `AndroidManifest.xml`, `strings.xml`, `TugasPelajarInstitusiActivity.kt`.

---

## 6. Langkah 6: Tabel Pemetaan Komponen Figma ke Token Reusable

| Elemen Figma | Komponen Reusable / Token Dipakai | Spesifikasi Token UI |
| :--- | :--- | :--- |
| **Judul Layar** | Title "Aktivitas Saya" (tanpa top bar) | 24sp bold `@color/inst_navy`, padding 20dp kiri/atas/kanan, 24dp bawah |
| **Kartu Ringkasan** | Stat Tile Beranda Mandiri | Box 36dp x 36dp radius 12dp pastel per kategori (`inst_danger_soft`, `inst_pastel_orange`, `inst_success_soft`), ikon 18dp berwarna. Angka 20sp bold `@color/inst_navy`, label 12sp regular `@color/inst_muted`. Wadah putih radius 16dp border 1dp `@color/inst_border`. |
| **Chip Filter** | Chip K4 Filter Tabs | Tinggi 40dp, radius 12dp. Aktif: `@drawable/inst_bg_chip_filter_active` (teks `@color/inst_white`). Nonaktif: `@drawable/inst_bg_chip_filter_inactive` (teks `@color/inst_muted`). |
| **Judul Grup Tanggal** | Header Section ("Hari Ini", "Kemarin") | 18sp bold `@color/inst_navy`. |
| **Kartu Item** | Card Kartu Kelas K6 | Radius 16dp (`@dimen/inst_radius_card`), padding 16dp/16dp/12dp/16dp, latar `@drawable/inst_bg_card_large`, stroke `@color/inst_border`, elevation 0dp. |
| **Badge Ikon Jenis** | Badge Box Kartu | 48dp x 48dp, radius 12dp (`@drawable/inst_bg_badge_class`), ikon 26dp tint `@color/inst_white`. Warna box latar per jenis (TAFSIRAN): Tugas (`inst_primary`), Kuis (`inst_purple`), Nilai (`inst_success`), Materi (`inst_primary`). |
| **Teks Item** | Judul & Subjudul | Judul 15sp bold `@color/inst_navy`. Subjudul 12.5sp regular `@color/inst_muted`. |
| **Chip Status Item** | Chip Status K6 | `@drawable/inst_bg_chip_status_*` dengan teks `inst_status_red`, `inst_status_wait`, `inst_success`. |
| **Ikon Panah Kanan** | Chevron Icon | `@drawable/ic_chevron_down` / `ic_more_vert` / `ic_chevron_right` (dirotasi atau drawable chevron) dengan tint `@color/inst_muted`. |

---

## 7. Langkah 7: Daftar File Yang Akan Disentuh (Minimal & Aditif)

1. `app/src/main/AndroidManifest.xml`: Mendaftarkan `AktivitasPelajarInstitusiActivity` dengan `android:screenOrientation="portrait"`.
2. `app/src/main/java/com/example/projectmobile/PelajarBottomNavHelper.kt`: Meneruskan tab "Aktivitas" ke `AktivitasPelajarInstitusiActivity::class.java` (menggantikan Toast).
3. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarRepositories.kt`: Menambahkan `provideAktivitasPelajarRepo()` pada provider repository.
4. `app/src/main/res/values/strings.xml`: Menambahkan resource string statis ("Aktivitas Saya", "Belum Selesai", "Menunggu Penilaian", "Selesai", "Hari Ini", "Kemarin").
5. `app/src/main/java/com/example/projectmobile/TugasPelajarInstitusiActivity.kt`: Memperbaiki kunci tab aktif dari `"Aktivitas"` menjadi `"Kelas"`.

---

## 8. Langkah 8: Identifikasi Risiko & Keputusan yang Membutuhkan Konfirmasi

1. **Perilaku Lebar Chip Filter pada Layar Sempit**:
   - Gambar Figma menampilkan 5 chip filter ("Semua", "Tugas", "Kuis", "Materi", "Nilai") berdampingan.
   - Pada layar HP sempit, 5 chip horizontal dapat terpotong jika dipaksa dalam 1 baris statis.
   - *Usulan*: Dibungkus dengan `HorizontalScrollView` (seperti chip saran AI) agar dapat digeser dengan mulus tanpa memotong teks chip.
2. **Target Navigasi Nilai Tugas (Nilai yang Sudah Keluar)**:
   - Saat ini belum ada layar khusus pelajar institusi untuk melihat lembar nilai & feedback tugas dari dosen (hanya ada form pengumpulan `DetailTugasPelajarInstitusiActivity`).
   - *Usulan*: Navigasi item Nilai Tugas membuka `DetailTugasPelajarInstitusiActivity` sebagai fallback terdekat.
3. **Status Penyelesaian Materi**:
   - Pada backend institusi, materi belum memiliki tabel status per-pelajar ("Sudah Dipelajari").
   - *Usulan*: Di-generate secara dinamis di Fake repository, dan default ke "Belum Dipelajari" di Empty repository.
