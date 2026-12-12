# Laporan Rencana: Menerapkan Halaman AI Pelajar Institusi ke Halaman AI Pengajar Institusi

Status: LAPORAN UNTUK PERSETUJUAN — TIDAK ADA KODE YANG DIUBAH HARI INI.
Ruang lingkup: mode Pengajar Institusi saja; mode lain (Pelajar Institusi, Mandiri, dll.) tidak disentuh.

## 1. Yang diminta
- Halaman AI pada **mode Pelajar Institusi** (`KelolaAiAsistenPelajarActivity` + `activity_kelola_ai_asisten_pelajar.xml`) sudah dianggap benar.
- Halaman AI pada **mode Pengajar Institusi** saat ini masih memakai `AiAssistantActivity` (Kotlin murni, UI dibuat programatik, emoji, style lama) — berbeda layout & style.
- Ingin halaman AI Pengajar dibuat seperti halaman AI Pelajar (acuan gambar: `C:\Users\Huseinnn\Downloads\WhatsApp Image 2026-12-12 at 02.52.25.jpeg`):
  - Kartu asisten (avatar robot, judul, subtitle, tombol `+`).
  - Kartu `Konteks Belajar`.
  - Area chat dengan RecyclerView.
  - Suggestion chips horizontal.
  - Lampiran (photo, video, document, camera, choose from device).
  - Input bar (attachment icon, edit text, send button).
  - Footer disclaimer.
  - Bottom nav 5 tab (Beranda, Kelas, AI, Aktivitas, Profil) — untuk Pengajar: Beranda, Kelas, Tugas, AI, Profil.
- Jika ikon AI di bottom nav diklik, halaman tersebut muncul (sudah benar secara navigasi, hanya tampilan yang diganti).

## 2. File yang akan di-touch (hanya Pengajar Institusi)
1. `app/src/main/res/layout/activity_ai_assistant_pengajar.xml`
   - Salinan dari `activity_kelola_ai_asisten_pelajar.xml`, dengan penyesuaian:
     - Ganti referensi helper bottom nav ke `PengajarBottomNavHelper`.
     - Ganti label/teks yang bersifat "belajar" jika perlu, tapi struktur & style tetap sama.
     - Bottom nav akan mengikuti `PengajarBottomNavHelper` (tab: Beranda, Kelas, Tugas, AI, Profil).
2. `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/AiAssistantActivity.kt`
   - Ganti implementasi dari `AiAssistantActivity` lama (Kotlin programatik, emoji) menjadi `AppCompatActivity` yang mengikat layout XML di atas.
   - Meniru logika `KelolaAiAsistenPelajarActivity`:
     - `chatAiRepo` & `kelasRepo` dari `PengajarRepositoryProvider`.
     - `PelajarChatAiAdapter` untuk RecyclerView chat.
     - Suggestion chips mengisi input bar.
     - Tombol lampir / popup lampiran.
     - Bottom nav via `PengajarBottomNavHelper.create(this, "AI")`.
     - Status/navigation bar tetap warna light.
3. `app/src/main/AndroidManifest.xml`
   - Jika `AiAssistantActivity` masih di-deklarasikan di root, tetap valid karena class-nya masih ada; tidak perlu perubahan kecuali ada perubahan package.
4. (Opsional, bila ada string hardcode) `app/src/main/res/values/strings.xml`
   - Jika ada teks UI yang di-hardcode di layout, pindahkan ke string resource sesuai aturan.

## 3. Yang TIDAK di-touch
- `KelolaAiAsistenPelajarActivity` & layout Pelajar (sudah benar, jadi acuan).
- `PelajarBottomNavHelper` (tidak diubah; hanya `PengajarBottomNavHelper` yang dipakai).
- Mode Pelajar Institusi, Mandiri, dan semua layar Pengajar lain (Kelas, Tugas, Detail, dll.) tidak diubah.
- Repository, model, dan fake data untuk AI tidak diubah (dipakai ulang dari `PengajarRepositoryProvider`).

## 4. Detail perubahan style/ikon (sesuai acuan gambar & layout Pelajar)
- **Kartu Asisten**
  - Avatar robot: pakai `ic_nav_robot` (atau ikon robot vektor) dalam `FrameLayout` dengan background `inst_bg_pastel_blue`.
  - Judul `TemanStudi AI Assistant` bold `inst_navy`.
  - Subtitle `Asisten belajar pribadi kamu` `inst_muted`.
  - Tombol `+`: `ic_add` / ikon plus, warna `inst_primary`.
- **Kartu Konteks Belajar**
  - Label `Konteks Belajar` `inst_muted`.
  - Nilai konteks: `kelas.namaMataKuliah — Pertemuan ${kelas.pertemuanKe}` atau `Belum memilih materi`.
  - Chevron down di kanan.
- **Chat RecyclerView**
  - Item user: `item_pesan_ai_user.xml` (bubble `inst_primary`).
  - Item bot: `item_pesan_ai_bot.xml` (bubble `inst_white` + ikon robot).
- **Suggestion Chips**
  - 4 chip horizontal (Jelaskan materi dengan sederhana, Buatkan rangkuman, Berikan contoh soal, Bantu aku memahami kode program).
  - Background chip: `inst_bg_chip_saran`, teks `inst_primary`, radius `inst_radius_chip_action`.
- **Lampiran / Attachment Popup**
  - Kartu putih, elevation `inst_elev_bottom_sheet`.
  - Opsi: Foto (`ic_camera`), Video (`ic_video`), Dokumen (`ic_description`), Ambil Foto (`ic_camera`), Pilih dari Perangkat (`ic_folder`).
  - Ikon di dalam lingkaran pastel sesuai warna (blue, purple, green, orange).
- **Input Bar**
  - Attachment icon `ic_attach`.
  - `EditText` hint `Tanyakan sesuatu...`, background `inst_bg_chat_input`, radius `inst_radius_chat_input`.
  - Tombol kirim: oval `inst_bg_send_oval` + `ic_send`.
- **Disclaimer footer**
  - Teks `Periksa kembali jawaban AI untuk memastikan keakuratannya.` ukuran kecil, warna `inst_muted`.
- **Bottom Nav**
  - Gunakan `PengajarBottomNavHelper.create(this, "AI")` sehingga tab Pengajar (Beranda, Kelas, Tugas, AI, Profil) muncul.
  - Background `inst_bg_bottom_nav` / `inst_bg_bottom_nav_line` sesuai kondisi Beranda/non-Beranda.
  - Ikon & label aktif: `inst_primary`, non-aktif: `inst_muted`.

## 5. Potensi masalah / catatan
- `AiAssistantActivity` saat ini masih dipakai oleh beberapa layar lama (Mandiri, Pengumpulan Tugas, dll.) lewat `UiKit.openTab` / `Intent`.
  - Jika class `AiAssistantActivity` diganti total, semua caller lama ikut terdampak.
  - Alternatif aman: buat class baru `KelolaAiAsistenPengajarActivity` (layout XML), lalu arahkan bottom nav Pengajar & semua link Pengajar Institusi ke class baru. `AiAssistantActivity` lama tetap dipakai mode lama, sehingga tidak melanggar "jangan ubah mode lain".
- Bottom nav di layout Pelajar memakai `PelajarBottomNavHelper`; di Pengajar harusnya `PengajarBottomNavHelper` agar tab "Tugas" ada, bukan "Aktivitas".

## 6. Keputusan yang diminta
- Apakah saya boleh lanjut membuat **class baru `KelolaAiAsistenPengajarActivity` + layout baru `activity_kelola_ai_asisten_pengajar.xml`** (pilihan paling aman, tidak menyentuh mode lain), atau tetap mengganti `AiAssistantActivity` lama?
- Apakah bottom nav di halaman AI Pengajar harus sama dengan `PengajarBottomNavHelper` (Beranda, Kelas, Tugas, AI, Profil) seperti saat ini?

## 7. Langkah eksekusi yang direkomendasikan (bila disetujui)
1. Buat layout `activity_kelola_ai_asisten_pengajar.xml` (salin dari `activity_kelola_ai_asisten_pelajar.xml`).
2. Buat `KelolaAiAsistenPengajarActivity.kt` di package `com.example.projectmobile.ui.pengajar.institusi` yang mengikat layout tersebut.
3. Ubah `PengajarBottomNavHelper` untuk mengarahkan tab `AI` ke `KelolaAiAsistenPengajarActivity` (bukan `AiAssistantActivity`).
4. Daftarkan `KelolaAiAsistenPengajarActivity` di `AndroidManifest.xml`.
5. Build & uji: tab AI di Pengajar Institusi menampilkan layout & style sama dengan Pelajar Institusi; bottom nav muncul; ikon & chip berfungsi; lampiran muncul.
6. `git status` & commit per batch (layout, activity, nav, manifest).

## 8. Status
- Laporan selesai; TIDAK ada perubahan kode/layout di repository saat ini.
- Menunggu persetujuan untuk eksekusi.
