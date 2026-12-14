# LAPORAN FINAL: UI Pengajar Institusi & Struktur Jalur Backend

## 1. Status Akhir UI Pengajar Institusi
Seluruh layar dan alur navigasi utama untuk **Pengajar Mode Institusi** telah selesai diimplementasikan dengan styling konsisten (`inst_*`). 
- **Layar Utama**: Beranda, Kelas Saya, Notifikasi, Diskusi.
- **Layar Detail**: Materi, Tugas, Pengumpulan, Kuis, Penilaian.
- **Layar Pendukung**: Presensi Manual, Detail Pengumuman.
- **Status Integrasi**: UI sudah terikat dengan `FakeRepository` untuk verifikasi visual pada perangkat fisik.

## 2. Struktur Jalur Backend (Panduan Integrasi)
Aplikasi saat ini menggunakan pola **Repository Provider** dengan konfigurasi `useFakeData`. Untuk beralih ke Backend (Firestore), silakan ikuti panduan berikut:

### Lokasi Utama Integrasi:
`app/src/main/java/com/example/projectmobile/ui/pengajar/institusi/PengajarRepositories.kt`

### Checklist Repository yang Perlu Implementasi Firestore:

| Interface | Implementasi Saat Ini | Target (Firestore) |
| :--- | :--- | :--- |
| `PengajarProfilRepository` | `EmptyPengajarProfilRepository` | `FirestorePengajarProfilRepository` |
| `PengajarKelasRepository` | `EmptyPengajarKelasRepository` | `FirestorePengajarKelasRepository` |
| `MateriRepository` | `EmptyMateriRepository` | `FirestoreMateriRepository` |
| `TugasRepository` | `EmptyTugasRepository` | `FirestoreTugasRepository` |
| `PengumpulanRepository` | `EmptyPengumpulanRepository` | `FirestorePengumpulanRepository` |
| `KuisRepository` | `EmptyKuisRepository` | `FirestoreKuisRepository` |
| `HasilKuisRepository` | `EmptyHasilKuisRepository` | `FirestoreHasilKuisRepository` |
| `DiskusiRepository` | `EmptyDiskusiRepository` | `FirestoreDiskusiRepository` |
| `ChatAiRepository` | `EmptyChatAiRepository` | `FirestoreChatAiRepository` |
| `PengajarNotifikasiRepository` | `EmptyPengajarNotifikasiRepository` | `FirestoreNotifikasiRepository` |

### Prosedur Integrasi:
1. **Buat Class**: Implementasikan setiap interface di atas menggunakan SDK Firebase Firestore.
2. **Inject ke Provider**: Update `PengajarRepositories.kt` untuk mengembalikan class Firestore tersebut.
3. **Switch Flag**: Ubah `PengajarRepoConfig.useFakeData = false` di dalam file `PengajarRepoConfig.kt`.

### Catatan untuk Backend Developer:
- **Konteks**: Seluruh `uid` pengajar diambil dari `FirebaseAuthManager.currentUser?.uid`.
- **Struktur**: Gunakan pola yang sama dengan `FirestorePengajarProfilRepository` yang sudah ada (menggunakan `kotlinx.coroutines.flow.Flow` untuk data reaktif).
- **Fallback**: Jika terjadi kesalahan data, pastikan mengembalikan `Result.failure()` atau `flowOf(emptyList())`, dilarang memberikan *silent default* yang kosong/palsu.
