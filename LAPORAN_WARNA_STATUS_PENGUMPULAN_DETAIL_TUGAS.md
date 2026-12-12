LAPORAN: PERBAIKAN WARNA CARD "STATUS PENGUMPULAN" — PENGAJAR INSTITUSI
(Status: laporan investigasi, direvisi — belum ada perubahan kode)

REVISI ACUAN (user, 12 Des 14.12): Image #1 sebelumnya SALAH kirim. Acuan warna yang benar sekarang adalah screenshot halaman Detail Tugas itu sendiri. Perbedaan dari acuan lama:
   - Urutan di mini-card: ANGKA BESAR di atas, label kecil di BAWAHNYA (bukan label di atas seperti kode saat ini dan acuan lama).
   - Label kecil berwarna abu-abu muted (@color/inst_muted #7186A5), bukan sewarna dengan angka.
   - Latar: mint pucat (kiri) dan pink pucat (kanan) — sama seperti rencana awal.
   - Angka: hijau tua / merah kemerahan — sama seperti warna teks saat ini (inst_success / inst_danger).
   - TIDAK ADA ikon lingkaran dokumen di kanan atas mini-card (keputusan b di bawah gugur — tidak ditambah).

1. Kesimpulan singkat
   - Bug terkonfirmasi di kode, bukan bug data: angka dan label di dalam dua mini-card memakai warna yang sama dengan warna latar solidnya, sehingga "hijau semua" / tidak terbaca.
   - Kartu "Belum Mengumpulkan" salah drawable: masih bg_stat_purple (ungu #8A5CF5), padahal teksnya sudah #FF4D6A — hasilnya teks pink di atas ungu, tidak terbaca.
   - Perbaikan aman dan kecil: tukar background dua mini-card ke token pastel institusi yang sudah ada (inst_success_soft / inst_danger_soft), teks tetap memakai warnanya yang sekarang (#1FAF6E / #FF4D6A = inst_success / inst_danger). Tanpa ubah Kotlin, tanpa ubah drawable bersama.
   - Acuan yang benar (Detail Tugas): kartu kiri latar mint muda, angka hijau tua, label muted di bawah angka; kartu kanan latar pink muda, angka merah tua, label muted di bawah angka. Token pastel ini nilai visualnya setara (inst_success_soft #E6F7EF, inst_danger_soft #FFE9EC).

2. Keadaan saat ini (bukti kode)
   File: activity_pengajar_detail_tugas.xml baris 266–363 (section Status Pengumpulan).
   - Mini-card "Mengumpulkan" (baris 300–328):
     * background @drawable/bg_stat_green → solid #1FAF6E (hijau solid pekat).
     * Label "Mengumpulkan" textColor #1FAF6E (hijau yang sama).
     * Angka tvStatSudah textColor #1FAF6E (hijau yang sama).
     * Hasil: hijau di atas hijau — angka tidak terlihat (persis screenshot #2: kartu hijau kosong).
   - Mini-card "Belum Mengumpulkan" (baris 330–359):
     * background @drawable/bg_stat_purple → solid #8A5CF5 (ungu) — SALAH, seharusnya pink/red.
     * Label "Belum Mengumpulkan" textColor #FF4D6A (pink).
     * Angka tvStatBelum textColor #FF4D6A (pink).
     * Hasil: teks pink di atas ungu pekat — kontras buruk (persis screenshot #2: kartu ungu, teks samar).
   - Angka diisi Kotlin (PengajarDetailTugasActivity baris 80–81: tvStatSudah = jumlahMengumpulkan, tvStatBelum = totalPelajar - jumlahMengumpulkan) — logika angka BENAR, hanya warna yang salah. Tidak perlu sentuh Kotlin.

3. Rencana perubahan (butuh persetujuan, lalu langsung kerjakan)
   Hanya 2 baris background di activity_pengajar_detail_tugas.xml (plus 2 drawable mini-card baru):
   a. Mini-card "Mengumpulkan": @drawable/bg_stat_green → @drawable/inst_bg_stat_success (BARU)
      (solid inst_success_soft #E6F7EF + corners 12dp — radius mini-card dipertahankan sama seperti sekarang).
      Warna teks #1FAF6E TIDAK diubah (setara inst_success).
   b. Mini-card "Belum Mengumpulkan": @drawable/bg_stat_purple → @drawable/inst_bg_stat_danger (BARU)
      (solid inst_danger_soft #FFE9EC + corners 12dp).
      Warna teks #FF4D6A TIDAK diubah (setara inst_danger).
   c. Mengapa drawable baru, bukan memakai inst_bg_chip_status_done/red yang sudah ada: kedua chip itu memakai @dimen/inst_radius_chip_small = 8dp (radius chip pill), sedangkan mini-card saat ini 12dp. Memakai chip drawable apa adanya akan mengubah radius mini-card diam-diam. Dua drawable mini-card khusus menghindari efek samping ke chip status di daftar pengumpulan yang sudah benar.
   e. REVISI urutan isi mini-card (agar sama dengan acuan Detail Tugas): tukar urutan TextView di dalam LinearLayout — angka (tvStatSudah/tvStatBelum, 24sp bold) di ATAS, label ("Mengumpulkan"/"Belum Mengumpulkan", 12sp bold) di BAWAHNYA dengan marginTop kecil. IDs tidak berubah, isian Kotlin tidak berubah.
   f. REVISI warna label: kedua label memakai @color/inst_muted (#7186A5), ganti dari #1FAF6E / #FF4D6A saat ini. Warna angka dipertahankan (#1FAF6E = inst_success, #FF4D6A = inst_danger). Dalam revisi ini sekalian ganti hex angka ke token yang setara (@color/inst_success, @color/inst_danger) — nilai identik, sesuai aturan token institusi.
   d. Yang TIDAK diubah:
      - bg_stat_green / bg_stat_purple / bg_stat_red TIDAK diedit (dipakai halaman lain: activity_hasil_kuis_pelajar.xml, activity_pengajar_pengumpulan_tugas.xml, item_pengumpulan_sudah.xml — di luar scope laporan ini; halaman "Pengumpulan Tugas"-nya sendiri masih memakai bg_stat_green/bg_stat_red solid dan mungkin punya bug serupa, tetapi itu halaman berbeda dan tidak diminta di laporan ini).
      - Kotlin PengajarDetailTugasActivity tidak disentuh.
      - Isi teks, nilai angka, padding mini-card, dan margin antar-card tidak berubah; yang berubah hanya latar, warna label, warna angka ke token setara, dan urutan angka/label di dalam mini-card (poin e–f).

4. Verifikasi sesudah pengerjaan
   - ./gradlew.bat :app:assembleDebug :app:testDebugUnitTest hijau.
   - (Opsional, bila diminta) install, buka Detail Tugas pengajar institusi, cek dua mini-card: latar mint muda + angka hijau terbaca; latar pink muda + angka merah muda tua terbaca.
   - grep: bg_stat_purple tidak lagi dipakai di activity_pengajar_detail_tugas.xml. (bg_stat_purple tidak punya pemakai lain — aman dibiarkan sebagai file yatim atau dihapus di pekerjaan terpisah; laporan ini tidak menghapusnya.)

5. Keputusan yang diminta
   a. Latar pastel memakai token yang sudah ada (inst_success_soft / inst_danger_soft) dengan drawable mini-card baru radius 12dp — disarankan (persis acuan Image #1). Alternatif: pakai aset pastel lain (inst_bg_pastel_green #E8F8EE) — selisih warna sangat kecil; token soft di atas disarankan karena sudah dipakai chip status di halaman pengumpulan yang sama temanya.
   b. Ikon lingkaran dokumen di kanan atas mini-card: GUGUR — acuan benar (Detail Tugas) tidak punya ikon itu. Tidak ditambah apa pun.
   c. Halaman "Pengumpulan Tugas" (activity_pengajar_pengumpulan_tugas.xml) memakai pola solid yang sama (bg_stat_green/bg_stat_red + teks sewarna) — perbaiki juga di batch yang sama, atau tetap scope Detail Tugas saja? Rekomendasi: scope laporan ini hanya Detail Tugas; halaman pengumpulan masuk laporan terpisah bila diminta.
