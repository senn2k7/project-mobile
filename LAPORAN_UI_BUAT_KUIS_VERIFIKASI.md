# LAPORAN PENGECEKAN UI BUAT KUIS (PENGAJAR INSTITUSI)

## 1. Analisis Visual (Berdasarkan Gambar Acuan)
Gambar yang dikirim adalah acuan desain final (Figma/WhatsApp Capture) yang harus ditiru 100%.

### A. Komponen Form (Gambar 1-4)
- **Header:** "Buat Kuis" dengan ikon panah tebal di kiri. (Sudah Sesuai)
- **Input Group:** Label bold di atas, field rounded (12-16dp) dengan ikon di kiri.
- **Jadwal:** Field "Jadwal Mulai" & "Jadwal Selesai" memiliki ikon kalender. (Sudah Sesuai)
- **Pertemuan:** Chips "Umum" dan "Pertemuan 1" (pill style). (Sudah Sesuai)
- **Durasi:** Stepper bergaya modern (nilai di kiri, tombol +/- di kanan dalam satu box). (Sudah Sesuai)
- **Soal PG:** 
  - Circle badge (A-D) dengan latar biru muda jika tidak terpilih.
  - Circle badge Hijau dengan centang (atau teks putih) jika terpilih sebagai kunci.
  - Teks "Hapus soal" di pojok kiri bawah kartu soal warna merah/danger. (Sudah Sesuai)
- **Footer:** Tombol "Batal" (Outline, berat 1) dan "Simpan Kuis" (Primary, berat 2). (Sudah Sesuai)

### B. Halaman Sukses (Gambar 5)
- Ikon centang hijau besar di lingkaran.
- Judul: "Kuis Berhasil Diunggah" (Bold, Navy).
- Ringkasan: Kelas, Pertemuan, Judul Kuis, Jumlah Soal, Durasi, Status (Badge Hijau).
- Tombol: "Lihat Kuis" (Primary) dan "Kembali ke Kelas" (Outline).

## 2. Temuan Gap (Perlu Perbaikan)
Setelah membandingkan kode `PengajarBuatKuisActivity.kt` dengan gambar:

1. **Warna Kunci Jawaban (PG):**
   - Saat ini: `tv.background = UiKit.rounded(this, if (on) success else soft, 18)` (Bulatan hijau polos).
   - Acuan: Hijau dengan teks putih (Sesuai kode saat ini, tapi perlu dipastikan warnanya pas dengan `inst_success`).
   
2. **Padding & Spacing:**
   - Acuan memiliki spacing antar kartu yang sangat konsisten (~14-16dp). Kode saat ini memakai `top = 14`.
   
3. **Format Tanggal:**
   - Kode saat ini: `dd MMMM yyyy, HH:mm`. Acuan: `12 Desember 2026, 18:24`. (Sudah Sesuai).

4. **Status di Halaman Sukses:**
   - Kode saat ini memakai `ClassUi.chip`. Perlu dipastikan badge "Telah dipublikasikan" di halaman sukses menggunakan token `inst_success` dan `inst_success_soft`.

## 3. Rencana Tindakan
Saya akan melakukan perbaikan minor untuk memastikan kemiripan 100%:
1. Memastikan warna bulatan kunci jawaban PG menggunakan `success` (Hijau) saat terpilih.
2. Memastikan teks "Daftar Soal (N)" menggunakan ukuran font yang sedikit lebih besar (17f bold navy).
3. Verifikasi final layout pada device.

**Keputusan:** Apakah kamu ingin saya langsung terapkan perbaikan minor ini atau ada bagian spesifik yang menurutmu belum mirip?
