# Catatan Lanjutan — TemanStudi Pengajar Institusi

Status: tersimpan sebelum lanjut. P7 sudah commit + push (`79d6431 feat(pengajar-materi): tambah detail materi presisi dan CTA notifikasi`), repo bersih.

## Yang sudah selesai

- P1–P7 notifikasi + detail materi presisi (lihat `LAPORAN_P1_*` sampai `LAPORAN_P7_*`).
- CTA `MATERI_BARU` ke `PengajarDetailMateriActivity` (`kelasId` + `materiId`), klik materi di `PengajarDetailKelasActivity` ke detail sama, dialogs belum-mengumpulkan inline.

## Berikutnya — P8 (client-only, tanpa backend)

Prioritas pertama, pola sama dengan P7.

1. **Detail pengumuman pengajar**
   - Seed notifikasi `PENGUMUMAN_KELAS` id `"4"` saat ini `sumberId=""`, tanpa Activity tujuan.
   - Buat `PengajarDetailPengumumanActivity`, layout `activity_detail_pengumuman_pengajar.xml` pakai token `inst_*`, daftarkan di `AndroidManifest.xml` (`exported="false"`).
   - Tambah model/repo/viewmodel secukupnya bila belum ada: ambil pengumuman by id, tampilkan judul, isi, tanggal, kelas asal. Empty repo fallback pesan tidak ditemukan.
   - Perbaiki seed fake: isi `sumberId` pengumuman presisi (mis. `"pengumuman_1"`) + `kelasId` terkait, jangan navigasi palsu dengan ID kosong.
   - Wire CTA di `PengajarNotifikasiDetailActivity.setupContextualActions`: branch `PENGUMUMAN_KELAS` tampilkan tombol `Buka Pengumuman` (string baru `notifikasi_buka_pengumuman`) ke detail presisi.
   - Strings baru seperlunya saja: `notifikasi_buka_pengumuman`, `detail_pengumuman_tidak_ditemukan`.

2. **Bersihkan komentar stale MATERI_BARU**
   - `PengajarNotifikasiDetailActivity:100-102` masih tulis "MATERI_BARU hanya membuka kelas pemilik ... bukan preview materi presisi".
   - Padahal P7 sudah presisi. Update komentar jadi sudah presisi, atau hapus. Gabung commit P8.

3. **Verifikasi P8**
   - Build `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
   - Gate: `useFakeData=false` build hijau, kembali `true` build hijau, diff `PengajarRepoConfig.kt` kosong.
   - Install ulang ke HP `HUYTXKGQVKTSQ4VC` + emulator bila terhubung.
   - Cek manual pengguna: notifikasi Pengumuman > `Buka Pengumuman` > detail tampil (judul, isi, tanggal).

## Setelah P8 — perlu backend teman

Urutan tergantung kesiapan backend.

4. **Jalur DB (repo produksi)**
   - Semua `Empty*Repository` masih `Result.failure("Belum terhubung ke database")`, `PengajarRepoConfig.useFakeData=true`.
   - Lihat `LAPORAN_JALUR_DATABASE_PENGUMPULAN_TUGAS.md`: teman backend buat `Firestore*Repository` ikuti pola `FirestorePengajarProfilRepository`, lalu client ganti `PengajarRepositoryProvider` dari `Empty*` ke `Firestore*` + set `useFakeData=false`.
   - Mulai dari `PengumpulanRepository` (sudah ada spesifikasi lengkap di laporan tersebut).

5. **Download materi nyata**
   - `Materi.url` fake kosong, tombol `btnUnduhMateri` di `PengajarDetailMateriActivity` `gone`.
   - Butuh file di storage/Firestore + URL terisi. Client: buka URL / DownloadManager saat `url.isNotBlank()`.

6. **Edit materi**
   - Belum ada endpoint/Activity. Ditandai `ponytail:` di `LAPORAN_P7_*`.
   - Bila perlu: activity edit materi pola `PengajarTambahKontenActivity` mode edit (`EXTRA_MATERI_ID`), update via `MateriRepository`.

## Di luar cakupan tetap

- Backend/database penuh milik teman backend. Client hanya jalur repo.
- `PENGUMUMAN_KELAS` pelajar: seed ada di `PelajarNotifikasiFake.kt`, tidak disentuh P8 pengajar.

## Cara lanjut

Ketik "lanjut P8" untuk mulai dari investigasi + laporan, atau langsung "gas P8" bila mau loncat laporan.
