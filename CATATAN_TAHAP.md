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
- **Sesi Penyelarasan Gaya (Batch 1)**: Pembuatan fondasi resource `inst_colors.xml`, `inst_dimens.xml`, 6 drawable `inst_`, serta penyelarasan `PelajarBottomNavHelper.kt` & `PengajarBottomNavHelper.kt`.
- **Sesi Penyelarasan Gaya (Batch 2)**: Penyelarasan layar `activity_beranda_pelajar_institusi.xml` dan `activity_pengajar_beranda.xml`.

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
