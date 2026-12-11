# ACUAN_KELAS_MANDIRI.md - Nilai gaya layar "Kelas Saya" mode mandiri (pelajar)

STATUS: DRAFT, BELUM FINAL. Sudah terbaca: UiKit.loadFonts/tv, root, topBar, scroll, bottomBar, primaryButton, outlineButton, input, bottomNav. Masih menunggu: (1) layout institusi (activity_kelas_pelajar_institusi.xml, item_kelas_pelajar.xml); (2) screenshot; (3) UiKit.tintedIcon (ukuran ikon di dalam kotak pencarian). Nilai di bawah SUDAH terverifikasi dari kode. Yang tidak ada di sini = "TIDAK ADA DI ACUAN": jangan menebak, tanyakan.
Sumber: DaftarKelasActivity.kt, ClassUi.kt (chip, progressBar, statusChip, listCard, homeCard), UiKit.kt (navIcon, icon, badge, divider, card, root).
URUTAN PADDING: angka "a/b/c/d" dibaca KIRI/ATAS/KANAN/BAWAH (sama dengan setPadding di Kotlin).
Prioritas: untuk layar Kelas, file ini menang atas ACUAN_BERANDA_MANDIRI.md bila nilainya berbeda (mis. padding layar).

## 1. Kerangka layar (DaftarKelasActivity.build)
| Elemen | Nilai |
| :--- | :--- |
| Latar | inst_bg (#F5FAFF); status bar dan navigation bar juga inst_bg (UiKit.root) |
| Padding atas konten | 20dp (UiKit.scroll padTop = 20) |
| Padding konten (UiKit.scroll) | kiri 20dp, atas 20dp (argumen padTop), kanan 20dp, bawah 24dp. TERKONFIRMASI. (Beranda memakai 16/20/16/28dp, jangan disamakan) |
| Judul "Kelas Saya" | teks biasa (bukan top bar), 26sp bold inst_navy |
| Baris pencarian | margin atas 16dp; isi: kotak pencarian + tombol urutkan |
| Kotak pencarian (UiKit.input) | tinggi 52dp, lebar sisa (weight 1), latar putih, radius 12dp, border 1dp inst_border, TANPA elevasi; padding kiri 16dp, atas 0, kanan 16dp, bawah 0; teks 15sp inst_navy; hint 15sp warna #9AABC4 (resource baru inst_hint_input, BERBEDA dari inst_hint #96A6BE milik Beranda pengajar); ikon ic_search di awal dengan jarak ke teks 12dp (ukuran ikon: UiKit.tintedIcon belum dibaca) |
| Tombol urutkan | kotak 52dp x 52dp, latar putih, radius 12dp, border 1dp inst_border, ikon ic_filter 24dp inst_primary di tengah, margin kiri 10dp |
| Chip filter (hanya mode non-mandiri) | margin atas 14dp; tiap chip tinggi 40dp, lebar sama (weight 1), jarak antar chip 8dp (margin kanan), teks 13,5sp bold, rata tengah, radius 12dp. Aktif: latar inst_primary, teks putih. Nonaktif: latar inst_disabled, teks inst_muted |
| Daftar kelas | margin atas 14dp; jarak antar kartu 12dp |
| Tombol "+ Gabung Kelas" | hanya mode mandiri. Bottom bar (UiKit.bottomBar): latar inst_bg, padding kiri 20dp, atas 8dp, kanan 20dp, bawah 16dp. Tombol primer (UiKit.primaryButton): tinggi 52dp, lebar penuh, radius 14dp, latar inst_primary, teks 16sp bold putih rata tengah. Institusi tidak punya tombol ini: jangan ditambahkan |
| Bottom nav (UiKit.bottomNav, dipakai semua layar tab selain Beranda) | garis atas 1dp inst_border, lalu baris dengan latar putih, padding kiri 8dp, atas 8dp, kanan 8dp, bawah 8dp, TANPA elevasi; item padding kiri 4dp, atas 6dp, kanan 4dp, bawah 6dp; ikon outline 24dp (aktif inst_primary, nonaktif inst_muted); label 11sp, jarak ikon-label 2dp (aktif bold inst_primary, nonaktif regular inst_muted). BERBEDA dari bottom nav Beranda (elevasi 8dp, padding 16/8/16/8dp, tanpa garis) |

## 2. Kartu kelas - dua versi
Mandiri memakai homeCard. listCard hanya untuk mode non-mandiri. Versi mana yang dipakai institusi ditentukan setelah item_kelas_pelajar.xml dibaca (elemen yang ada di item itu menentukan padanan).

### homeCard (layar mandiri)
| Elemen | Nilai |
| :--- | :--- |
| Kartu | UiKit.card: putih, radius 16dp, border 1dp inst_border, TANPA elevasi; padding kiri 16dp, atas 16dp, kanan 16dp, bawah 16dp |
| Baris atas | horizontal, gravity atas |
| Badge ikon | 64dp x 64dp, radius 14dp, latar inst_primary, ikon 34dp putih |
| Kolom teks | margin kiri 14dp, lebar sisa |
| Judul | 16sp bold inst_navy |
| Chip jenis kelas | jarak atas 4dp; 11,5sp bold, teks inst_primary, latar inst_soft, radius 8dp, padding kiri 10dp, atas 3dp, kanan 10dp, bawah 3dp, 1 baris ellipsize |
| Pengajar | "Pengajar: ..." 12,5sp inst_muted, jarak atas 4dp |
| Progres | jarak atas 8dp; bar tinggi 6dp (lebar sisa) tint inst_primary, jalur inst_soft; persen 12sp inst_muted, margin kiri 8dp |
| Baris statistik | jarak atas 16dp; 4 kolom sama lebar. Tiap kolom: ikon 20dp inst_muted, lalu margin kiri 6dp: angka 14sp bold inst_navy dan label 11sp inst_muted. Urutan: Peserta (ic_people), Materi (ic_folder), Tugas (ic_description), Kuis (ic_assignment_check) |

### listCard (mode non-mandiri)
| Elemen | Nilai |
| :--- | :--- |
| Kartu | UiKit.card (radius 16dp, border 1dp); padding kiri 16dp, atas 16dp, kanan 16dp, bawah 14dp |
| Badge ikon | 48dp, radius 12dp, latar inst_primary, ikon 26dp putih |
| Kolom teks | margin kiri 14dp; judul 16sp bold navy; subjudul "pengajar dan bidang" 11,5sp muted (jarak atas 2dp); chip jenis (jarak atas 8dp, nilai chip seperti di atas) |
| Menu | ikon ic_more_vert 22dp inst_muted di kanan atas |
| Baris info 1 | jarak atas 14dp; kiri: ic_calendar 14dp muted + teks 11,5sp muted (margin kiri 6dp), kanan: ic_people 14dp + "N peserta" |
| Baris info 2 | jarak atas 8dp: ic_clock 14dp + jadwal 11,5sp muted |

## 3. Chip status (statusChip)
Bentuk chip sama dengan chip jenis kelas (11,5sp bold, radius 8dp, padding 10/3/10/3dp). Warna: Selesai = teks inst_success di latar inst_success_soft; Sedang = teks inst_primary di latar inst_soft; selain itu = teks inst_muted di latar inst_disabled.

## 4. Tampilan kosong
| Kondisi | Nilai |
| :--- | :--- |
| Belum punya kelas (mandiri) | wadah vertikal rata tengah, padding kiri 16dp, atas 40dp, kanan 16dp, bawah 16dp; badge ikon 64dp bulat (radius 32dp) latar inst_soft ikon 28dp inst_primary (ic_book); judul "Belum ada kelas" 16sp bold inst_navy rata tengah (jarak atas 16dp); deskripsi 13sp inst_muted rata tengah (jarak atas 6dp) |
| Pencarian tanpa hasil | sama, ikon ic_search, judul "Kelas tidak ditemukan" |
| Tampilan kosong non-mandiri | padding kiri 16dp, atas 48dp, kanan 16dp, bawah 16dp; tanpa badge; judul 16sp bold navy, deskripsi 13sp muted (jarak atas 6dp); tombol primer (tinggi 52dp, jarak atas 20dp) hanya mode mandiri |

## 5. Pemetaan ke institusi (struktur institusi TIDAK berubah)
- Hanya elemen yang SUDAH ADA di layout institusi yang diberi gaya di atas. Tombol urutkan, chip filter, dan "+ Gabung Kelas" ditambahkan HANYA jika sudah ada di layout institusi.
- Padding layar institusi: ikuti nilai di atas hanya setelah padding horizontal 20dp terkonfirmasi.

## 5b. Font (terverifikasi)
UiKit.tv mencoba memuat Inter dari assets/fonts, tetapi hasil pengecekan di proyek (Get-ChildItem app\src\main\assets\fonts) kosong: tidak ada file font. Jadi mandiri memakai font bawaan Android: regular = default sistem, tebal = setTypeface(null, BOLD). Hanya dua bobot (regular dan bold); tidak ada bobot medium.
Aturan untuk institusi: teks regular tanpa fontFamily khusus (atau sans-serif); teks tebal memakai textStyle="bold". Hindari android:fontFamily="sans-serif-medium" pada teks tebal (mandiri tidak punya bobot medium; hasilnya bisa tampak lebih berat). Jangan menyalin font apa pun ke res/font.
Catatan: bila file Inter suatu saat ditambahkan ke assets/fonts, penyamaan font menjadi tugas baru.
Catatan: EditText buatan UiKit.input tidak memanggil loadFonts, jadi teks di kotak pencarian memakai font sistem.

## 5c. Komponen kerangka layar lain (dipakai layar mandiri berikutnya)
| Elemen | Nilai |
| :--- | :--- |
| Top bar (UiKit.topBar) | padding kiri 20dp, atas 16dp, kanan 20dp, bawah 8dp; tombol kembali ic_back 32dp; judul 20sp bold inst_navy, margin kiri 16dp |
| Tombol primer | tinggi 52dp, radius 14dp, latar inst_primary, teks 16sp bold putih |
| Tombol outline | tinggi 52dp, radius 14dp, latar putih, border 1dp inst_border, teks 16sp bold inst_primary |
| Input (UiKit.input) | lihat bagian 1 |

## 6. Belum terbaca (jangan ditebak)
- UiKit.tintedIcon (ukuran dan tint ikon di dalam UiKit.input).
- Layout institusi: activity_kelas_pelajar_institusi.xml dan item_kelas_pelajar.xml.

## 7. Koreksi terhadap keputusan lama (dari kode, bukan dari guide awal)
- Radius tombol mandiri 14dp (bukan 10dp). Radius input/pencarian di layar form dan Kelas 12dp (bukan 10dp). Pencarian Beranda 14dp.
- inst_bg_btn_primary, inst_bg_btn_outline, dan inst_bg_input saat ini 10dp dan perlu dikoreksi sebelum dipakai layar mana pun.
- Bottom nav mandiri punya DUA gaya: Beranda (elevasi 8dp) dan layar tab lain (garis atas 1dp). Helper institusi saat ini hanya meniru gaya Beranda.
## 9. Catatan: urutan parameter UiKit.badge
UiKit.badge(ctx, ikon, warnaIkon, warnaLatar, kotakDp, radiusDp, ikonDp). Contoh: badge(...,64,14,34) = kotak 64dp, radius 14dp, ikon 34dp. Empty state "Belum ada kelas": badge(...,64,32,28) = kotak 64dp bulat, ikon 28dp (bagian 4 sudah dikoreksi; versi awal salah membalik radius dan ikon).

## 10. Pemetaan K5: Detail Kelas pelajar institusi (layout dan Kotlin sudah dibaca)
Sumber nilai: DetailKelasPelajarActivity (build untuk kelas non-mandiri, buildMandiri, topBar, meetingCard, meetingCardMandiri) dan UiKit. Struktur institusi TIDAK berubah. Padding dibaca kiri/atas/kanan/bawah. Urutan UiKit.badge: kotak, radius, ikon.

### 10a. activity_detail_kelas_pelajar_institusi.xml
| Elemen | Nilai target |
| :--- | :--- |
| Latar root | @color/inst_bg |
| Top bar | padding kiri 20dp, atas 16dp, kanan 12dp, bawah 8dp, tinggi wrap_content (hapus tinggi 54dp); tombol kembali ic_back 32dp tint inst_navy; judul "Detail Kelas" 20sp bold inst_navy, margin kiri 16dp; tombol menu 40dp dengan padding 8dp (ikon 24dp) tint inst_navy |
| Konten scroll | padding kiri 20dp, atas 8dp, kanan 20dp, bawah 24dp |
| Kartu besar | cardCornerRadius @dimen/inst_radius_card, elevation 0dp; wadah dalam latar inst_bg_card_large; padding 16dp semua sisi (tetap) |
| Badge materi | 64dp, latar inst_bg_badge_header (inst_primary, radius 16dp), ikon 34dp tint inst_white |
| Judul materi | 20sp bold inst_navy; kolom teks margin kiri 14dp |
| Chip pertemuan | teks 11,5sp bold inst_primary, latar inst_bg_chip_info (inst_soft, radius 8dp), padding kiri 10dp, atas 3dp, kanan 10dp, bawah 3dp, tinggi wrap_content (hapus 22dp), jarak atas 6dp |
| Baris dosen | jarak atas 16dp, tinggi wrap_content; avatar 40dp bulat, inisial 14sp bold (warna latar tetap dari Kotlin); nama 13,5sp bold inst_navy; keterangan/tanggal 12sp inst_muted, jarak atas 1dp; kolom teks margin kiri 12dp |
| Bar tab | latar inst_bg_tab_bar (putih, radius 16dp, border 1dp), padding 4dp semua sisi, tinggi wrap_content (hapus 38dp), jarak atas 18dp |
| Tab | tinggi 38dp, lebar sama, jarak antar tab 0, teks 12sp. Aktif: latar inst_bg_chip_filter_active, teks inst_white, bold. Nonaktif: tanpa latar, teks inst_muted, regular |
| Judul bagian ("Pendahuluan", "File Materi") | jarak atas 18dp; 14sp bold inst_navy; ikon 16dp tint inst_muted, margin kiri teks 8dp (ikon = TAFSIRAN) |
| Isi pendahuluan | 13sp inst_muted, line spacing 2dp, jarak atas 6dp |
| Daftar file | jarak antar item 10dp |
| Baris tombol atas | jarak atas 18dp; dua tombol, jarak antar tombol 12dp (6dp + 6dp tetap) |
| Tombol "Buka Materi" | tinggi 52dp, latar inst_bg_btn_outline, teks 16sp bold inst_primary |
| Tombol "Tandai Selesai" | tinggi 52dp, latar inst_bg_btn_success (solid inst_success, radius inst_radius_button), teks 16sp bold inst_white (warna success = TAFSIRAN, mandiri tidak punya) |
| Tombol "Tanyakan Materi ke AI" | jarak atas 12dp, tinggi 52dp, latar inst_bg_btn_primary, teks 16sp bold inst_white |

### 10b. item_file_materi_pelajar.xml
| Elemen | Nilai target |
| :--- | :--- |
| CardView | cardCornerRadius @dimen/inst_radius_card, elevation 0dp, margin bawah 10dp; wadah dalam latar inst_bg_card_large; padding 14dp semua sisi; tinggi wrap_content (hapus 56dp) |
| Badge ikon file | 44dp, latar inst_bg_badge_class (inst_primary, radius 12dp), ikon 22dp tint inst_white |
| Nama file | 14sp bold inst_navy; kolom teks margin kiri 12dp |
| Ukuran file | 11,5sp inst_muted, jarak atas 4dp |
| Aksi ("Buka") | 12,5sp bold inst_primary (TAFSIRAN) |

### 10c. Resource baru K5
- Drawable: inst_bg_tab_bar (putih, radius @dimen/inst_radius_card, border 1dp inst_border), inst_bg_btn_success (solid inst_success, radius @dimen/inst_radius_button), inst_bg_badge_header (solid inst_primary, radius @dimen/inst_radius_card), inst_bg_chip_info (solid inst_soft, radius @dimen/inst_radius_chip_small).
- Dimen: pakai yang ada (inst_radius_card, inst_radius_chip_small, inst_radius_button, inst_radius_badge). Jika ada yang belum ada, tambahkan dan laporkan.
- Drawable lama bg_detail_kelas_pelajar_*, bg_beranda_pelajar_*, bg_stat_blue JANGAN diubah isinya.

### 10d. Kotlin
DetailKelasPelajarInstitusiActivity.kt baris 87 (tvDosenAvatar.background = UiKit.rounded(..., warna, 16)): ganti radius 16 menjadi 20 supaya avatar 40dp bulat; JANGAN mengubah pemilihan warna atau logika. Kotlin lain (adapter file materi) hanya jika menimpa gaya (langkah 1 prompt).
## 11. Pemetaan K6: Tugas pelajar institusi (daftar dan item)
Sumber nilai: TugasPelajarActivity mandiri (build, refreshChips, renderList, statusChip, taskCard), UiKit.topBar dan UiKit.scroll. Struktur institusi TIDAK berubah. Padding dibaca kiri/atas/kanan/bawah.

### 11a. activity_tugas_pelajar_institusi.xml
| Elemen | Nilai target |
| :--- | :--- |
| Latar root | @color/inst_bg |
| Top bar | padding kiri 20dp, atas 16dp, kanan 20dp, bawah 8dp, tinggi wrap_content (hapus 54dp); tombol kembali 32dp tint inst_navy; judul "Tugas" 20sp bold inst_navy, margin kiri 16dp; tombol menu 40dp dengan padding 8dp (ikon 24dp) tint inst_navy (menu = TAFSIRAN, mandiri tidak punya) |
| Konten | padding kiri 20dp, atas 12dp, kanan 20dp, bawah 24dp |
| Chip filter (3) | tinggi 40dp, lebar sama, teks 13sp bold, rata tengah, margin kanan 8dp pada ketiga chip (hapus margin kiri 6dp). Aktif: latar inst_bg_chip_filter_active, teks inst_white. Nonaktif: latar inst_bg_chip_filter_inactive, teks inst_muted |
| Wadah daftar | margin atas 16dp |
| Teks kosong | 13sp inst_muted (struktur beda dari mandiri = TAFSIRAN, jangan diubah) |

### 11b. item_tugas_pelajar_institusi.xml
| Elemen | Nilai target |
| :--- | :--- |
| CardView | cardCornerRadius @dimen/inst_radius_card, elevation 0dp, margin bawah 12dp; wadah dalam latar inst_bg_card_large; padding kiri 16dp, atas 16dp, kanan 12dp, bawah 16dp |
| Badge | 48dp, latar badge biru radius 12dp (lihat 11c), ikon 26dp tint inst_white; kolom teks margin kiri 14dp |
| Judul tugas | 15sp bold inst_navy; baris judul tinggi wrap_content (hapus 19dp) |
| Menu | ic_more_vert 22dp tint inst_muted |
| Mata kuliah | 12,5sp inst_muted, jarak atas 4dp |
| Tenggat | 11,5sp inst_muted, jarak atas 6dp (mandiri punya ikon jam 13dp; institusi tidak punya elemen ikon: jangan ditambah = TAFSIRAN) |
| Chip status | tinggi wrap_content (hapus 22dp), jarak atas 10dp, teks 11,5sp bold, padding kiri 10dp, atas 3dp, kanan 10dp, bawah 3dp. Belum: teks inst_status_red di latar inst_bg_chip_status_red. Menunggu: teks inst_status_wait di latar inst_bg_chip_status_wait. Dinilai: teks inst_success di latar inst_bg_chip_status_done |

### 11c. Resource baru K6
- Warna: inst_status_red = #E5484D, inst_status_wait = #D98200, inst_status_wait_bg = #FFF1D6 (inst_danger_soft, inst_success, inst_success_soft sudah ada).
- Drawable: inst_bg_chip_status_red (solid inst_danger_soft, radius @dimen/inst_radius_chip_small), inst_bg_chip_status_wait (solid inst_status_wait_bg, radius sama), inst_bg_chip_status_done (solid inst_success_soft, radius sama).
- Badge kartu: pakai inst_bg_badge_class bila ada. Jika tidak ada, pakai drawable badge K4 (inst_bg_box_r12) HANYA bila isinya solid inst_primary dengan radius 12dp. Jika keduanya tidak sesuai, buat inst_bg_badge_class (solid inst_primary, radius @dimen/inst_radius_badge).
- Chip filter: inst_bg_chip_filter_active dan inst_bg_chip_filter_inactive (sudah ada dari K4).
- Drawable lama bg_tugas_pelajar_* JANGAN diubah isinya.

### 11d. Kotlin
TugasPelajarInstitusiActivity.kt baris sekitar 105 sampai 112 (selectedBg, unselectedBg, Color.parseColor("#74869F")): ganti ke drawable inst_bg_chip_filter_active/inactive dan warna inst_muted (ContextCompat.getColor). Adapter tugas: bila mengganti background atau warna teks chip status dengan drawable/warna lama (bg_tugas_pelajar_badge_*, #FF6171, dan sejenisnya), ubah HANYA baris gaya itu ke resource di 11c. Jangan menyentuh logika.