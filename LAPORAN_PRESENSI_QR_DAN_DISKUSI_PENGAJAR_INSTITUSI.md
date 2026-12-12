LAPORAN: HAPUS PRESENSI QR + HALAMAN DISKUSI PENGAJAR INSTITUSI
(Status: laporan investigasi — belum ada perubahan kode)

1. Kesimpulan singkat
   - Presensi QR Code di halaman detail kelas pengajar institusi ternyata tombol mati (tanpa listener, tanpa halaman tujuan). Cukup hapus TextView-nya dari XML; Presensi Manual dilebarkan jadi satu baris penuh.
   - Tab "Diskusi" saat ini hanya placeholder (Toast). Rencana: klik tab membuka halaman diskusi pengajar institusi baru yang tata letak & style-nya mengikuti DiskusiKelasActivity (pelajar mode mandiri), tetapi dibangun sebagai layout XML + @color/inst_* — bukan memakai UiKit, agar sesuai aturan style institusi dan memakai repo institusi yang sudah ada.
   - Data: DiskusiRepository institusi sudah ada (fake berdata, Empty tanpa fail). Karena useFakeData=false secara default dan tidak ada repository Firestore untuk diskusi institusi, halaman akan dibuka tetapi daftar pesan kosong dan kirim gagal "Belum terhubung ke database" sampai ada DiskusiRepository Firestore. Itu batas wiring data, bukan UI.

2. Keadaan saat ini (bukti kode)
   2.1 Detail kelas pengajar institusi
   - PengajarDetailKelasActivity.kt (ui/pengajar/institusi) + activity_pengajar_detail_kelas.xml.
   - Layout presensi: TextView "Presensi dengan QR Code" di activity_pengajar_detail_kelas.xml baris 349–359, TANPA id dan TANPA listener — grep di seluruh app/src/main tidak menemukan listener. Jadi tombol QR tidak berfungsi apa pun.
   - btnPresensiManual (baris 336–347) sudah punya listener ke PengajarPresensiManualInstitusiActivity dengan EXTRA_KELAS_ID + EXTRA_NAMA_KELAS. Perilaku manual tidak perlu diubah.

   2.2 Acuan diskusi pelajar mode mandiri — DiskusiKelasActivity
   - Dibangun programmatik via UiKit (root/topBar/tv/rounded/circleIcon), BUKAN XML.
   - Struktur tampilan:
     * topBar: tombol back 32dp (ic_back) + judul "Diskusi Kelas" 20sp bold @color navy, padding 20/16/20/8.
     * tvSubtitle 13sp muted di bawah topBar (nama kelas; "nama kelas • N pesan" bila ada pesan).
     * ScrollView pesan: bubble sendiri rata kanan bg primary #1D5EFF radius 16, teks putih, nama pengirim kecil #D6E4FF di atas, waktu HH:mm rata kanan di bawah; bubble orang lain rata kiri: avatar oval inisial 36dp bg soft #E8F0FF teks primary bold + box putih radius 16 border #DCE7F4 padding 14/10/14/8, nama (ditambah " • Pengajar" untuk role pengajar) 12.5sp bold navy, teks 14.5sp navy, waktu 11sp muted rata kanan.
     * Empty state pelajar mandiri: card dengan badge forum 64dp bg soft + "Belum Ada Diskusi" 16sp bold + subteks muted 13sp rata tengah. Empty state selain pelajar mandiri: teks tunggal muted 13.5sp rata tengah, top margin 48dp.
     * Input bar bawah: bg putih padding 16/10/16/10; EditText bg soft radius 24, teks 15sp navy, hint #9AABC4, maxLines 4, LengthFilter DiscussionStore.MAX_LENGTH; tombol kirim lingkaran 48dp bg primary ikon ic_send putih padding 22dp.
   - Catatan kesetaraan nilai: UiKit NAVY #19365F = inst_navy, MUTED #7186A5 = inst_muted, PRIMARY #1D5EFF = inst_primary, BORDER #DCE7F4 = inst_border, SOFT #E8F0FF = inst_soft. Jadi menyalin nilai UiKit ke token inst_* menghasilkan tampilan identik tanpa hardcoded hex.

   2.3 Pembanding institusi yang sudah ada
   - DiskusiPelajarInstitusiActivity + activity_diskusi_pelajar_institusi.xml: XML, RecyclerView (stackFromEnd), PelajarDiskusiAdapter (item_pesan_diskusi_saya / item_pesan_diskusi_orang_lain), header back + judul "Diskusi <nama>" 18sp bold inst_navy + subjudul "<jumlahPelajar> peserta" 12sp inst_muted + menu; input bar putih dengan btnEmoji (ic_forum), btnAttach (ic_attach), EditText bg inst_bg_chat_input hint "Tulis pesan..." 14sp, btnKirim 40dp bg inst_bg_send_oval ikon ic_upload putih.
   - Model bersama: data class PesanDiskusi (id, kelasId, pengirimId, namaPengirim, teks, waktu, isKode) — tidak ada field role.
   - DiskusiRepository: pesanPerKelas(kelasId): Flow<List<PesanDiskusi>>, kirimPesan(...): Result<String>. FakeDiskusiRepository punya 4 pesan untuk kelas "1"; EmptyDiskusiRepository selalu empty + gagal "Belum terhubung ke database". PengajarRepoConfig.useFakeData = false (default) dan tidak ada assignment di kode, jadi provider mengembalikan EmptyDiskusiRepository.
   - Tidak ada "PengajarSession". Identitas pelajar memakai PelajarSession.uid()/nama() (fake: "pelajar_me"; real: FirebaseAuthManager.currentUser?.uid + ProfileStore). Untuk pengajar belum ada helper setara.

3. Rencana perubahan (butuh persetujuan sebelum dikerjakan)

   A. Hapus presensi QR — activity_pengajar_detail_kelas.xml
   - Hapus TextView "Presensi dengan QR Code" (baris 349–359).
   - btnPresensiManual dibuat lebar penuh satu baris: layout_width match_parent, hapus layout_weight & marginEnd, weightSum tidak diperlukan lagi. Tinggi/teks/background tetap (40dp, bg_pengajar_button_outline, 12sp) — atau diselaraskan ke satu tombol penuh tanpa margin akhir.
   - Tidak ada listener/Activity QR yang perlu dihapus karena memang tidak ada.
   - Batas scope: PresensiPengajarActivity (mandiri, berisi QR) TIDAK disentuh — permintaan ini hanya mode institusi pengajar.

   B. Navigasi tab Diskusi — PengajarDetailKelasActivity.kt
   - Ganti listener tabDiskusi: startActivity ke halaman diskusi pengajar institusi dengan EXTRA_KELAS_ID = currentKelasId (dan bila perlu EXTRA_NAMA_KELAS = tvNamaKuliah.text), pola sama persis dengan klik btnPresensiManual dan dengan tabDiskusi di DetailKelasPelajarInstitusiActivity.
   - Hapus setSelectedTab(4) + Toast placeholder. Tab Diskusi menjadi tombol navigasi (seperti tabLihatHasilKuis/tabBuatKuis yang membuka Activity), bukan tab konten — sehingga updateTabSelection tidak perlu menangani tab 4.

   C. Halaman diskusi pengajar institusi baru
   - Aktivitas baru di ui/pengajar/institusi (mis. PengajarDiskusiActivity) + layout XML baru (mis. activity_pengajar_diskusi.xml), terdaftar di AndroidManifest (portrait, exported=false, windowSoftInputMode adjustResize seperti DiskusiKelasActivity).
   - Layout mengikuti struktur dan nilai tampilan DiskusiKelasActivity, diterjemahkan ke XML institusi:
     * Root @color/inst_bg, vertikal.
     * Top bar gaya UiKit.topBar: back ic_back 32dp tint inst_navy + judul "Diskusi Kelas" 20sp bold inst_navy. (Beda dari header DiskusiPelajarInstitusiActivity yang 18sp + subjudul + menu — ikuti topBar mandiri karena itu acuan yang diminta.)
     * Subjudul 13sp inst_muted: nama mata kuliah (dari KelasRepository.kelasById, sumber yang sama dengan halaman pelajar institusi) — teks dinamis, bukan hardcode "28 peserta".
     * RecyclerView pesan weight=1 dengan adapter bubble yang sama style-nya dengan mandiri: pesan sendiri bg inst_primary radius 16 teks inst_white; orang lain avatar inisial bg inst_soft teks inst_primary + box inst_white border inst_border radius 16, nama 12.5sp bold inst_navy + waktu 11sp inst_muted. Adapter yang ada (PelajarDiskusiAdapter) sudah mendekati ini dan memakai token inst_*; pakai ulang adapter yang sama dengan currentUserId = uid pengajar — keputusan teknis: rename/generalise konstruktor atau buat adapter pengajar tipis yang menunjuk layout item yang sama. Yang tidak boleh: hardcoded hex baru di XML/Kotlin (item_pesan_diskusi_* masih punya #1E293B/#E2E8F0 untuk snippet kode — pre-existing, di luar scope kecuali diminta).
     * Empty state: samakan dengan mandiri pelajar — card (inst_white, border inst_border, radius 16) badge ic_forum 64dp bg inst_soft + "Belum Ada Diskusi" 16sp bold inst_navy + "Mulai diskusi kelas dengan menulis pesan di kolom bawah." 13sp inst_muted rata tengah. Perlu satu view kosong di layout yang visibility-nya diatur adapter/state (RecyclerView kosong = tampilkan empty view).
     * Input bar: bg inst_white padding 16/10; EditText bg drawable soft radius 24 (inst_bg_chat_input bila setara #F0F6FF... catat: UiKit SOFT = #E8F0FF = inst_soft, sedangkan bg chat input yang ada perlu dicek nilainya; pakai token yang nilainya #E8F0FF), hint "Tulis pesan..." textColor inst_navy hint inst_hint_input 15sp maxLines 4; tombol kirim lingkaran 48dp bg inst_primary ikon ic_send tint inst_white. Tanpa btnEmoji/btnAttach (mandiri tidak punya).
   - Logika Activity (mengikuti pola DiskusiPelajarInstitusiActivity):
     * Baca EXTRA_KELAS_ID; bila blank → Toast + finish (pakai string resource yang sudah ada bila tersedia).
     * DiskusiRepository dari PengajarRepositoryProvider.provideDiskusiRepo(); KelasRepository.provideKelasRepo() untuk judul/subjudul.
     * collectLatest pesanPerKelas → submitList + scrollToPosition terakhir; empty list → tampilkan empty view.
     * Kirim: teks blank → Toast "Pesan tidak boleh kosong"; sukses → kosongkan EditText; gagal → Toast (di mode real akan berbunyi "Gagal mengirim pesan" / dari exception "Belum terhubung ke database").
     * Identitas pengirim: perlu helper pengajar. Pilihan implementasi yang diusulkan: buat PengajarSession setara PelajarSession (uid: fake → "teacher_me"; real → FirebaseAuthManager.currentUser?.uid; nama: ProfileStore.get(ctx, ROLE_PENGAJAR, MODE_INSTITUSI, NAMA), fallback ke tvNamaPengajar dari detail kelas bila kosong). Dipanggil dari PengajarDetailKelasActivity lewat UiKit.withProfile(...) seperti pelajar, atau Activity membaca role/mode dari intent ProfileStore — samakan dengan pola pelajar institusi agar konsisten. (Keputusan kecil ini tidak mengubah tampilan.)
     * Sufiks " • Pengajar" pada bubble orang lain: mandiri menambahkannya dari field role; PesanDiskusi tidak punya role. Karena halaman ini khusus pengajar, pesan dari pengirim yang bukan diri sendiri tidak bisa dibedakan pelajar/pengajar dari model saat ini. Opsi: (1) tanpa sufiks (nama saja) — tampilan hampir sama; (2) tambah field role ke PesanDiskusi (perubahan model + fake + semua pemakaian — lebih besar). Rekomendasi laporan: opsi (1) untuk batch ini, opsi (2) hanya bila diminta.

   D. Yang sengaja TIDAK diubah
   - DiskusiKelasActivity & DiskusiActivity (mandiri) — acuan saja.
   - DiskusiPelajarInstitusiActivity — tidak disentuh (sudah berfungsi untuk pelajar institusi).
   - Repository Firestore diskusi institusi — tidak ada di kode saat ini; membuat FirestoreDiskusiRepository + rules adalah pekerjaan terpisah di luar permintaan UI ini. Konsekuensinya halaman pengajar real-mode akan kosong + kirim gagal sampai repo itu dibuat. Fake data hanya tampil bila useFakeData dihidupkan manual di kode (bukan bagian batch ini).
   - Snackbar/batch sebelumnya, tombol presensi manual & listener-nya.

4. Verifikasi sesudah pengerjaan (nanti)
   - ./gradlew.bat :app:assembleDebug :app:testDebugUnitTest hijau.
   - adb install, buka Detail Kelas pengajar institusi → hanya satu tombol "Presensi Manual" selebar baris; geser tab ke kiri, klik "Diskusi" → halaman baru terbuka dengan top bar "Diskusi Kelas", subjudul nama kelas, empty state/bubble, input bar gaya mandiri; back kembali ke detail kelas.
   - Kirim pesan: di mode real (useFakeData=false) tampil Toast gagal dari EmptyDiskusiRepository — dicatat sebagai keterbatasan data, bukan kegagalan UI. Bila ingin verifikasi bubble, aktifkan fake sementara hanya untuk pengujian lalu kembalikan.

5. Pertanyaan keputusan sebelum lanjut
   a. Sufiks " • Pengajar" pada nama pengirim orang lain: tanpa sufiks (disarankan, tanpa ubah model) atau tambah field role ke PesanDiskusi?
   b. Subjudul header: nama mata kuliah (dinamis, seperti mandiri) — disarankan — atau "<jumlahPelajar> peserta" seperti pelajar institusi?
   c. Tombol menu (⋮) di header: mandiri topBar tidak punya menu; halaman baru tanpa menu (disarankan, sama persis mandiri) atau pertahankan menu seperti pelajar institusi?
   d. Konfirmasi scope data: batch ini cukup UI + navigasi + repo yang ada (real-mode kosong), atau sekalian buat FirestoreDiskusiRepository agar diskusi pengajar benar-benar tersambung?
