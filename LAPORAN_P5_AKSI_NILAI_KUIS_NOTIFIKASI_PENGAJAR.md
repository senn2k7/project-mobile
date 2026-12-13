# LAPORAN P5 — Aksi Nilai Kuis dari Detail Notifikasi Pengajar

Status: Selesai. Cek visual pengguna cocok. Ter-commit dan di-push.

## Tujuan

Hubungkan CTA `NILAI_DIBUTUHKAN` pada Detail Notifikasi Pengajar ke layar Nilai Hasil Kuis yang tepat. Saat ini CTA sengaja tidak ditampilkan karena plumbing ID belum lengkap. Batas aman dari P3 dicatat sebagai komentar `ponytail:` di `PengajarNotifikasiDetailActivity.kt:97-106`.

## Kondisi saat ini

- `NotifikasiPengajar` hanya membawa `sumberId`. Untuk seed nilai, nilainya `"k3"`, yaitu ID kuis.
- `PengajarNilaiHasilKuisActivity` menerima `EXTRA_KELAS_ID` dan `EXTRA_KUIS_ID`, tetapi Activity hanya membaca `EXTRA_KELAS_ID` (`:35`). `EXTRA_KUIS_ID` dideklarasikan, tidak dibaca.
- `NilaiHasilKuisViewModelFactory` hanya menerima `kelasId`. ViewModel selalu memilih `list[0]` setelah `kuisPerKelas(kelasId)` (`PengajarHasilKuisViewModels.kt:56-58`).
- Seed `FakeKuisRepository` hanya punya `k1` dan `k2`, keduanya `kelasId="1"`. Tidak ada `k3`.
- Seed kelas `id="3"` adalah Basis Data (`PengajarFakeRepositories.kt:68-83`), cocok dengan judul notifikasi nilai `"Nilai Keluar: Basis Data"`, tetapi belum ada kuis Basis Data.
- Pemanggil `NilaiHasilKuisViewModelFactory` hanya satu tempat, yaitu `PengajarNilaiHasilKuisActivity`. Perubahan signature factory aman jika semua call site diperbarui.
- Pemanggil `NotifikasiPengajar(` hanya model + 4 seed Fake. Menambah field dengan default aman.

## Rencana implementasi

### Batch 1 — Model dan plumbing kelasId

- Tambah `val kelasId: String = ""` pada `NotifikasiPengajar` di `PengajarNotifikasiRepository.kt`.
- Default `""` menjaga konstruktor lama tetap valid. Tidak perlu ubah `EmptyPengajarNotifikasiRepository` karena tidak ada konstruksi seed di sana.
- Teruskan `notif.kelasId` dari daftar notifikasi ke detail melalui extra baru `EXTRA_NOTIF_KELAS_ID` di `PengajarNotifikasiInstitusiActivity`.

### Batch 2 — Pemilihan kuis di Nilai Hasil Kuis

- `NilaiHasilKuisViewModelFactory(kelasId, kuisId: String = "")`.
- `NilaiHasilKuisViewModel(kelasId, kuisId = "")`:
  - Panggil `kuisRepo.kuisById(kuisId)` bila `kuisId` tidak blank, atau filter `list.firstOrNull { it.id == kuisId }` pada hasil `kuisPerKelas`.
  - Fallback ke `list[0]` hanya bila `kuisId` kosong/tidak ditemukan. Perilaku pemanggil lama tetap sama.
- `PengajarNilaiHasilKuisActivity` baca `EXTRA_KUIS_ID` dan teruskan ke factory. Default tetap `?: "1"` untuk kelas agar jalur lama tidak berubah.

### Batch 3 — Seed `k3` dan CTA detail

- Tambah kuis `k3` nyata di `FakeKuisRepository`: `kelasId="3"`, judul Basis Data, soal minimal representatif, status `dipublikasikan`.
- Seed notifikasi nilai: `sumberId="k3"`, `kelasId="3"`.
- `strings.xml`: tambah `notifikasi_lihat_nilai` = `"Lihat Nilai"` di samping `notifikasi_buka_tugas` / `notifikasi_lihat_pengumpulan`.
- `activity_notifikasi_detail_institusi.xml`: tambah `btnLihatNilai` `gone`, meniru style `btnBukaTugas`/`btnLihatPengumpulan` (`inst_bg_btn_primary`, 48dp, 16sp bold, ripple). Jangan ubah tombol lama.
- `PengajarNotifikasiDetailActivity.setupContextualActions(notifType, sumberId, kelasId)`:
  - Tampilkan `btnLihatNilai` hanya untuk `NILAI_DIBUTUHKAN` bila `sumberId` (kuisId) dan `kelasId` sama-sama tidak blank.
  - Intent ke `PengajarNilaiHasilKuisActivity` dengan `EXTRA_KELAS_ID=kelasId` dan `EXTRA_KUIS_ID=sumberId`.
  - Hapus komentar `ponytail:` khusus nilai. Pertahankan catatan bahwa `MATERI_BARU` dan `PENGUMUMAN_KELAS` tetap tanpa aksi.

### Batch 4 — Verifikasi

- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.
- Gate pra-commit: `useFakeData=false` hijau, kembali `true` hijau, diff `PengajarRepoConfig.kt` kosong.
- Instal ulang APK bila perangkat terhubung. Cek manual pengguna: buka Pusat Notifikasi, buka notifikasi `NILAI_DIBUTUHKAN` seed, tap `Lihat Nilai`, pastikan judul kuis Basis Data tampil (bukan kuis pertama Pemrograman Mobile), kembali tidak crash. Juga cek CTA tugas lama tetap muncul/tidak berubah.

## Di luar cakupan P5

- `MATERI_BARU` dan `PENGUMUMAN_KELAS`: tetap tanpa CTA. Tidak ada layar tujuan terverifikasi dengan extra ID materi/nilai yang cocok di P3; jangan paksa navigasi.
- Klik pelajar belum-mengumpulkan di `PengajarPengumpulanTugasActivity` masih toast TODO. Follow-up terpisah, bukan P5.
- Tidak ada perubahan repository interface, provider, atau manifest. Activity tujuan sudah terdaftar (digunakan jalur lama).

## Risiko

| Risiko | Mitigasi |
| --- | --- |
| Factory signature berubah, call site lain pecah | Grep dibuat: hanya satu pemanggil. Tambah param default agar call site lama tetap compile bila ada yang terlewat. |
| `kuisById` fake mengembalikan kuis lintas kelas | Prioritaskan `kuisPerKelas(kelasId)` lalu pilih `id == kuisId`; fallback `list[0]`. APS tetap konteks kelas yang benar. |
| Seed `k3` merusak daftar kuis kelas lain | `kelasId="3"` eksplisit. `kuisPerKelas("1")` pada fake punya quirk `|| kelasId == "1"` yang sudah ada; P5 tidak mengubahnya. Verifikasi manual cek judul. |
| Field model baru kosong dari backend kelak | CTA hanya tampil bila `kelasId` + `sumberId` terisi. Data lama tanpa kelas tetap tampil tanpa tombol, bukan navigasi salah. |

## Keputusan yang perlu disetujui

1. `kelasId` dibawa eksplisit di `NotifikasiPengajar`, bukan diturunkan dari `sumberId`. Alasan: `sumberId` sudah bermakna kuisId; mencampur makna menyebabkan bug P3.
2. Pemilihan kuis fallback `list[0]` dipertahankan hanya untuk jalur tanpa `EXTRA_KUIS_ID`. Jalur notifikasi selalu membawa kuisId eksplisit.
3. Label tombol: `Lihat Nilai` (baru, `notifikasi_lihat_nilai`).

## Verifikasi

- Build: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL in 7s.
- Gate pra-commit: `useFakeData=false` BUILD SUCCESSFUL in 3s; kembali `true` BUILD SUCCESSFUL in 2s; diff `PengajarRepoConfig.kt` kosong.
- Cek visual pengguna: cocok ("sudah benar dan cocok").

Hasil batch:

- Batch 1: `kelasId` default kosong pada `NotifikasiPengajar`; diteruskan via `EXTRA_NOTIF_KELAS_ID`.
- Batch 2: `NilaiHasilKuisViewModelFactory(kelasId, kuisId = "")`; `EXTRA_KUIS_ID` dibaca Activity; pilih `id == kuisId`, fallback `list[0]`.
- Batch 3: seed `k3` kelas Basis Data (`kelasId="3"`), notifikasi nilai membawa `sumberId="k3"` + `kelasId="3"`, string `notifikasi_lihat_nilai`, tombol `btnLihatNilai` `gone` default, tampil hanya untuk `NILAI_DIBUTUHKAN` dengan ID lengkap. Komentar ponytail nilai dihapus.
