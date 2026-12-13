LAPORAN JALUR DATABASE PENGUMPULAN TUGAS — PENGARAJ INSTITUSI
TemanStudi Android, branch style-institusi
Client: com.example.projectmobile

1. RINGKASAN
Fitur UI Penilaian Pengumpulan Tugas sudah selesai di sisi client.
Backend (temannya) tinggal mengimplementasikan Firestore di class yang
meniru pola repository yang ada, lalu mengaktifkan mode produksi.

2. FILE KUNCI DI CLIENT
- app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarModel.kt
  - Data class Pengumpulan (baris 176-189): id, tugasId, pelajarId,
    namaPelajar, fotoUrl, waktuKumpul, namaFile, tipeFile, ukuranByte,
    url, jawabanText, nilai (Int?), catatanPengajar (String).
- app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarRepositories.kt
  - Interface PengumpulanRepository (baris 58-72):
    * statusPengumpulan(tugasId, query, filterStatus): Flow<DaftarPengumpulan>
    * kumpulkanTugas(tugasId, pelajarId, jawabanText, lampiran): Result<String>
    * getPengumpulanPelajar(pelajarId): Flow<List<Pengumpulan>>
    * pengumpulanById(id): Flow<Pengumpulan?>
    * nilaiPengumpulan(pengumpulanId, nilai, catatan): Result<Unit>
  - EmptyPengumpulanRepository: placeholder "Belum terhubung ke database".
  - object PengajarRepositoryProvider (baris 202-260):
    * providePengumpulanRepo() -> cek PengajarRepoConfig.useFakeData
      (true = FakePengumpulanRepository, false = EmptyPengumpulanRepository).
- app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarRepoConfig.kt
  - object PengajarRepoConfig { val useFakeData = true }.
- app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarFakeRepositories.kt
  - FakePengumpulanRepository (baris 310-416): stateful MutableStateFlow,
    simulasi daftar pengumpulan, nilaiPengumpulan validasi 0-100.

3. LANGKAH UNTUK BACKEND
1. Buat class FirestorePengumpulanRepository : PengumpulanRepository.
   Pola rujukan: FirestorePengajarProfilRepository di file yang sama
   (pakai FirebaseFirestore.getInstance()).
2. Implementasikan 5 method di atas dengan koleksi Firestore yang sesuai,
   misal koleksi "pengumpulan" dengan dokumen id = pengumpulanId dan field
   nilai (integer), catatan_pengajar (string).
3. Di PengajarRepositories.kt:
   - Hapus/komentari baris else EmptyPengumpulanRepository() pada
     providePengumpulanRepo().
   - Ganti dengan return FirestorePengumpulanRepository().
4. Di PengajarRepoConfig.kt: set PengajarRepoConfig.useFakeData = false.
5. Pastikan field di Firestore cocok dengan nama properti data class
   Pengumpulan (nilai, catatanPengajar, jawabanText, dll.).

4. CATATAN UI (sudah selesai)
- PengajarPenilaianTugasActivity: form nilai 0-100 + catatan, validasi
  input, simpan via repo, toast sukses lalu finish.
- PengajarPengumpulanTugasActivity: klik item sudah buka layar penilaian.
- PengajarPengumpulanAdapters: badge "Nilai X" / "Perlu Dinilai".
- Semua warna/drawable pakai token inst_* (tidak ada hex hardcode).

5. STATUS BUILD
- ./gradlew.bat :app:assembleDebug -> BUILD SUCCESSFUL.
- APK di-install ke perangkat HUYTXKGQVKTSQ4VC via adb.
- Belum di-commit (menunggu keputusan tim).
