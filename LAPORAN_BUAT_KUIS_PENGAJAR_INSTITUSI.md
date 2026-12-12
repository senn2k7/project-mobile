LAPORAN: PERBAIKAN TOTAL HALAMAN "BUAT KUIS" — PENGAJAR INSTITUSI
(Status: laporan investigasi + rencana. TIDAK ADA kode yang diubah. Menunggu konfirmasi user sebelum pengerjaan.)
Tanggal investigasi: 12 Desember 2026. Kondisi awal: `git status` bersih, `useFakeData=false`.

1. Kesimpulan singkat
   - Target yang benar: `PengajarBuatKuisActivity` (package ui.pengajar.institusi). Ditelusuri dari call site `PengajarDetailKelasActivity.kt:155` (tab "Buat Kuis", layout `activity_pengajar_detail_kelas.xml:301-309`), BUKAN file bernama mirip.
   - Acuan yang benar: `BuatKuisMandiriActivity` (package root). Ditelusuri dari entry "Buat Kuis" Pengajar Mandiri di `KelolaKelasActivity.kt:505` dengan extra `EXTRA_CODE`. Juga dapat dibuka dari `HasilKuisPengajarActivity.kt:131` untuk mode edit (`EXTRA_EDIT_QUIZ_ID`).
   - Keduanya DIBANGUN PROGRAMMATIK (tanpa file XML): institusi `setContentView(createScreen())` baris 77; mandiri `setContentView(build())` baris 74.
   - Ini BUKAN sekadar samakan spasi/warna: struktur halamannya beda besar. Versi mandiri adalah penyusun soal interaktif (tambah soal Pilihan Ganda/Isian Singkat satu per satu, tanda kunci A–D, jadwal mulai/selesai, stepper durasi). Versi institusi saat ini hanya form metadata (kelas, pertemuan, judul, instruksi, durasi spinner, nilai min, jumlah soal) + upload file soal opsional, lalu "Upload Kuis"/"Simpan Draf".
   - Karena itu "perbaikan total ... 100% sama" tidak bisa dikerjakan restyle-only. Butuh keputusan user soal cakupan (poin 6). Laporan ini tidak berasumsi.

2. Cara buka halaman (jalur navigasi riil)
   a. Institusi: app terbuka → pilih Mode Institusi + peran Pengajar → kelas dibuka → `PengajarDetailKelasActivity` → tab "Buat Kuis" (`tabBuatKuis`) → klik → `PengajarBuatKuisActivity` dengan `EXTRA_KELAS_ID=currentKelasId` (baris 154–158). Manifest terdaftar (baris 181, `adjustResize`, `exported=false`).
   b. Mandiri (acuan): Pengajar Mandiri → Kelola Kelas → tab Kuis → tombol "+ Buat Kuis" (`KelolaKelasActivity.kt:505`) → `BuatKuisMandiriActivity` dengan `EXTRA_CODE`. ATAU dari `HasilKuisPengajarActivity.kt:131` (edit kuis lama) dengan `EXTRA_EDIT_QUIZ_ID`.
   c. CATATAN: ada juga `BuatKuisActivity` (root, manifest baris 149) — ini halaman LAMA yang hanya dipanggil `DetailKelasActivity.kt:354`. DetailKelasActivity root bukan layar Pengajar Institusi (tidak ada pemakai PengajarDetailKelasActivity ke sana). File ini TIDAK disentuh dalam rencana mana pun di laporan ini kecuali user memutuskan lain (lihat opsi D).

3. Perbandingan struktur & isi (inti laporan)
   | Aspek | Institusi saat ini (PengajarBuatKuisActivity) | Mandiri acuan (BuatKuisMandiriActivity) |
   |---|---|---|
   | Top bar | Back "‹" teks 32f + judul "Buat Kuis" 18f bold + menu "⋮" (tanpa listener) | `UiKit.topBar` judul + back |
   | Error banner | `tvError` merah di bawah top bar | Tidak ada (pakai toast + error field) |
   | Card info | Tidak ada card; semua field langsung di scroll dengan label | Card "Info kuis": Judul Kuis (required) + Instruksi (opsional) |
   | Judul | Label "Judul Kuis", hint "Contoh: Kuis Struktur Data", 14f | `fieldLabel(..., true)`, icon ic_assignment_check, hint "Contoh: Kuis Pengenalan Android" |
   | Instruksi | Label "Instruksi", minLines 3, tinggi 100dp, counter "n/500" | Label "Instruksi (opsional)", field multiline minLines 2, tanpa counter |
   | Pilih kelas | Spinner "Pilih Kelas" (wajib, dari classList ViewModel) | Tidak ada — kelas sudah pasti dari EXTRA_CODE |
   | Pertemuan | Spinner 1–16 "Pertemuan ke-" | Chip horizontal "Pertemuan Terkait (opsional)": "Umum" + per pertemuan materi kelas (`TeacherClassStore.materials`) |
   | Durasi | Spinner 10/15/20/30/45/60 "N Menit" label "Durasi" | Stepper −/+ (36dp, bg SOFT), nilai teks "20 menit", step 5, rentang 1–720, mengikuti jadwal bila ada |
   | Nilai Min / Jml Soal | Dua EditText angka sejajar dalam row 3 kolom | Tidak ada (passScore selalu 0; jumlah soal = jumlah blok) |
   | Jadwal | Tidak ada | Card "Jadwal Mulai" + "Jadwal Selesai": pickerBox ikon kalender → DatePicker+TimePicker; durasi disinkronkan dari selisih jadwal |
   | Soal | TIDAK ADA penyusun soal. Hanya kotak upload dashed "Upload file soal (opsional)", format PDF/DOCX/ZIP, ikon folder | Bagian "Daftar Soal (n)" + hint "Ketuk huruf A–D..."; tombol "+ Pilihan Ganda" & "+ Isian Singkat"; per soal: card heading nomor, textarea pertanyaan, 4 pilihan dengan huruf A–D yang dapat diklik sebagai kunci (hijau bila benar), isian singkat punya field "Jawaban pelajar", link "Hapus soal" |
   | Tombol bawah | Vertikal: "Upload Kuis" (primary) lalu "Simpan Draf" (outline), full width | Horizontal: "Batal" (outline, weight 1) + "Simpan Kuis" (primary, weight 2) |
   | Sukses simpan | Draf: toast + finish. Publikasi: `PengajarSuksesActivity` dengan EXTRA_TYPE/EXTRA_ID | Layar sukses in-place `SuccessScreen.build`: baris Kelas/Pertemuan/Judul/Jumlah Soal/Durasi (+ bila acak/lampiran), tombol "Lihat Kuis" → HasilKuisPengajarActivity, "Kembali ke Kelas" → finish |
   | Loading | Tombol dinonaktifkan + alpha 0.6 saat isLoading | Tidak ada state loading tombol |

4. Perbandingan visual (nilai)
   - Warna: nilai UiKit (mandiri) dan token inst_* (institusi) sebenarnya SAMA persis secara hex:
     NAVY #19365F = inst_navy, PRIMARY #1D5EFF = inst_primary, MUTED #7186A5 = inst_muted, BORDER #DCE7F4 = inst_border, SOFT #E8F0FF = inst_soft, SUCCESS #1FAF6E = inst_success, DANGER #FF4D6A = inst_danger. Jadi menyamakan mandiri→institusi TIDAK butuh warna baru.
   - Pelanggaran aturan proyek di versi institusi saat ini (26 kemunculan `Color.`/`parseColor` vs 7 di mandiri): warna ditulis `Color.rgb(...)`/`parseColor("#...")` langsung, tombol/glyph memakai teks simbol ("‹", "⋮", "📄"), spinner memakai `android.R.layout.simple_spinner_item` bawaan, label pakai `createLabel` lokal 13f, dan draf memakai instance drawable yang sama untuk beberapa view sehingga kemungkinannya sama seperti bug chip filter sebelumnya. Semua ini melanggar konvensi inst_* (warna via ContextCompat, label dari strings.xml, ikon vector bukan glyph emoji/teks).
   - Ukuran/tinggi khas mandiri yang harus dicerminkan bila menyamakan: input tinggi 52dp, chip pertemuan 36dp radius 18, tombol stepper 36dp radius 10, tombol bawah 52dp, kartu soal padding 14dp, huruf A–D 36dp radius 18. Versi institusi memakai 48dp, radius 12/14, padding 12dp campur-aduk.

5. Data & logika (realitas saat ini — terpisah dari rencana UI)
   a. Institusi: `PengajarKuisViewModel` memegang classList (KelasRepository), selectedKelasId, pertemuanKe, judul, instruksi (maks 500), durasiMenit, nilaiMinimal, jumlahSoal, fileSoal; `simpan(status)` memvalidasi lalu `kuisRepo.simpanKuis(InputKuis(...), status)`.
      - Model `InputKuis` (PengajarModel.kt:207) TIDAK punya field soal/pernyataan — hanya metadata + jumlahSoal + fileSoal. Model `Soal`/`OpsiSoal` sudah ada (baris 115–128) tapi tidak dipakai form ini.
      - Repository: `EmptyKuisRepository.simpanKuis` = gagal "Belum terhubung ke database". `FakeKuisRepository` ada (provider baris 216/243), tetapi manifestnya hanya aktif bila `useFakeData=true`. Saat ini flag `false`, jadi simpan di mode nyata SELALU error. Ini nyata terlepas dari UI.
   b. Mandiri: tidak pakai ViewModel/repository institusi. State lokal di Activity (`blocks`, `duration`, `scheduleStart/End`, `meeting`), validasi per soal saat submit, simpan via `FirebaseManager.saveTeacherQuiz` lalu sinkron cache `QuizStore`, model `Quiz`/`QuizQuestion` (QuizStore.kt). Edit mode memuat kuis lama via `FirebaseManager.getTeacherQuiz`.
   c. Konsekuensi: menyalin persis komponen mandiri (blocks, stepper jadwal, SuccessScreen) ke Activity institusi berarti memindahkan LOGIKA juga, bukan hanya tampilan — termasuk pilihan: apakah soal yang ditulis disimpan ke `InputKuis`/`Soal` institusi (perlu ubah model+repository), atau tetap metadata+upload seperti sekarang (hanya tampilannya yang mirip mandiri). Keputusan ini di luar restyle dan harus dipilih user (poin 6).

6. Opsi pengerjaan (user pilih satu; tidak ada yang dikerjakan sebelum dipilih)
   A. Restyle penuh saja (aman, tanpa ubah logika): bangun ulang `createScreen()` institusi mengikuti struktur/visual mandiri sejauh yang bisa dipetakan dari field yang sudah ada — card Info (judul+instruksi), card Pengaturan (chip pertemuan, stepper durasi menggantikan spinner), tombol bawah horizontal. Field Nilai Min/Jml Soal/upload file dipertahankan (ditata ulang, bukan dihapus diam-diam) dan validasi `PengajarKuisViewModel.simpan` tidak berubah. Penyusun soal per soal TIDAK ditambahkan. Risiko: hasil tidak "100% sama" karena bagian Daftar Soal mandiri memang tidak punya padanan data di institusi.
   B. Samakan fungsi juga (perubahan besar): tambahkan penyusun soal interaktif ala mandiri ke `PengajarBuatKuisActivity` (blok Pilihan Ganda/Isian Singkat, kunci A–D, hapus soal, hitung jumlah soal otomatis), ganti validasi nilai-min/jumlah-soal manual menjadi turunan blok, dan putuskan penyimpanan: (B1) simpan soal ke model institusi — perlu tambah field soal di `InputKuis`/`Kuis` + teruskan di `FakeKuisRepository` (Empty tetap gagal seperti sekarang), atau (B2) pertahankan simpan metadata+file dan tampilkan penyusun hanya sebagai editor yang mengisi jumlahSoal. Jadwal mulai/selesai mandiri hanya masuk bila user minta (model institusi punya `tenggat` tapi belum ada field jadwal mulai/selesai — perlu keputusan terpisah).
   C. Pakai ulang Activity mandiri apa adanya: arahkan tab "Buat Kuis" institusi ke `BuatKuisMandiriActivity` dengan `EXTRA_CODE` yang cocok. TIDAK direkomendasikan: activity itu `finish()` bila kelas tidak ditemukan di `TeacherClassStore` (kelas mandiri), menyimpan ke Firebase/QuizStore mandiri, dan ujian pelajar institusi membaca dari repository institusi — kuis yang dibuat bisa tidak terbaca di alur institusi. Istilahnya "tampil sama" tapi data masuk ke jalur yang salah.
   D. (Di luar scope, hanya dicatat) `BuatKuisActivity` root lama yang dipanggil `DetailKelasActivity` — biarkan apa adanya. Menghapusnya butuh verifikasi pemakai DetailKelasActivity secara menyeluruh dan bukan bagian permintaan ini.

7. Rencana file yang akan disentuh — bergantung opsi terpilih
   - Semua opsi: hanya `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarBuatKuisActivity.kt` (programmatik — tidak ada XML/adapter/item layout untuk halaman ini, diverifikasi: tidak ada `activity_*kuis*.xml` untuk buat-kuis).
   - Opsi A: kemungkinan tambah label ke `strings.xml` bila perlu (judul/hint yang sekarang hardcoded di Kotlin) — mengikuti aturan proyek. Warna: semua sudah punya padanan inst_* (poin 4), tidak perlu token/drawable baru; bila perlu background send/button, pakai `UiKit.rounded` dengan warna token via `ContextCompat.getColor` sesuai konvensi, atau drawable inst_* yang sudah ada.
   - Opsi B: juga `PengajarKuisViewModel.kt` (state blok soal), `PengajarModel.kt` (field soal pada InputKuis/Kuis bila B1), `PengajarRepositories.kt` (FakeKuisRepository meneruskan soal; interface tidak berubah bila hanya tambah field), dan test bila ada. `PengajarSuksesActivity` dipertahankan untuk alur institusi (jangan tukar paksa ke SuccessScreen mandiri tanpa keputusan).
   - Opsi C: hanya `PengajarDetailKelasActivity.kt` (ganti Intent + extra) — tidak direkomendasikan, lihat 6C.
   - Di semua opsi: `BuatKuisMandiriActivity.kt`, `BuatKuisActivity.kt` (root), `DetailKelasActivity.kt`, `KelolaKelasActivity.kt` TIDAK diubah. Manifest tidak perlu diubah (PengajarBuatKuisActivity sudah terdaftar).

8. Verifikasi sesudah pengerjaan (bila nanti dikerjakan)
   - `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` hijau.
   - Grep sisa pelanggaran di file target: `Color.`, `parseColor`, `#hex`, glyph teks; verifikasi tidak ada instance drawable dipakai bersama antar-view.
   - Di HP (butuh `useFakeData=true` sementara karena provider Empty saat false): Mode Institusi → Pengajar → Detail Kelas → tab Buat Kuis; bandingkan visual bersanding dengan mandiri (Kelola Kelas → + Buat Kuis), screenshot keduanya. Di mode nyata (flag false) simpan memang error "Belum terhubung ke database" — itu perilaku lama, bukan regresi; sebutkan eksplisit saat serah terima.
   - Commit/push hanya bila user minta, dengan daftar file eksplisit (tidak ada `LAPORAN_*.md` tak relevan ikut ter-stage kecuali laporan ini diminta disertakan).

9. Yang dibutuhkan dari user sebelum pengerjaan
   - Pilih opsi A, B (dan sub-opsinya), atau C pada poin 6. Khususnya untuk B: apakah soal per soal disimpan sebagai data institusi (B1), atau penyusun hanya mengisi jumlahSoal (B2)?
   - Apakah jadwal mulai/selesai ala mandiri ikut dibawa, atau cukup chip pertemuan + stepper durasi?
   - Apakah field institusi "Nilai Minimal", "Jumlah Soal" manual, dan upload file soal dipertahankan (A), atau digantikan penyusun soal (B)?
   - Setelah memilih, saya kerjakan dan tidak menyentuh kode sebelum itu.
