# ACUAN_BERANDA_MANDIRI.md — Nilai gaya pasti Beranda mode mandiri (pelajar yang sudah punya kelas)

Sumber: kode asli yang sudah diverifikasi manual (HomeActivity.kt, ClassCards.kt, ClassUi.kt, UiKit.kt) dan dicocokkan dengan screenshot Beranda mandiri.
PRIORITAS: jika berbeda dengan STYLE_GUIDE_MANDIRI.md, file INI yang menang untuk elemen yang tercantum di sini.
Nilai yang tidak ada di file ini = "TIDAK ADA DI ACUAN": jangan menebak, tanyakan.

## 1. Token warna (pakai resource inst_*)

| Resource | Hex | Dipakai untuk |
| :--- | :--- | :--- |
| inst_bg | #F5FAFF | latar layar |
| inst_navy | #19365F | teks utama, ikon lonceng |
| inst_muted | #7186A5 | teks sekunder, ikon nonaktif (UiKit.MUTED). Catatan: HomeActivity memakai #758BA9 untuk subjudul/hint; selisihnya tidak terlihat, abaikan |
| inst_primary | #1D5EFF | aksen, ikon aktif, teks aktif (label nav aktif di HomeActivity memakai #2160F5; pakai inst_primary agar sama dengan ikonnya) |
| inst_border | #DCE7F4 | border kartu, lonceng, pencarian |
| inst_soft | #E8F0FF | chip kecil, jalur progress |
| inst_pastel_blue (baru) | #E8F2FF | chip "Lihat Semua", kotak ikon tile biru, kotak ikon empty agenda |
| inst_orange (baru) | #F57C00 | ikon tile "Tugas" |
| inst_pastel_orange (baru) | #FFF1E0 | kotak ikon tile "Tugas" |
| inst_purple (baru) | #7C4DE6 | ikon tile "Kuis" |
| inst_pastel_purple (baru) | #F3EDFF | kotak ikon tile "Kuis" |
| inst_dashed_bg (baru) | #F0F6FF | latar kartu "Gabung" bergaris putus-putus |

## 2. Nilai per elemen (Beranda mandiri)

| Elemen | Nilai | Sumber |
| :--- | :--- | :--- |
| Layar | padding kiri/kanan 16dp, atas 20dp, bawah 28dp; jarak antar-section 28dp; statistik 20dp di bawah pencarian; jarak antar tile 10dp | createStudentMandiriDashboard |
| Avatar | 52dp bulat, latar inst_soft, ikon person inst_primary, padding 26% | UiKit.avatar (baris 571) |
| Sapaan | 20sp bold inst_navy, 1 baris; subjudul 13sp muted, jarak 4dp; padding kiri teks 14dp | createStudentMandiriDashboard |
| Lonceng | lingkaran 44dp (radius 22), putih, border 1dp inst_border, ikon 22dp inst_navy, elevation 2dp, ripple | createStudentMandiriDashboard |
| Kolom pencarian | tinggi 52dp, margin atas 24dp, radius 14dp, putih, border 1dp, elevation 1dp, padding kiri 16dp kanan 8dp, ikon cari 20dp, hint 14sp muted (padding kiri 12dp), kotak filter 40dp ikon 22dp inst_primary | createStudentMandiriDashboard |
| Judul section | 18sp bold inst_navy | createStudentMandiriSectionHeader |
| Chip "Lihat Semua" | tinggi min 36dp, padding 14/6/8/6dp, latar inst_pastel_blue, radius 18dp, teks 13sp bold inst_primary, ikon ic_chevron_right 18dp inst_primary, ripple | createStudentMandiriSectionHeader |
| Tile statistik | padding 10/10/8/10dp, putih, radius 14dp, border 1dp inst_border, elevation 2dp; kotak ikon 28dp radius 8dp warna pastel; ikon 16dp warna aksen; angka 18sp bold inst_navy (jarak atas 8dp); label 10sp muted, 2 baris (jarak 2dp) | ClassCards.statTile (baris 188) |
| Kartu kelas | putih, radius 16dp, border 1dp inst_border, TANPA elevation, padding 16dp; badge 64dp radius 14dp latar inst_primary ikon putih 34dp; judul 16sp bold navy; chip (11.5sp bold, radius 8dp, padding 10/3dp, jarak atas 4dp); pengajar 12.5sp muted (jarak 4dp); progress setinggi 6dp (tint primary, jalur inst_soft) + persen 12sp muted; baris statistik jarak atas 16dp: ikon 20dp muted, angka 14sp bold navy, label 11sp muted (jarak ikon 6dp); jarak antar kartu 12dp | ClassUi.homeCard (baris 94), UiKit.card |
| Kartu "Gabung Kelas Baru" | tinggi 64dp, jarak atas 14dp, latar inst_dashed_bg, radius 16dp, garis putus-putus 1dp inst_primary (garis 6dp, jeda 4dp), padding horizontal 14dp; kotak plus 40dp bulat putih border #C8DAFC, ikon 22dp; judul 15sp bold primary; sub 12sp muted; panah kanan | createStudentJoinButton |
| Empty agenda | padding 16/18dp, putih, radius 16dp, border 1dp, elevation 1dp; kotak ikon 48dp radius 14dp inst_pastel_blue, ikon kalender 24dp primary; judul 15sp bold navy; deskripsi 12.5sp muted, line spacing 2dp; padding kiri teks 14dp | createStudentEmptyAgendaCard |
| Bottom nav | latar putih radius 0, TANPA border, elevation 8dp, padding 16dp kiri/kanan dan 8dp atas/bawah, TANPA tinggi tetap; item padding 4/6/4/6dp; ikon 24dp OUTLINE ic_nav_home, ic_nav_book, ic_nav_clipboard, ic_nav_robot, ic_nav_person (tint primary aktif, muted nonaktif); label 11sp (aktif bold), jarak ikon-label 2dp | HomeActivity.createBottomNav (baris 2151), UiKit.navIcon (baris 201) |

Pemetaan tab institusi ke ikon (tab dan urutannya TIDAK berubah): Beranda=ic_nav_home, Kelas=ic_nav_book, Tugas/Aktivitas=ic_nav_clipboard, AI=ic_nav_robot, Profil=ic_nav_person.

## 3. Resource baru yang dibutuhkan (nama jelas, awalan inst_)
- Dimens: inst_radius_card 16dp, inst_radius_tile 14dp, inst_radius_search 14dp, inst_radius_icon_box_lg 14dp, inst_radius_icon_box_sm 8dp, inst_radius_chip_action 18dp, inst_radius_chip_small 8dp, inst_elev_tile 2dp, inst_elev_search 1dp, inst_elev_bell 2dp, inst_elev_bottom_nav 8dp.
- Drawable: inst_bg_search (putih, radius 14dp, border 1dp), inst_bg_bell (oval putih, border 1dp), inst_bg_chip_action (inst_pastel_blue, radius 18dp), inst_bg_tile_icon_* (radius 8dp, tiga warna pastel), inst_bg_dashed_join (latar inst_dashed_bg, radius 16dp, stroke putus-putus), inst_bg_card_list/inst_bg_card_large yang ada tetap dipakai (radius 16dp untuk kartu kelas).
- inst_bg_bottom_nav: ganti menjadi putih polos tanpa border (elevation diberikan lewat kode/atribut, bukan border).
- Warna hex tidak boleh di-hardcode di layout atau drawable; semua lewat inst_colors.xml.

## 4. Yang TIDAK disamakan (struktur/konten institusi tetap)
Banner AI ungu, avatar berinisial, tab "Aktivitas", teks label, urutan elemen, id view, logika Kotlin. Elemen institusi yang tidak punya padanan di mandiri: tandai TAFSIRAN dan turunkan dari komponen mandiri terdekat.

## 5. Perubahan terhadap keputusan lama
- Radius kartu kelas: 16dp (UiKit.card), bukan 12dp.
- Pencarian Beranda: 52dp tinggi, radius 14dp (bukan 48dp/10dp).
- Elevasi: lonceng 2dp, pencarian 1dp, tile 2dp, empty agenda 1dp, bottom nav 8dp. Kartu kelas tanpa elevasi.
- Bottom nav: tanpa border dan tanpa tinggi tetap (bukan 70dp berborder).
- Chip "Lihat Semua" berbentuk pill soft; BUKAN teks polos.
- Tile statistik: kotak pastel dengan ikon berwarna; BUKAN kotak solid berikon putih.

## 6. Belum terbaca (jangan ditebak)
- UiKit.bottomNav (UiKit.kt sekitar baris 500): bottom nav yang dipakai layar mandiri selain Beranda. Jika berbeda dari HomeActivity.createBottomNav, tulis perbedaannya dan jangan dipakai untuk Beranda.

## 7. Tambahan khusus PENGAJAR (terverifikasi dari HomeActivity.createTeacherMandiriDashboard dan addTeacherDashboardWithClasses)
Acuan utama: Beranda pengajar mandiri yang SUDAH punya kelas. Struktur institusi (header, pencarian, 4 tile, Kelas Saya, tampilan kosong) adalah himpunan bagiannya. Untuk pengajar, bagian ini MENANG atas bagian 2 bila nilainya berbeda.

| Elemen | Nilai |
| :--- | :--- |
| Layar | padding 16dp kiri/kanan/atas, 24dp bawah; latar inst_bg |
| Avatar | 48dp bulat (bukan 52dp) |
| Teks header | judul 20sp bold inst_navy, 1 baris, ellipsize akhir; subjudul 13sp inst_muted; jarak antar baris 3dp; padding kiri teks 12dp. Urutan teks di institusi TIDAK dibalik: baris judul ("Halo, ...") memakai gaya judul, baris "Selamat mengajar..." memakai gaya subjudul |
| Lonceng | sama dengan bagian 2 (lingkaran 44dp, border 1dp, ikon 22dp inst_navy, elevation 2dp) |
| Kolom pencarian | margin atas 16dp; tinggi 48dp, radius 14dp, putih, border 1dp, elevation 1dp, padding horizontal 14dp; ikon cari 18dp inst_muted; teks 13sp inst_navy; hint 13sp inst_hint (#96A6BE); padding kiri teks 10dp. Tombol filter 48dp ada di mandiri tetapi TIDAK ada di institusi: jangan ditambahkan |
| Tile statistik | empat tile sama lebar, margin atas 16dp, jarak antar tile 8dp, tinggi wrap_content; isi tile sama dengan ClassCards.statTile di bagian 2 (padding 10/10/8/10dp, radius 14dp, border 1dp, elevation 2dp, kotak ikon 28dp radius 8dp, ikon 16dp BERWARNA, angka 18sp bold, label 10sp muted 2 baris) |
| Warna tile per urutan | 1 biru: ikon inst_primary, kotak inst_pastel_blue; 2 oranye: inst_orange / inst_pastel_orange; 3 ungu: inst_purple / inst_pastel_purple; 4 hijau: inst_green (#16A34A) / inst_pastel_green (#E8F8EE) |
| Judul section | margin atas 24dp; 18sp bold inst_navy |
| "Lihat Semua" | gaya chip seperti bagian 2 (latar inst_pastel_blue radius 18dp, padding 14/6/14/6dp, 13sp bold inst_primary, tinggi min 36dp). Teks tetap "Lihat Semua >" (tanda > tetap di teks; jangan menambah ikon) |
| Kartu kosong kelas (mandiri: createMandiriTeacherEmptyClassCard) | wadah putih, radius 20dp, border 1dp, elevation 2dp, padding 20dp, isi rata tengah; judul 18sp bold inst_navy (jarak atas 12dp); deskripsi 13sp inst_muted, line spacing 2dp (jarak atas 6dp). Terapkan HANYA bila elemen wadah sudah ada di layout institusi; jika tidak, TAFSIRAN, jangan membungkus |
| Agenda kosong (jika ada di institusi) | latar inst_pastel_blue radius 16dp tanpa border, padding 16dp; kotak ikon 44dp putih radius 12dp, ikon 22dp inst_primary; judul 14sp bold inst_navy; deskripsi 12sp inst_muted line spacing 2dp; padding kiri teks 14dp |
| Item agenda | putih radius 16dp border 1dp elevation 1dp, padding 14/12dp; kotak ikon 40dp radius 12dp pastel |

Catatan: fungsi generik createSectionHeader (teks polos "Lihat Semua >" 13sp #2160F5) di HomeActivity BUKAN acuan; chip pada createTeacherSectionHeader adalah yang tampil untuk "Kelas Saya".

Resource tambahan untuk pengajar:
- Warna: inst_green #16A34A, inst_pastel_green #E8F8EE, inst_hint #96A6BE.
- Dimen: inst_radius_card_xl 20dp.
- Drawable: inst_bg_tile_icon_green (radius 8dp, inst_pastel_green), inst_bg_card_empty (putih, radius 20dp, border 1dp inst_border; hanya jika wadah kosong ada).

Kartu kelas pengajar (ClassCards.teacherClassCard, untuk layar Kelas Saya pengajar nanti): UiKit.card (putih radius 16dp border 1dp), padding 14dp; badge 44dp radius 12dp ikon 22dp putih di latar primary; nama 15sp bold navy 1 baris; chip kode kelas (padding 8/4dp, radius 8dp, latar inst_pastel_blue, 12sp bold primary, ikon salin 14dp, jarak atas 6dp); tombol menu 36dp (ikon more_vert muted); baris kapasitas jarak atas 14dp (label 11sp muted, nilai 11sp bold navy); jalur kapasitas radius 4dp.
