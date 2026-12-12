LAPORAN: PERBAIKAN WARNA HALAMAN "PENGUMPULAN TUGAS" — PENGAJAR INSTITUSI
(Status: laporan investigasi + rencana — izin kerjakan langsung dari user: "jika sudah sesuai/aman bisa langsung kerjakan")

1. Kesimpulan singkat
   - Semua masalah adalah warna + satu bug kode kecil di tombol filter. TIDAK ada ikon yang diubah (glyph, ukuran, posisi ikon tetap persis).
   - Bug tombol "Sudah Mengumpulkan" setengah: `PengajarPengumpulanTugasActivity.updateChipSelection()` membuat SATU instance GradientDrawable (`activeBg`/`inactiveBg`) lalu memasangnya ke tiga chip sekaligus. Satu Drawable hanya bisa punya satu bounds → background hanya ter-render benar di chip terakhir, chip lain terlihat terpotong/setengah. Perbaikan: buat drawable BARU untuk tiap chip di dalam loop.
   - Warna stat card & badge saat ini memakai pola terbalik dari acuan: latar pastel tapi label sewarna saturasi, lingkaran ikon saturasi penuh dengan ikon putih, badge item saturasi penuh dengan teks gelap di atasnya (hijau di atas hijau, merah di atas merah).

2. Acuan warna yang benar (gambar user 12 Des 14.48 — halaman "Pengumpulan Tugas")
   Pola yang berlaku di acuan: latar pastel pucat + teks/ikon saturasi tua sekeluarga + label kecil muted.
   - Stat card kiri: latar mint pucat, angka hijau tua, label abu muted, lingkaran ikon mint sedikit lebih pekat dengan ikon outline hijau.
   - Stat card kanan: latar pink pucat, angka merah-merah muda tua, label abu muted, lingkaran ikon pink sedikit lebih pekat dengan ikon outline merah muda.
   - Filter pill: aktif = biru saturasi + teks putih; nonaktif = putih + border tipis terang + teks abu muted. Lebar mengikuti label (bukan rata).
   - Badge "Terkumpul": bg mint pastel + teks hijau saturasi. Badge "Belum mengumpulkan": bg pink pastel + teks merah saturasi.
   - Urutan angka/label di acuan: angka besar di ATAS, label di bawah. Kode saat ini: label di atas, angka di bawah. Ini perubahan STRUKTUR — di luar scope "hanya warna + bug tombol" dari user, jadi TIDAK diubah di pengerjaan ini (keputusan dicatat di poin 5).

3. Keadaan saat ini (bukti kode)
   File utama: activity_pengajar_pengumpulan_tugas.xml, item_pengumpulan_sudah.xml, item_pengumpulan_belum.xml, PengajarPengumpulanTugasActivity.kt (updateChipSelection baris 117–133).
   a. Stat card "Mengumpulkan" (xml 61–121):
      - CardView background #E6F7EF (= inst_success_soft, tapi hex hardcoded), stroke #C8E6C9 hardcoded.
      - Label "Mengumpulkan" #1FAF6E (saturasi penuh — acuan: muted).
      - Angka tvStatSudah #1FAF6E (sesuai acuan saturasi, tapi masih hex).
      - Lingkaran ikon: FrameLayout background @drawable/bg_stat_green = solid #1FAF6E saturasi penuh, ikon ic_assignment_check tint @color/white.
   b. Stat card "Belum Mengumpulkan" (xml 124–184): pola sama — bg #FFE9EC (inst_danger_soft hex), stroke #FFCDD2, label+angka #FF4D6A, lingkaran @drawable/bg_stat_red solid #E53935 dengan ikon ic_description tint putih.
   c. Badge "Terkumpul" (item_pengumpulan_sudah.xml 66–76): background @drawable/bg_stat_green (solid #1FAF6E), teks #2E7D32 — hijau gelap di atas hijau saturasi.
   d. Badge "Belum mengumpulkan" (item_pengumpulan_belum.xml 45–55): background @drawable/bg_stat_red (solid #E53935), teks #C62828 — merah gelap di atas merah saturasi.
   e. Tombol filter (Activity 117–133): satu instance UiKit.rounded dipakai bersama 3 chip (bug di poin 1). Nonaktif saat ini fill #E8F0FF biru muda tanpa stroke (acuan: putih + border tipis).
   f. Drawable bersama yang TIDAK boleh diedit: bg_stat_green masih dipakai activity_hasil_kuis_pelajar.xml; bg_stat_red/bg_stat_green juga dipakai lingkaran stat di halaman ini. Karena itu perbaikan memakai referensi drawable lain di layout ini saja, file bg_stat_* tidak disentuh.
   g. Kedua CardView stat memakai layout_height="wrap_content" dalam row horizontal → tinggi bisa tidak sama (label "Belum Mengumpulkan" lebih panjang). Pola perbaikan yang sudah disetujui user di tugas sebelumnya: kedua card layout_height="match_parent" agar tingginya sama mengikuti yang tertinggi. Diterapkan juga di sini sebagai bagian kerapian style (bukan perubahan konten/ikon).

4. Rencana perubahan (hanya warna + bug tombol; ikon tidak berubah)
   a. activity_pengajar_pengumpulan_tugas.xml:
      - CardView kiri: cardBackgroundColor @color/inst_success_soft, strokeColor @color/inst_border; label → @color/inst_muted; angka → @color/inst_success; kedua CardView layout_height="match_parent".
      - CardView kanan: cardBackgroundColor @color/inst_danger_soft, strokeColor @color/inst_border; label → @color/inst_muted; angka → @color/inst_danger.
      - Lingkaran ikon kiri: background @drawable/inst_bg_pastel_green (oval pastel yang sudah ada), tint ikon @color/inst_success. src ic_assignment_check TETAP.
      - Lingkaran ikon kanan: background @drawable/inst_bg_pastel_pink (BARU, oval, mengikuti pola inst_bg_pastel_*), tint ikon @color/inst_danger. src ic_description TETAP.
      - inst_colors.xml: tambah token inst_pastel_pink (pink pastel sedikit lebih pekat dari inst_danger_soft) karena belum ada padanan pink di keluarga inst_bg_pastel_*.
   b. item_pengumpulan_sudah.xml: badge background @drawable/inst_bg_chip_status_done (pastel inst_success_soft, sudah dipakai layar aktivitas pelajar), textColor @color/inst_success.
   c. item_pengumpulan_belum.xml: badge background @drawable/inst_bg_chip_status_red (pastel inst_danger_soft), textColor @color/inst_danger.
   d. PengajarPengumpulanTugasActivity.kt updateChipSelection: buat drawable baru PER CHIP di dalam loop (perbaikan bug setengah); warna via ContextCompat token — aktif: fill @color/inst_primary + teks @color/inst_white; nonaktif: fill @color/inst_white + stroke @color/inst_border + teks @color/inst_muted. Radius tetap 10dp (@dimen/inst_radius_tab). Listener, teks chip, dan logika filter tidak berubah.
   e. Yang TIDAK diubah: semua src ikon (ic_assignment_check, ic_description, ic_search, ic_back, chevron), teks/label, urutan elemen, padding, RecyclerView/adapter, ViewModel. Hex di luar scope (header, search bar, root) tidak disentuh.

5. Keputusan yang diambil (sesuai batasan instruksi user)
   - Urutan angka-di-atas vs label-di-atas: TIDAK diubah (perubahan struktur, user hanya minta warna + bug tombol). Bila diinginkan, bisa menyusul sebagai tugas tersendiri mengikuti pola Detail Tugas yang sudah dikerjakan.
   - Tinggi kedua stat card disamakan via match_parent (pola yang sama dengan perbaikan sebelumnya yang disetujui user).
   - Stroke stat card memakai @color/inst_border untuk keduanya (token terang yang sudah ada; sebelumnya #C8E6C9/#FFCDD2 hardcoded).

6. Verifikasi sesudah pengerjaan
   - ./gradlew.bat :app:assembleDebug :app:testDebugUnitTest hijau.
   - grep: tidak ada lagi bg_stat_green/bg_stat_red di activity_pengajar_pengumpulan_tugas.xml, item_pengumpulan_sudah.xml, item_pengumpulan_belum.xml; src ikon tetap ic_assignment_check + ic_description.
   - Commit/push menunggu konfirmasi user (tidak diminta di pesan ini).
