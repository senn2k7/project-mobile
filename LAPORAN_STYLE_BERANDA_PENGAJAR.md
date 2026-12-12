# Laporan Rencana: Penyesuaian Style Beranda Pengajar Institusi

Status: LAPORAN UNTUK PERSETUJUAN — belum ada kode/layout yang diubah.
Branch: style-institusi
Tanggal: 12 Desember 2026

## 1. Ruang lingkup yang diminta

- Samakan **style** UI Beranda Pengajar Institusi dengan UI Beranda Pelajar Institusi.
- **Tata letak jangan diubah**: urutan elemen, jumlah kartu statistik (tetap 4),
  isi kartu kelas Pengajar (tetap judul / subtitle / jumlah pelajar / menu),
  dan navigasi tab tetap seperti sekarang.
- **Hanya Pengajar Institusi**: mode Mandiri, Pelajar Institusi, dan layar
  Pengajar lain tidak disentuh.

## 2. Acuan dibandingkan

Acuan style (Pelajar Institusi):
- `app/src/main/res/layout/activity_beranda_pelajar_institusi.xml`
- `app/src/main/java/com/example/projectmobile/BerandaPelajarInstitusiActivity.kt`
- `app/src/main/java/com/example/projectmobile/PelajarBottomNavHelper.kt`
- `app/src/main/res/layout/item_kelas_pelajar.xml`

Target (Pengajar Institusi Beranda):
- `app/src/main/res/layout/activity_pengajar_beranda.xml`
- `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarBerandaActivity.kt`
- `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarBottomNavHelper.kt`
- `app/src/main/res/layout/item_kelas_pengajar.xml`
- `app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarKelasAdapter.kt`

Screenshot Pengajar yang dikirim juga diperiksa: struktur header → search →
4 statistik → "Kelas Saya" → 3 kartu kelas → bottom nav sudah sejajar
dengan Pelajar, jadi pekerjaan ini murni penyelarasan nilai visual.

## 3. Temuan: yang sudah sama (tidak perlu diubah)

- Warna latar layar: `@color/inst_bg` di kedua layar.
- Warna status/navigation bar di Activity: `Color.rgb(245, 250, 255)` di kedua sisi.
- Bottom navigation: `PengajarBottomNavHelper` dan `PelajarBottomNavHelper`
  memakai drawable, elevasi, padding, ukuran ikon/teks, dan warna aktif/nonaktif
  yang identik (`inst_primary` / `inst_muted`). Tidak perlu diubah.
- Kartu statistik: ikon tile 28dp, ikon 16dp, angka 18sp bold navy,
  label 10sp muted, padding kartu 10/8/10 sudah identik.
- Judul section "Kelas Saya" (18sp bold navy) dan tombol "Lihat Semua"
  (chip biru, 13sp bold primary, minHeight 36dp) sudah identik.
- Gaya kartu kelas: radius 16dp, elevasi 0, stroke border 1dp — secara visual
  sudah sama, hanya penulisannya masih hardcode (lihat 4.5).

## 4. Rencana perubahan style (hanya Pengajar Institusi)

Urutan elemen dan konten tidak berubah; yang diubah hanya nilai visual
(spacing, ukuran, tipografi, drawable) agar sama dengan Pelajar.

### 4.1 Header

- Avatar: saat ini emoji "👤" 48dp tanpa warna/teks. Samakan dengan Pelajar:
  52dp, background `@drawable/inst_bg_chip_soft`, teks inisial nama 16sp bold
  `@color/inst_primary`. Activity mengisi `NameUtils.getInisial(profil.nama)`
  (util yang sama dipakai Pelajar). Nama kosong → "?" sama seperti Pelajar.
- Jarak avatar ke teks: 12dp → 14dp (samakan Pelajar).
- Sapaan: pakai string resource `@string/halo_sapaan` ("Halo, %s! 👋") di
  Activity, bukan hardcode "Halo, Pak Budi! 👋" di layout/Kotlin. Teks
  placeholder layout dikosongkan/`tools:text` agar tidak ada nama hardcode.
  Ukuran 20sp bold navy tetap sama.
- Subtitle: jarak atas 3dp → 4dp (samakan Pelajar). Teks tetap
  "Selamat mengajar di TemanStudi" lewat `@string/sub_selamat_belajar`.

### 4.2 Search bar

- Tinggi: 48dp → 52dp (samakan Pelajar).
- Jarak atas: 16dp → 24dp (samakan Pelajar).
- Padding: horizontal 14dp → start 16dp, end 8dp (samakan Pelajar).
- Ikon: 18dp → 20dp; jarak ikon ke teks: 10dp → 12dp (samakan Pelajar).
- Hint: pakai `@string/cari_kelas_hint` yang sudah ada
  ("Cari kelas, materi, atau tugas...") menggantikan hardcode; warna hint
  `@color/inst_hint` → `@color/inst_muted` (samakan Pelajar).
- Teks input: 13sp → 14sp, tambah `fontFamily="sans-serif"` (samakan Pelajar).
- Background `inst_bg_search` (radius `@dimen/inst_radius_search`) dan
  elevasi search tetap sama. Listener/IME tidak diubah.

### 4.3 Baris 4 statistik

- Jarak atas baris: 16dp → 20dp (samakan Pelajar).
- Jarak antar kartu: 8dp → 10dp (margin 5dp per sisi, samakan Pelajar).
  Jumlah kartu tetap 4; lebar tiap kartu tetap dibagi rata.
- Angka, label, ikon tile, warna tile (biru/oranye/ungu/hijau) tidak diubah
  karena sudah identik dengan Pelajar. Container tetap `LinearLayout`
  dengan `inst_bg_tile` + elevasi yang sama — tidak dibungkus CardView
  agar hierarki layout tidak berubah.

### 4.4 Section "Kelas Saya"

- Jarak atas header section: 24dp → 28dp; tambah margin bawah 12dp;
  margin atas RecyclerView 12dp → 0. Hasil akhirnya jarak header ke daftar
  kartu sama seperti Pelajar (12dp). Urutan dan posisi elemen tetap.
- Teks tombol: hardcode "Lihat Semua >" → `@string/lihat_semua`
  ("Lihat Semua ›"), sama seperti Pelajar memakai resource.

### 4.5 Kartu kelas (item_kelas_pengajar.xml + PengajarKelasAdapter)

Hanya nilai style; struktur kartu Pengajar (ikon kiri, blok teks,
kebab kanan) dan isi (judul, "Universitas • Kelas A", "28 pelajar") tetap.

- Ganti hardcode ke token Pelajar:
  - `app:cardBackgroundColor="@color/white"` → `@color/inst_white`
  - `app:strokeColor="#DCE7F4"` → `@color/inst_border`
  - `app:strokeWidth="1dp"` → `@dimen/inst_stroke`
  - `app:cardCornerRadius="16dp"` → `@dimen/inst_radius_card`
  - Warna teks `#19365F` → `@color/inst_navy`, `#7186A5` → `@color/inst_muted`,
    `#1D5EFF` → `@color/inst_primary`, tint ikon `@color/white` → `@color/inst_white`,
    tint kebab `#19365F` → `@color/inst_muted` (samakan Pelajar).
- Padding dalam kartu: 16dp → 10dp (samakan Pelajar) sehingga kartu lebih
  ringkas seperti kartu Pelajar.
- Jarak ikon ke teks: 16dp → 11dp (samakan Pelajar).
- Ukuran ikon tile: 48dp → 42dp, ikon 24dp → 22dp (samakan Pelajar).
  Radius dinamis di adapter tetap 12dp (sudah sama dengan Pelajar).
- Tipografi (samakan Pelajar):
  - Judul: 16sp → 12sp bold navy (tetap `sans-serif-medium` seperti kedua layar).
  - Subtitle: 13sp → 10sp muted.
  - Baris pelajar: 13sp → 9sp bold `inst_primary` (skala caption Pelajar;
    warna primer dan bold dipertahankan karena ini metrik penting Pengajar).
- Fallback warna ikon di `PengajarKelasAdapter` yang masih hardcode
  `"#1D5EFF"` diganti `ContextCompat.getColor(..., R.color.inst_primary)`
  sesuai konvensi proyek. Warna per kelas (`kelas.warna` dari data) tetap
  dipakai apa adanya — tidak diubah.
- Kebab menu: hanya warna tint yang disamakan ke `inst_muted`; ukuran
  32dp dipertahankan agar area sentuh tetap nyaman (Pelajar memakai 14dp
  di dalam baris judul, strukturnya beda — tidak dipaksakan).

### 4.6 Padding halaman

- Padding atas isi: 16dp → 20dp; padding bawah: 24dp → 28dp (samakan Pelajar).
  Padding horizontal tetap 16dp.

## 5. Berkas yang akan diubah bila disetujui

1. `activity_pengajar_beranda.xml` — nilai style di 4.1–4.4, 4.6.
2. `PengajarBerandaActivity.kt` — sapaan via `halo_sapaan`, inisial avatar,
   tanpa hardcode nama; status bar dan navigasi tidak diubah.
3. `item_kelas_pengajar.xml` — token warna/radius dan nilai style di 4.5.
   Perhatian: layout item ini juga dipakai layar "Kelas Saya" Pengajar.
   Perubahan di sini hanya nilai visual (token & ukuran) sehingga kedua
   layar ikut rapi; struktur dan data tidak berubah. Jika ingin dibatasi
   khusus Beranda, perlu layout item terpisah — mohon keputusan di 7.
4. `PengajarKelasAdapter.kt` — fallback warna ke token (4.5).
5. `strings.xml` — tidak perlu entri baru; semua string yang dibutuhkan
   (`halo_sapaan`, `cari_kelas_hint`, `lihat_semua`, `sub_selamat_belajar`)
   sudah ada.

Tidak diubah: `PengajarBottomNavHelper.kt`, `inst_*` drawable/dimens/colors,
layout & kode Pelajar, mode Mandiri, manifest, ViewModel/repository/model.

## 6. Verifikasi setelah pengerjaan (bila disetujui)

1. `./gradlew.bat :app:assembleDebug` — harus `BUILD SUCCESSFUL`.
2. `./gradlew.bat :app:testDebugUnitTest`.
3. Install ke device, buka Beranda Pengajar Institusi, screenshot, dan
   bandingkan dengan screenshot Pelajar: avatar inisial, search 52dp,
   jarak statistik 10dp, kartu kelas ringkas dengan token warna.
4. Pastikan `git status` hanya memuat berkas di 5 (plus kondisi kerja
   `useFakeData` yang sudah ada sebelumnya — file itu tidak akan disentuh
   oleh pekerjaan ini).

Catatan kondisi kerja saat laporan dibuat: `PengajarRepoConfig.kt` sudah
berstatus modified (`useFakeData = true`) sebelum laporan ini. Itu di luar
pekerjaan ini dan tidak akan diubah/dimasukkan atas dasar laporan ini.

## 7. Keputusan yang perlu persetujuan

A. Setuju dengan rencana di 4–5, termasuk kartu kelas yang lebih ringkas
   (padding 10dp, judul 12sp) dan avatar inisial menggantikan emoji.
B. Setuju, tetapi kartu kelas tetap ukuran sekarang (hanya ganti hardcode
   warna ke token) — padding/tipografi/ikon tidak diubah.
C. Setuju, tetapi item kartu khusus Beranda harus terpisah dari layar
   "Kelas Saya" agar layar lain tidak ikut berubah sama sekali.
D. Revisi dulu — sebutkan bagian yang mau diubah.

Balas A/B/C/D, lalu baru pengerjaan dimulai.
