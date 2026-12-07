# ATURAN\_AI.md — Aturan proyek TemanStudi (pengajar, mode institusi)

## 1\. LINGKUP

* Hanya UI PENGAJAR pada MODE INSTITUSI. Presensi dan tab Diskusi tidak dikerjakan (placeholder tanpa aksi).
* Jangan mengubah login, register, forgot password, onboarding, pilih mode pembelajaran.
* Jangan menyambungkan UI pengajar ke Firebase sekarang. Jangan mengubah konfigurasi Firebase yang sudah ada (google-services.json, plugin, dependency).

## 2\. KEPEMILIKAN FILE (diisi di Tahap 0, disimpan di CATATAN\_TAHAP.md)

Ada tiga daftar:

* DAFTAR\_PENGAJAR: file yang hanya dipakai alur pengajar-institusi. BOLEH diubah atau ditulis ulang.
* DAFTAR\_PELAJAR\_DILARANG: file milik pelajar atau mode lain. DILARANG diubah, termasuk isinya.
* DAFTAR\_BERSAMA: file yang dipakai kedua alur (mis. TaskStore). Jangan mengosongkan, menghapus, atau mengubah perilakunya untuk pelajar. Alur pengajar berhenti memakainya.
File yang belum ada di daftar: berhenti dan tanyakan sebelum mengubahnya.
Pembagian ditentukan dengan Find Usages dan membaca alur navigasi, bukan dari nama file.

## 3\. PENGGANTIAN LAYAR LAMA (penyebab error sebelumnya)

Untuk setiap layar pengajar yang sudah ada dan menampilkan data dummy:

* Jika Activity lamanya ada di DAFTAR\_PENGAJAR: TULIS ULANG DI TEMPAT (nama class sama) agar semua titik masuk yang ada otomatis memakai layar baru.
* Jika Activity lamanya ada di DAFTAR\_BERSAMA: buat Activity baru berawalan "Pengajar" dan UBAH SEMUA titik masuk pengajar (bottom navigation pengajar, kartu kelas, tombol) agar membuka yang baru. Activity lama tetap untuk pelajar.
* Jangan pernah membiarkan layar lama dan layar baru hidup berdampingan dengan titik masuk pengajar yang masih mengarah ke yang lama.

## 4\. TEKNIS

* Kotlin, XML Views (bukan Compose). ViewBinding jika proyek sudah memakainya.
* MVVM: Activity/Fragment -> ViewModel (StateFlow) -> Repository (interface) -> sumber data.
* UI dan ViewModel TIDAK boleh import Firebase.
* Jangan menambah library/dependency baru. Ikuti pola proyek (DI yang ada, atau ViewModelFactory manual).
* Antar layar kirim hanya ID lewat Intent extra/arguments.

## 5\. DATA

* Model: data class biasa, semua properti punya default value, ada id.
* Setiap repository = interface + Empty + Fake. Pemilihan di SATU tempat (RepositoryProvider) lewat satu flag useFakeData = false. Default HARUS Empty dan TIDAK BOLEH bergantung pada BuildConfig.DEBUG atau build type.
* Semua Fake hanya ada di file PengajarFakeRepositories.kt (dan file Fake lain yang namanya berakhiran Fake). Tidak ada data contoh di file lain.
* Empty: baca = data kosong; tulis = Result.failure("Belum terhubung ke database"), tampil sebagai pesan error, bukan sukses palsu.
* Fake: tanggal dibuat relatif terhadap waktu sekarang. Pada Fake, operasi tulis boleh sukses.
* Baca lewat Flow. UiState: Loading, Success, Empty, Error. Pencarian memakai debounce.
* Statistik dan hitungan dihitung di ViewModel. Status berlangsung/selesai dihitung dari tenggat; field status di model hanya "draf"/"dipublikasikan".

## 6\. TAMPILAN

* Warna, ukuran, radius, spacing, font diambil dari gambar desain dan dicocokkan dengan resource yang ada. Resource baru diberi nama jelas. Jangan mengubah resource lama yang dipakai layar pelajar.
* Ikon dari res/drawable. Tambah ic\_\*.xml hanya jika sudah ada. Gunakan ikon vektor sesuai desain, bukan emoji.
* Semua daftar = RecyclerView + ListAdapter (DiffUtil). Jangan menulis item berulang di XML.
* DILARANG: teks data (nama, judul, tanggal, angka, status) di android:text layout, strings.xml, Adapter, atau kode di luar Fake. tools:text hanya untuk preview. Teks tetap (judul, label, hint, empty state) di strings.xml.
* Angka/teks contoh di Figma (20 menit, Pertemuan 6, dll.) jangan diisi otomatis. Field mulai kosong.
* Saat data kosong: top bar, tab, tombol aksi, kolom pencarian, chip filter, kartu statistik (angka 0) TETAP tampil. Hanya area data diganti empty state selaras tema.
* Loading: placeholder berbentuk kartu berukuran sama dengan aslinya, tanpa library.

## 7\. DEFINISI SELESAI (WAJIB untuk setiap tahap)

Sebuah tahap BELUM selesai sampai semua ini dibuktikan di laporan akhir:
a) Build lancar.
b) JALUR NAVIGASI: tulis jalur dari layar utama aplikasi sampai tiap layar tahap ini, dengan nama class di tiap langkah (mis. HomeActivity -> PengajarBottomNavHelper "Tugas" -> TugasActivity). Setiap layar harus bisa dicapai dari aplikasi asli tanpa mengubah kode.
c) BUKTI PENCARIAN: hasil pencarian teks dummy yang relevan ("Membuat UI Login Android", "Pemrograman Mobile", "Sistem Cerdas", "Basis Data", "Budi", "Nadia", "pelajar", angka statistik tertulis). Hasilnya hanya boleh ada di file Fake dan DAFTAR\_PELAJAR\_DILARANG.
d) BUKTI SUMBER DATA: untuk tiap layar, tulis satu baris "Layar X membaca dari Repository Y lewat ViewModel Z".
e) Default repository = Empty (tampilkan baris kode flag-nya).
f) Layar lama pengganti: nyatakan "ditulis ulang di tempat" atau "tidak lagi dipakai oleh titik masuk pengajar mana pun".
g) Perbarui CATATAN\_TAHAP.md (file diubah, komponen reusable, keputusan, TODO).
Lalu BERHENTI.

## 8\. CARA KERJA

* Awal tahap: baca ATURAN\_AI.md dan CATATAN\_TAHAP.md. Berikan rencana file maksimal 10 baris, lalu minta persetujuan.
* Kerjakan HANYA tahap yang diminta.
* Kuota/konteks hampir habis: berhenti di titik build hijau dan catat progres di CATATAN\_TAHAP.md.

## 9\. LINGKUP TAMBAHAN: PELAJAR MODE INSTITUSI (berlaku mulai sesi ini)

* Pekerjaan sekarang beralih ke UI PELAJAR mode institusi. Semua file berawalan/terkait "Pengajar" (PengajarBerandaActivity, PengajarTugasActivity, dst.) sekarang masuk DAFTAR\_PENGAJAR\_DILARANG — JANGAN disentuh sama sekali, berlaku kebalikan dari aturan sebelumnya.
* File pelajar yang sudah ada (TugasPelajarActivity, TugasPelajarInstitusiActivity, DetailTugasPelajarActivity, DetailTugasPelajarInstitusiActivity, DetailKelasPelajarActivity, TugasBerhasilPelajarInstitusi, dll.) sekarang BOLEH diubah/ditulis ulang — ini target kerja.
* Bottom navigation pelajar: Beranda, Kelas, AI, Aktivitas, Profil — BERBEDA dari bottom navigation pengajar (Beranda, Kelas, Tugas, AI, Profil). Jangan menyalin komponen bottom nav pengajar, buat/pakai yang khusus pelajar (mis. PelajarBottomNavHelper jika belum ada).
* Semua file baru untuk sesi ini diberi awalan/akhiran "Pelajar" dengan jelas.
* Fitur AI Asisten (chat): untuk tahap ini HANYA UI shell. Mengirim pesan menambahkan bubble ke daftar chat lokal (tanpa backend AI sungguhan). Tombol lampiran (Foto/Video/Dokumen/Ambil Foto) tampil sesuai desain tapi aksinya Toast TODO (permission kamera/galeri dikerjakan di sesi terpisah nanti). Tombol saran pertanyaan boleh mengisi kotak input saat diklik. Dropdown "Konteks Belajar" boleh TODO untuk ganti materi, tapi WAJIB menampilkan status yang benar: "Belum memilih materi" jika dibuka dari tab AI langsung, atau nama kelas+pertemuan jika dibuka dari Detail Kelas lewat tombol "Tanyakan Materi ke AI" — JANGAN ada default senyap.
* Fitur Diskusi: dikerjakan sebagai UI statis (daftar pesan dari Fake repository), BELUM real-time, kirim pesan menambah ke list lokal saja.




\## 10. SESI PENYELARASAN GAYA (berlaku selama tugas ini; menggantikan §1, §6, §7, dan larangan "Pengajar" di §9)

* 
* LINGKUP
* \- Mencakup UI PENGAJAR dan PELAJAR mode institusi. File berawalan "Pengajar" BOLEH diubah, tetapi HANYA untuk gaya (layout XML, drawable, resource inst\_\*, dan baris Kotlin yang murni soal gaya seperti warna ikon tab).
* \- DILARANG mengubah: id view, struktur dan urutan elemen, tab, alur navigasi, teks label, logika Kotlin, ViewModel, repository, provider, model, Intent extra, dan konfigurasi Firebase.
* \- Mode mandiri dan resource bersama (UiKit.kt, ClassUi.kt, ClassCards.kt, ClassActionSheet.kt, SuccessScreen.kt, themes.xml, colors.xml lama) hanya DIBACA.
* \- Layar bersama yang dibuka institusi (ProfilMenuActivity, ProfilSayaActivity, AiAssistantActivity, DiskusiActivity, dan sejenisnya) tidak diubah.
* 
* SUMBER GAYA
* \- Satu-satunya sumber nilai gaya: STYLE\_GUIDE\_MANDIRI.md. Bukan gambar desain, bukan Figma, bukan layout institusi lama.
* \- Nilai yang tidak ada di guide: tulis "TIDAK ADA DI GUIDE" dan tanyakan.
* \- Resource baru berawalan "inst\_". Jangan hardcode warna atau ukuran di layout. Jangan mengubah resource lama.
* \- Layar institusi tetap XML. Jangan diubah menjadi UI terprogram.
* 
* DEFINISI SELESAI UNTUK BATCH GAYA (menggantikan §7)
* a) Output asli ./gradlew :app:assembleDebug ditempel, bukan ringkasan.
* b) Daftar file yang diubah/dibuat dan resource inst\_ baru.
* c) Pernyataan tidak ada id view, struktur layar, atau logika Kotlin yang berubah (atau sebutkan yang berubah).
* d) Teks data di android:text yang ditemukan tapi tidak diubah (dilaporkan, bukan diperbaiki).
* e) Daftar elemen "TAFSIRAN" (tidak punya padanan di mandiri).
* f) Perbarui CATATAN\_TAHAP.md. Lalu BERHENTI dan tunggu "lanjut batch N".
* 
* CARA KERJA
* \- Awal sesi: baca ATURAN\_AI.md, CATATAN\_TAHAP.md, BUG\_DIKENAL.md, AUDIT\_HASIL.md, STYLE\_GUIDE\_MANDIRI.md, lalu buat rencana (bukan kode) dan minta persetujuan.
* \- Kerjakan satu batch per perintah, maksimal 10 file per batch.

