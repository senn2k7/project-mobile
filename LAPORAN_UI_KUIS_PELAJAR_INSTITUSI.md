# LAPORAN PENGECEKAN UI KUIS PELAJAR INSTITUSI

Tujuan laporan ini: membandingkan tampilan halaman kuis PELAJAR INSTITUSI sekarang
dengan tampilan kuis PELAJAR MANDIRI sebagai acuan, lalu merumuskan rencana
penyelarasannya. Laporan ini TIDAK mengubah kode apa pun. Implementasi menunggu
persetujuanmu.

Catatan konteks:
- Branch aktif: main. Perubahan Buat Kuis pengajar institusi yang baru saja kamu
  setujui masih berstatus modified di working tree (belum commit): 
  PengajarBuatKuisActivity.kt, PengajarFakeRepositories.kt,
  PengajarKuisViewModel.kt, PengajarModel.kt, PengajarRepoConfig.kt.
- PengajarRepoConfig.kt saat ini useFakeData = true secara lokal karena dipakai
  untuk pengecekan manual. Nilai ini belum commit dan harus dikembalikan ke false
  sebelum commit apa pun. Saya tidak menyentuhnya dalam laporan ini.
- File laporan lama LAPORAN_BUAT_KUIS_PENGAJAR_INSTITUSI.md dan
  LAPORAN_UI_BUAT_KUIS_VERIFIKASI.md masih untracked di root proyek.

---

## 1. Layar acuan (pelajar mandiri) dan jalur masuknya

Alur kuis pelajar mandiri terdiri dari 4 layar, semuanya dibangun programmatic
dengan UiKit (tanpa XML layout):

1. Daftar kuis per kelas: KuisPelajarMandiriActivity.kt
   - Masuk dari tab "Kuis" di DetailKelasPelajarActivity dan DetailMateriActivity
     (kedua pemanggil mengirim EXTRA_CODE = kode kelas). Ini satu-satunya jalur
     masuk ber-mode dari detail kelas.
   - Tampilan: topBar "Kuis" (back 32dp, judul 20sp bold navy, padding
     20/16/20/16), nama kelas 14sp muted di bawah topBar, lalu kartu kuis.
   - Kartu kuis: padding 14dp, badge ikon ic_assignment_check 48dp (radius 12,
     ikon 24, ikon putih di atas PRIMARY), judul 15sp bold navy, subteks 12sp
     muted "N soal  •  M menit" (+ "Mulai: ..." dan "Selesai: ..." bila ada
     jadwal, format dd MMM, HH:mm), dan ClassUi.chip status di kanan
     ("Belum dikerjakan" / "Sedang dikerjakan" / "Sudah dikerjakan").
   - State kosong: kartu berisi badge 64dp SOFT, "Belum Ada Kuis" 16sp bold
     navy, dan teks 13sp muted. Ada juga state loading dan error.

2. Detail kuis: DetailKuisMandiriActivity.kt
   - Masuk dari kartu di layar daftar (EXTRA_QUIZ_ID + EXTRA_CLASS_CODE),
     dari HomeActivity, PencarianPelajarActivity, dan PusatNotifikasiActivity.
   - Tampilan: topBar judul = judul kuis, nama kelas 13sp muted, kartu meta
     (ikon ic_clock 22dp PRIMARY, durasi 15sp bold navy, "N soal" 13sp muted),
     kartu Instruksi (judul 16sp bold navy, instruksi pengajar 13,5sp navy bila
     terisi, lalu 3 baris instruksi bawaan 13,5sp muted yang dihitung dari data),
     kartu Lampiran soal (hanya bila ada lampiran: ic_attach, label 12sp muted,
     nama 14sp bold navy, teks "Buka" 13sp PRIMARY bold),
     kartu Jadwal Kuis (label 13sp muted + badge status 11,5sp bold radius 20;
     baris Mulai/Selesai dengan label 12,5sp muted lebar 64dp dan nilai 13sp
     bold navy format dd MMMM yyyy, HH:mm; teks detail 13sp bold navy),
     kartu Status pengerjaan (label 13sp muted + badge; detail 13sp bold navy),
     dan bottomBar berisi tombol primary 52dp radius 14: "Mulai Kuis" /
     "Lanjutkan Kuis" / "Lihat Hasil", tergantung status dan jadwal.
   - Status jadwal yang dihitung: Sudah dinilai, Sudah dikerjakan, Ditutup,
     Belum dimulai, Sedang berlangsung, Terbuka.

3. Mengerjakan kuis: MulaiKuisMandiriActivity.kt
   - Tampilan: bar atas (back 32dp dengan padding 20/16/20/8, "Soal n dari N"
     15sp PRIMARY bold, timer 15sp DANGER bold di kanan, teks "Lampiran" bila
     ada lampiran), progress bar 6dp radius 4 (track SOFT, fill PRIMARY),
     teks soal 20sp bold navy, lalu kartu opsi PG (padding 14dp, radius 14:
     terpilih = fill SOFT + stroke PRIMARY 1dp.., tidak terpilih = fill putih +
     stroke BORDER; lingkaran huruf 36dp radius 18: terpilih PRIMARY dengan
     teks putih, tidak terpilih SOFT dengan teks muted; teks opsi 15sp navy),
     atau kolom isian singkat (UiKit.input dengan ikon ic_description) untuk
     soal tipe isian.
   - Bottom bar: "Sebelumnya" (outline, redup 0,4 saat soal pertama) dan
     "Selanjutnya"/"Selesai" (primary), masing-masing 52dp dengan jarak 6dp.
   - Ada dialog konfirmasi keluar, dialog "Kirim kuis?" bila masih ada soal
     kosong, penyimpanan progres tiap pindah soal, dan submit otomatis saat
     waktu habis.

4. Hasil kuis: HasilKuisMandiriActivity.kt
   - Tampilan: topBar "Hasil Kuis", lingkaran kuning #FFC83D 120dp dengan ikon
     ic_trophy 64dp putih, judul kuis 14sp muted di tengah, label "Nilai Kuis"
     14sp muted, skor besar "benar/total (persen%)" 30sp bold navy, chip status
     ("Sudah Dinilai Pengajar" hijau / "Menunggu Penilaian Pengajar" merah),
     kartu statistik Jawaban Benar / Jawaban Salah (label 13sp muted, angka
     24sp bold navy, divider 1dp x 48dp), dan bila "Lihat Pembahasan" ditekan:
     kartu pembahasan per soal (ringkasan status benar/salah, baris opsi hijau
     soft + stroke hijau untuk benar, merah soft + stroke merah untuk salahmu,
     putih + stroke border untuk lainnya, label "Benar"/"Jawabanmu", serta teks
     pembahasan bila ada).
   - Nilai resmi diambil dari data attempt di repo, bukan dihitung ulang;
     sebelum dinilai pengajar skor tampil 0.

Nilai terukur UiKit yang dipakai acuan (UiKit.kt):
- Warna: BG #F5FAFF, NAVY #19365F, MUTED #7186A5, PRIMARY #1D5EFF,
  BORDER #DCE7F4, SOFT #E8F0FF, DANGER #FF4D6A, DANGER_SOFT #FFE9EC,
  SUCCESS #1FAF6E, SUCCESS_SOFT #E6F7EF, DISABLED #EEF2F8.
- card(): putih, radius 16, stroke BORDER 1dp (tanpa elevation).
- primaryButton / outlineButton: tinggi 52dp, radius 14, teks 16sp bold.
- bottomBar(): padding 20/8/20/16, latar BG.
- scroll(): padding horizontal 20, atas 8, bawah 24.
- topBar(): padding 20/16/20/16, back 32dp, judul 20sp bold navy, jarak 16dp.

Token inst_* yang setara persis (inst_colors.xml): inst_bg #F5FAFF,
inst_navy #19365F, inst_muted #7186A5, inst_primary #1D5EFF, inst_border
#DCE7F4, inst_soft #E8F0FF, inst_success #1FAF6E, inst_success_soft #E6F7EF,
inst_danger #FF4D6A, inst_danger_soft #FFE9EC, inst_white #FFFFFF.
Kesimpulannya: warna acuan dan token institusi identik nilainya, jadi
penyelarasan visual tidak butuh token baru.

---

## 2. Keadaan sisi pelajar institusi sekarang

Alur institusi saat ini: AktivitasPelajarInstitusiActivity (item KUIS belum
selesai -> DetailKuisPelajarInstitusiActivity, selesai -> HasilKuisPelajarActivity)
dan tab "Kuis" di DetailKelasPelajarInstitusiActivity. Detail lalu membuka
MulaiKuisPelajarActivity (ViewModel + RecyclerView), yang setelah submit
membuka HasilKuisPelajarActivity.

Ada 3 layar XML dan 1 item layout:

1. DetailKuisPelajarInstitusiActivity + activity_detail_kuis_pelajar_institusi.xml
   - Top bar XML sendiri: back 28dp, judul tetap "Detail Kuis" 18sp bold,
     tombol menu tiga titik (btnMenu) yang listener-nya kosong.
   - Satu CardView header: ikon ic_code 24dp putih di atas bg_stat_blue 48dp,
     judul kuis 16sp bold, chip pertemuan bg_chip_soft_blue 11sp bold,
     lalu baris durasi (ic_clock 20dp muted + teks 13sp) dan nilai minimal
     (ic_assignment_check 20dp muted + teks 13sp).
   - Bagian Instruksi: judul 15sp bold + teks instruksi 14sp muted.
   - Tombol "Mulai Kuis" di dalam ScrollView (bukan bottom bar menempel),
     latar bg_tab_selected, teks putih 16sp bold.
   - Isi masih karangan: durasi selalu "20 menit", nilai minimal selalu 70,
     instruksi 3 baris statis. btnMenu tidak melakukan apa pun.

2. MulaiKuisPelajarActivity + activity_mulai_kuis_pelajar.xml
   + item_opsi_jawaban_pelajar.xml + PelajarOpsiAdapter.kt
   - Top bar: back 28dp, "Soal n dari N" 16sp bold navy (bukan PRIMARY),
     timer 14sp PRIMARY (bukan DANGER).
   - ProgressBar horizontal bawaan 4dp, progressTint PRIMARY, tanpa track
     berwarna dan tanpa sudut membulat (acuan: 6dp radius 4, track SOFT).
   - Teks soal 16sp bold navy (acuan: 20sp). Opsi memakai RecyclerView +
     CardView 12dp radius, elevation 1dp, stroke #DCE7F4; lingkaran huruf
     28dp dengan bg_chip_soft_blue (terpilih digambar ulang di adapter:
     fill #E8F2FF terang yang bukan token, stroke PRIMARY 2dp, huruf 28dp
     radius 8 dengan teks putih / biru).
   - Tombol bawah di dalam ScrollView: "Sebelumnya" INVISIBLE saat soal
     pertama (acuan: tetap tampil redup 0,4), "Selanjutnya"/"Kirim"
     (acuan: "Selanjutnya"/"Selesai").
   - Tidak ada: dialog konfirmasi keluar, dialog soal kosong, penyimpanan
     progres, soal isian, acakan soal, lampiran. Tekan back langsung keluar
     tanpa menyimpan apa pun.
   - Timer memakai durasiMs tetap 20 menit dari KuisPengerjaanViewModel,
     bukan durasi kuis aslinya.
   - Bonus perilaku lama yang harus diperhatikan: soalPerKuis pada
     FakeHasilKuisRepository punya fallback diam-diam ke soal kuis pertama
     (soalMap.values.firstOrNull()) bila kuisId tidak dikenal, jadi kuis baru
     menampilkan soal kuis lain tanpa error.

3. HasilKuisPelajarActivity + activity_hasil_kuis_pelajar.xml
   - Top bar: back 28dp, judul tetap "Nilai Kuis" 18sp bold.
   - Skor besar 28sp bold navy ("benar/total (persen%)"), badge Lulus/Tidak
     Lulus memakai bg_stat_green dengan teks putih.
   - Kartu rincian: dua baris teks polos "Jawaban Benar: n" (hijau #2E7D32)
     dan "Jawaban Salah: n" (merah #C62828) dipisah divider 1dp #DCE7F4.
     Tidak ada lingkaran piala, tidak ada label "Nilai Kuis", tidak ada chip
     status penilaian.
   - Tombol "Lihat Pembahasan" saat ini hanya menampilkan toast
     "Membuka pembahasan kuis (TODO)".
   - Tombol bawah bertuliskan "Kembali ke Beranda" (acuan mandiri: "Kembali"
     yang finish ke layar sebelumnya).

Masalah gaya yang melekat di ketiga XML institusi (pelanggaran aturan proyek):
- Warna hex langsung di layout (#F5FAFF, #19365F, #7186A5, #1D5EFF, #DCE7F4)
  dan di Kotlin (Color.rgb(245,250,255), Color.parseColor di adapter dan di
  HasilKuisPelajarActivity).
- fontFamily sans-serif-medium di hampir semua TextView.
- Teks hardcoded di layout ("Detail Kuis", "Instruksi", "Mulai Kuis",
  "Soal 1 dari 5", "Sebelumnya", "Selanjutnya", "Nilai Kuis", "Lulus",
  "Lihat Pembahasan", "Kembali ke Beranda") dan di Kotlin, belum memakai
  strings.xml.
- Drawable lama non-inst_* dipakai sebagai latar: bg_stat_blue,
  bg_chip_soft_blue, bg_tab_selected, bg_tab_unselected, bg_stat_green.
  Perlu dicek pemakai lain sebelum diganti/diubah (grep).

Kenyataan data saat flag useFakeData = true (sama seperti laporan penyambungan
kemarin):
- Pengajar dan pelajar institusi memanggil provider yang membuat instance
  FakeKuisRepository baru tiap kali. Daftar kuis di instance pengajar dan
  instance pelajar terpisah, jadi kuis yang baru disimpan pengajar belum
  terlihat oleh pelajar.
- Soal pengerjaan dibaca dari FakeHasilKuisRepository.soalMap (hardcoded 5
  soal untuk kuis "k1"), bukan dari Kuis.soal.
- Daftar kuis di tab Aktivitas masih hardcoded 2 item di
  FakeAktivitasPelajarRepository.
- Tab "Kuis" di DetailKelasPelajarInstitusiActivity membuka detail dengan
  judul karangan "Kuis <nama kelas>" dan pertemuan selalu "Pertemuan 1",
  tanpa EXTRA_KUIS_ID, sehingga detail memakai fallback "k1" dan judul
  default. Di mandiri, tab Kuis membuka daftar semua kuis kelasnya
  (KuisPelajarMandiriActivity), bukan satu detail.

---

## 3. Perbandingan per layar

Layar daftar kuis per kelas:
- Mandiri punya layar khusus daftar per kelas dengan kartu berisi badge ikon,
  judul, "N soal  •  M menit" + jadwal, dan chip status pengerjaan.
- Institusi tidak punya layar daftar per kelas. Pintu masuknya hanya tab Kuis
  di detail kelas (langsung ke satu detail karangan) dan item KUIS di tab
  Aktivitas. Jadi menyamakan tampilan berarti juga menambah layar daftar
  institusi baru, atau tab Kuis diarahkan ke daftar Aktivitas yang sudah ada.
  Ini keputusan desain, masuk opsi di bagian 6.

Layar detail:
- Struktur judul beda: mandiri judul topBar = judul kuis dan nama kelas
  13sp muted tampil sebagai subjudul; institusi judul topBar tetap
  "Detail Kuis" dan judul kuis ada di dalam kartu header.
- Kartu meta mandiri satu baris (ikon jam 22dp PRIMARY, durasi 15sp bold navy,
  "N soal" muted). Institusi kartu header berisi ikon kode 48dp, judul,
  chip pertemuan, lalu dua kolom informasi (durasi dan nilai minimal) 13sp.
- Instruksi: mandiri judul 16sp di dalam kartu, isi 13,5sp (instruksi
  pengajar navy bila ada, lalu 3-4 baris bawaan muted yang dihitung dari
  jumlah soal, jenis soal, dan acakan). Institusi judul 15sp di luar kartu,
  teks 14sp muted statis 3 baris.
- Hanya mandiri yang punya kartu Lampiran soal, kartu Jadwal Kuis, dan kartu
  Status pengerjaan. Institusi tidak menampilkan jadwal sama sekali,
  padahal model Kuis institusi sudah punya jadwalMulai dan jadwalSelesai
  (dan tenggat). Tidak ada penanda sudah/belum dikerjakan di detail institusi.
- footerNote() di mandiri adalah fungsi yatim (tidak pernah dipakai render
  sekarang) — bukan bagian tampilan, tidak perlu ditiru.

Layar pengerjaan:
- Bar atas: mandiri back 32dp, label PRIMARY 15sp bold, timer DANGER 15sp
  bold. Institusi back 28dp, label navy 16sp bold, timer PRIMARY 14sp bold.
- Progress: mandiri 6dp radius 4 track SOFT fill PRIMARY yang proporsional
  terhadap bobot sisa. Institusi ProgressBar bawaan 4dp tanpa track dan
  tanpa radius.
- Teks soal: mandiri 20sp bold navy. Institusi 16sp bold navy.
- Kartu opsi: mandiri padding 14dp radius 14; terpilih fill SOFT + stroke
  PRIMARY; huruf 36dp radius 18 (PRIMARY+putih bila terpilih, SOFT+muted
  bila tidak); teks 15sp navy. Institusi CardView radius 12 elevation 1dp;
  visual terpilih di adapter: fill #E8F2FF (bukan token), stroke PRIMARY
  2dp; huruf 28dp (bg_chip_soft_blue; terpilih PRIMARY radius 8 teks putih,
  tidak terpilih #E8F2FF teks PRIMARY); teks 14sp navy.
- Tombol bawah: mandiri bottomBar menempel, Sebelumnya outline selalu ada
  (redup di soal pertama), Selanjutnya/Selesai primary 52dp radius 14.
  Institusi tombol di dalam scroll, Sebelumnya disembunyikan (INVISIBLE)
  di soal pertama, Selanjutnya/Kirim dengan bg_tab_* lama.
- Perilaku yang menyertai tampilan mandiri: konfirmasi keluar, peringatan
  soal kosong, simpan progres, isian singkat, acakan, lampiran, submit
  otomatis. Institusi tidak punya semuanya.

Layar hasil:
- Mandiri: lingkaran piala emas 120dp, judul muted 14sp, label "Nilai Kuis",
  skor 30sp bold navy, chip status penilaian, kartu statistik benar/salah,
  pembahasan per soal yang bisa dibuka-tutup, tombol "Lihat Pembahasan" /
  "Sembunyikan Pembahasan" dan outline "Kembali".
- Institusi: skor 28sp tanpa piala dan tanpa label, badge Lulus/Tidak Lulus,
  kartu dua baris teks benar/salah berwarna, tombol pembahasan masih toast
  TODO, tombol "Kembali ke Beranda" yang membersihkan back stack.
- Perbedaan data penting: mandiri membaca nilai dari attempt yang dinilai
  pengajar (keepKey tidak dikirim ke pelajar), institusi menghitung nilai di
  perangkat dari kunci jawaban dan mengirimnya lewat intent. Meniru tampilan
  mandiri 100% pada skor berarti keputusan soal bagaimana nilai institusi
  diperoleh (tetap hitung di perangkat dari HasilKuis yang sudah tersimpan,
  atau ikuti model attempt mandiri). Ini masuk opsi di bagian 6.

---

## 4. Bagian yang sudah sama

- Palet warna: semua hex institusi sekarang (#F5FAFF, #19365F, #7186A5,
  #1D5EFF, #DCE7F4) identik dengan konstanta UiKit dan dengan token inst_*.
  Tidak ada warna yang bertabrakan.
- Struktur dasar pengerjaan sama: satu soal per layar, label "Soal n dari N",
  timer, progress, opsi huruf A-D, tombol Sebelumnya/Selanjutnya,
  submit otomatis saat waktu habis.
- Struktur dasar hasil sama: skor "benar/total (persen%)", rincian benar dan
  salah, tombol pembahasan dan kembali.
- Kuis institusi sudah punya data yang dibutuhkan tampilan mandiri: judul,
  pertemuan, instruksi, durasiMenit, nilaiMinimal, jumlahSoal, jadwalMulai,
  jadwalSelesai/tenggat, status, dan soal berisi opsi + kunciJawaban.

## 5. Yang perlu berubah (rencana, belum dikerjakan)

Pendekatan yang disarankan mengikuti pola proyek: XML + token inst_* di sisi
institusi (bukan memanggil UiKit dari layar institusi), nilai terukur diambil
dari acuan mandiri di atas. Tiga layar institusi ditulis ulang tampilannya;
jika RecyclerView dipertahankan, adapter dan item layout opsi ikut ditulis
ulang agar tidak ada hex sisa. Semua label dipindah ke strings.xml, semua
warna ke inst_*, font sans-serif-medium dibuang.

Batch 1 — model dan repo (penyambungan, dari laporan sebelumnya):
1. Store kuis bersama (singleton) agar FakeKuisRepository yang dipakai
   pengajar dan pelajar membaca daftar yang sama.
2. KuisPengerjaanViewModel membaca soal dari Kuis.soal lewat kuisById;
   hapus fallback diam-diam soalMap.
3. FakeAktivitasPelajarRepository membaca kuis dari repo + status dari
   hasilRepo, bukan 2 item hardcoded.
4. HasilKuisPenyerjaan: pastikan durasi timer memakai durasiMenit kuis.

Batch 2 — tampilan detail (3 layar + 1 item):
1. Daftar kuis per kelas institusi: layar baru meniru kartu mandiri
   (badge ic_assignment_check 48dp, judul 15sp bold navy, subteks
   "N soal  •  M menit" + jadwal, chip status). Tab Kuis di detail kelas
   diarahkan ke daftar ini dengan kelasId, bukan ke satu detail.
   (Alternatifnya tab Kuis tetap ke detail bila daftar dianggap tidak perlu —
   lihat opsi.)
2. Detail: topBar judul = judul kuis; subjudul nama kelas/mata kuliah;
   kartu meta durasi + jumlah soal; kartu Instruksi berisi instruksi
   pengajar + baris bawaan terhitung; kartu Jadwal Kuis dari
   jadwalMulai/jadwalSelesai dengan badge status jadwal; kartu Status
   pengerjaan dari hasilRepo (belum/sedang/selesai); bottomBar primary
   "Mulai Kuis" / "Lanjutkan Kuis" / "Lihat Hasil" sesuai status.
   btnMenu mati dihapus bersama top bar lama.
3. Pengerjaan: bar atas 32dp back, label PRIMARY 15sp bold, timer DANGER
   15sp bold; progress 6dp radius 4 track inst_soft fill inst_primary;
   teks soal 20sp bold navy; kartu opsi radius 14 padding 14dp, huruf 36dp
   radius 18, teks 15sp navy; bottomBar menempel dengan Sebelumnya redup
   di soal pertama dan label Selanjutnya/Selesai.
4. Hasil: lingkaran piala 120dp (perlu drawable baru dengan token bila
   #FFC83D tidak ada padanannya — cek dulu), skor 30sp bold navy, chip
   status, kartu statistik benar/salah, pembahasan per soal yang benar-benar
   berfungsi (bukan toast), tombol "Kembali" (finish) menggantikan
   "Kembali ke Beranda" bila mengikuti mandiri.
5. Perilaku pendamping tampilan (bila disetujui): dialog konfirmasi keluar,
   dialog soal kosong, simpan/restore jawaban mengikuti pola mandiri
   (di institusi lewat ViewModel + hasilRepo, bukan Firestore).
   Soal isian dan acakan TIDAK bisa ditiru tanpa mengubah model Soal
   institusi (saat ini hanya PG dengan kunciJawaban huruf) — di luar
   cakupan batch ini kecuali kamu minta sekalian.

Batch 3 — manifest dan navigasi:
- Activity baru layar daftar (bila dipilih) didaftarkan exported=false.
  Tiga activity lama tetap, tidak ada perubahan exported.
- Routing AktivitasPelajarInstitusiActivity item KUIS dipertahankan
  (belum -> detail, selesai -> hasil), hanya sumber datanya yang baru.

File yang akan disentuh:
- Baru: store kuis bersama (di PengajarFakeRepositories.kt atau file Fake baru),
  layout daftar kuis pelajar institusi + adapter + drawable piala bila perlu.
- Diubah: FakeKuisRepository, KuisPengerjaanViewModel, FakeHasilKuisRepository
  (fallback soal), FakeAktivitasPelajarRepository, DetailKuisPelajarInstitusiActivity,
  MulaiKuisPelajarActivity, HasilKuisPelajarActivity, PelajarOpsiAdapter,
  3 layout XML + 1 item layout, strings.xml, AndroidManifest.xml (daftar),
  DetailKelasPelajarInstitusiActivity (tab Kuis bila ada daftar).

Verifikasi setelah implementasi (sesuai pola biasa):
- ./gradlew.bat :app:assembleDebug dan :app:testDebugUnitTest, tampilkan
  BUILD SUCCESSFUL apa adanya.
- Cek manual di HP: tab Kuis di detail kelas, pengerjaan, hasil + pembahasan.
  Saya tidak akan melakukan tap-through otomatis panjang; kamu yang cek.
- Sebelum commit: kembalikan PengajarRepoConfig.useFakeData ke false, git
  status + git diff --stat, stage hanya file batch ini.

## 6. Keputusan yang perlu darimu

A. Layar daftar kuis per kelas institusi:
   1. Buat layar daftar baru meniru mandiri, tab Kuis membuka daftar itu.
   2. Tidak buat daftar; tab Kuis tetap membuka detail (kuis pertama yang
      dipublikasikan di kelas itu), hanya tampilannya diselaraskan.

B. "100% sama dengan mandiri" sampai sejauh mana:
   1. Tampilan saja (samakan nilai visual 3 layar + kartu daftar bila dipilih);
      perilaku pengerjaan institusi tetap (tanpa dialog keluar/soal kosong,
      tanpa simpan progres).
   2. Tampilan + perilaku pendamping (dialog keluar, peringatan soal kosong,
      simpan progres) — tidak termasuk soal isian dan acakan karena model
      Soal institusi belum mendukung.
   3. Tampilan + perilaku + model diperluas (isian singkat dengan kunci teks
      dan penilaian manual, acakan soal/opsi, lampiran). Pekerjaan paling
      besar; bentuknya meniru mandiri tetapi tetap di atas repo institusi.

C. Tombol kembali di hasil:
   1. "Kembali" (finish ke layar sebelumnya, seperti mandiri).
   2. Tetap "Kembali ke Beranda" membersihkan back stack (perilaku institusi
      sekarang).

Urutan yang saya sarankan: putuskan A dan B dulu, kerjakan Batch 1
(penyambungan data) menyatu dengan Batch 2 karena layar detail dan daftar
butuh data asli untuk tampil benar. Tanpa Batch 1, tampilan baru hanya akan
memperagakan data karangan yang sama.

Saya berhenti di laporan ini. Belum ada kode yang diubah.
