# Penjelasan Teknis & Arsitektur Halaman Profil Mode Mandiri
## Dokumentasi Presentasi untuk Dosen Pengampu

Dokumen ini menyajikan penjelasan komprehensif mengenai arsitektur, komponen, alur navigasi, dan implementasi teknis dari halaman **Profil pada Mode Mandiri (Independent Mode)** untuk kedua peran utama dalam aplikasi TemanStudi: **Pengajar Mandiri** dan **Pelajar Mandiri**.

---

## 1. Arsitektur Bersama (*Shared Architecture*)
Berbeda dengan beberapa modul fitur yang memisahkan *Activity* antara mode institusi dan mandiri, modul **Profil** dirancang menggunakan **arsitektur terpusat dan bersama (*Shared Components*)**. 
Artinya, *Activity* profil utama (`ProfilMenuActivity`, `ProfilSayaActivity`, `EditProfilActivity`) menangani **kedua mode (Institusi dan Mandiri)** serta **kedua peran (Pengajar dan Pelajar)** secara dinamis melalui percabangan kode berbasis parameter `role` dan `mode` yang dikirim lewat Intent (`UiKit.roleOf(intent)` dan `UiKit.modeOf(intent)`).

---

## 2. Daftar File Activity Terkait Profil Mandiri
1. **`ProfilMenuActivity`** (`ProfilMenuActivity.kt`):
   - **Fungsi**: Pusat menu profil yang menyesuaikan daftar opsinya berdasarkan `role` dan `mode`.
   - **Perbedaan Mode Mandiri**: Pada Mode Mandiri, menu *"Informasi Institusi"* disembunyikan (karena tidak terikat institusi tertentu), namun ditambahkan menu khusus *"Mode Pembelajaran"* bagi pelajar agar dapat berpindah mode.
2. **`ProfilSayaActivity`** (`ProfilSayaActivity.kt`):
   - **Fungsi**: Menampilkan ringkasan biodata dan informasi pribadi pengguna.
3. **`EditProfilActivity`** (`EditProfilActivity.kt`):
   - **Fungsi**: Formulir penyuntingan profil dengan field yang disederhanakan pada Mode Mandiri (hanya Nama, Email, dan Nomor Telepon tanpa NIM, Fakultas, atau Program Studi institusional).

---

## 3. Alur Navigasi Lengkap (Navigation Flow)
Alur navigasi profil pada Mode Mandiri diakses melalui menu navigasi bawah (*Bottom Navigation* mandiri):

```text
[Bottom Navigation Mandiri: Tab "Profil"]
                   │
                   ▼
         [ProfilMenuActivity]
                   ├──> ProfilSayaActivity ──(Tombol "Edit Profil")──> EditProfilActivity
                   ├──> TampilanActivity
                   ├──> KeamananActivity
                   ├──> NotifikasiActivity
                   ├──> ModePembelajaranActivity (Memungkinkan pelajar pindah mode)
                   ├──> BantuanActivity
                   ├──> KebijakanPrivasiActivity
                   ├──> TentangActivity
                   └──> Tombol "Keluar" ──(Dialog Konfirmasi UiKit.showLogoutDialog)──> KeluarActivity ──> LoginActivity
```

---

## 4. Temuan Arsitektur: Modul Profil Tanpa Data Class
Berbeda dari modul lain seperti `Tugas`, `Kuis`, `Materi`, atau `Kelas` yang semuanya memiliki *data class* terstruktur, **Modul Profil TIDAK MEMILIKI *data class* sama sekali**. 
- **Implementasi**: Seluruh data profil dikelola sebagai pasangan kunci-nilai (*key-value pairs*) string lepas di dalam `SharedPreferences` menggunakan konstanta statis (`ProfileStore.NAMA`, `ProfileStore.EMAIL`, dll.).
- **Konsekuensi**: Fleksibel dalam menambah field, namun tidak memiliki *type-safety* dan rawan *typo* pengetikan *key*.

---

## 5. Perbedaan Profil Pengajar Mandiri vs. Pelajar Mandiri
Meskipun menggunakan *Activity* yang sama, data yang ditampilkan divalidasi melalui fungsi **`ProfileStore.fieldsFor(role, mode)`**:

| Atribut / Field | Pengajar Mandiri | Pelajar Mandiri |
| :--- | :--- | :--- |
| **Label Peran** | "Pengajar" | "Pelajar" / "Mahasiswa" |
| **Field Informasi Pribadi** | Nama Lengkap, Email, Nomor Telepon. | Nama Lengkap, Email, Nomor Telepon. |
| **Field Institusional** | Tidak ada (ditiadakan pada Mode Mandiri). | Tidak ada (ditiadakan pada Mode Mandiri). |
| **Akses Menu Mode** | Tidak menampilkan menu "Mode Pembelajaran". | Menampilkan menu "Mode Pembelajaran" untuk opsi switch mode. |

---

## 6. Implementasi Teknis & Studi Kasus

### A. Pola Form Generik (`getters` / `editors` / `labels` / `required`) di `EditProfilActivity.kt`
Modul `EditProfilActivity` menerapkan pola **Form Generik berbasis Map**:
* **`getters`: `Map<String, () -> String>`**: Menyimpan fungsi lambda untuk mengambil nilai input saat tombol simpan ditekan (*deferred execution*).
* **`editors`: `Map<String, EditText?>`**: Menyimpan referensi komponen `EditText` fisik untuk penanganan validasi error (`et.error = ...`).

**Kutipan Kode Lengkap Fungsi `save()` di `EditProfilActivity.kt`**:
```kotlin
private fun save() {
    // 1. Validasi kolom wajib
    for (field in required) {
        val v = getters[field]?.invoke().orEmpty()
        if (v.isBlank()) {
            val name = labels[field] ?: field
            val et = editors[field]
            if (et != null) {
                et.error = "$name harus diisi"
                et.requestFocus()
            } else {
                UiKit.toast(this, "$name harus dipilih")
            }
            return
        }
    }
    // 2. Menyimpan data ke ProfileStore
    for ((field, getter) in getters) {
        ProfileStore.put(this, role, field, getter())
    }
    UiKit.toast(this, "Profil berhasil diperbarui")
    finish()
}
```

### B. Keamanan: Ubah Kata Sandi (`KeamananActivity.kt`)
Pengguna dapat mengubah kata sandi akun melalui `KeamananActivity`. Berikut adalah kutipan logika validasi formulir sandi:
```kotlin
private fun changePassword() {
    val current = etCurrent.text.toString()
    val newPass = etNew.text.toString()
    val confirm = etConfirm.text.toString()

    etCurrent.error = null
    etNew.error = null
    etConfirm.error = null

    if (current.isEmpty()) {
        etCurrent.error = "Masukkan kata sandi saat ini"
        return
    }
    if (newPass.length < 6) {
        etNew.error = "Kata sandi baru minimal 6 karakter"
        return
    }
    if (newPass == current) {
        etNew.error = "Kata sandi baru harus berbeda"
        return
    }
    if (confirm != newPass) {
        etConfirm.error = "Konfirmasi kata sandi tidak sama"
        return
    }

    val user = FirebaseAuthManager.currentUser
    val email = user?.email
    if (user == null || email.isNullOrBlank()) {
        UiKit.toast(this, "Sesi tidak ditemukan. Silakan masuk kembali.")
        return
    }

    val credential = EmailAuthProvider.getCredential(email, current)
    user.reauthenticate(credential)
        .addOnSuccessListener {
            user.updatePassword(newPass)
                .addOnSuccessListener {
                    UiKit.toast(this, "Kata sandi berhasil diubah")
                    etCurrent.text.clear()
                    etNew.text.clear()
                    etConfirm.text.clear()
                }
                .addOnFailureListener { e ->
                    UiKit.toast(this, "Gagal mengubah kata sandi: ${e.message}")
                }
        }
        .addOnFailureListener {
            etCurrent.error = "Kata sandi saat ini salah (atau akun masuk lewat Google)"
        }
}
```

### C. Logout (Keluar dari Akun)
Ketika pengguna menekan tombol *"Keluar"* pada menu profil:
1. Dialog konfirmasi ditampilkan melalui fungsi helper **`UiKit.showLogoutDialog(...)`** (didefinisikan di `UiKit.kt`).
2. Jika pengguna menekan tombol konfirmasi *"Keluar"*, dialog ditutup dan aplikasi membuka **`KeluarActivity`**:
   ```kotlin
   setOnClickListener {
       dialog.dismiss()
       open(activity, KeluarActivity::class.java, role, mode)
   }
   ```
3. Di dalam `KeluarActivity.kt`, sesi Firebase Auth ditutup (`FirebaseAuthManager.signOut()`) dan data profil lokal dibersihkan (`ProfileStore.clear(this)`).
4. Setelah jeda animasi singkat (*loading*), aplikasi membersihkan seluruh *back stack* dan mengarahkan pengguna kembali ke `LoginActivity`:
   ```kotlin
   private fun goToLogin() {
       val intent = Intent(this, LoginActivity::class.java).apply {
           flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
       }
       startActivity(intent)
       finish()
   }
   ```

### D. Percabangan Menu Pelajar (`ProfilMenuActivity.kt`)
Pernyataan percabangan untuk menampilkan menu *"Mode Pembelajaran"* pada profil pelajar terdefinisi di baris 34 file `ProfilMenuActivity.kt`:
```kotlin
if (!ProfileStore.isTeacher(role)) {
    items.add(MenuItem(R.drawable.ic_book, "Mode Pembelajaran") {
        startActivity(android.content.Intent(this, ModePembelajaranActivity::class.java))
    })
}
```

---

## 7. Temuan Arsitektur: Keterbatasan `ProfileStore`
Berbeda dengan modul lain yang menggunakan *Repository* dengan sinkronisasi *cloud*, **`ProfileStore` murni berbasis penyimpanan lokal (`SharedPreferences`)**. 
- **Implikasi**: Data profil yang disunting pengguna **tidak akan tersimpan ke server/cloud**. Data hanya ada di memori perangkat lokal dan akan terhapus jika aplikasi dihapus (*uninstall*) atau perangkat diganti.
- **Rekomendasi Masa Depan**: Modul Profil perlu dimigrasikan ke pola `ProfilRepository` yang terhubung dengan *backend* jarak jauh.

---

## 9. Tanya Jawab Pengujian & Presentasi (10 Pertanyaan Dosen)
1. **T: Mengapa modul Profil Mode Mandiri menggunakan Activity yang sama dengan Mode Institusi?**
   - **J**: Karena struktur menu dan halaman profil memiliki komponen dasar yang serupa, sehingga diterapkan *shared components* dengan percabangan logika kondisi `mode` dan `role` di dalam `ProfileStore`.
2. **T: Bagaimana cara aplikasi membedakan data profil antara Pengajar Mandiri dan Pelajar Mandiri?**
   - **J**: Melalui fungsi kunci komposit `key(role, field) = "${role}_$field"` di dalam `ProfileStore`.
3. **T: Apakah data profil mandiri tersinkronisasi ke server?**
   - **J**: Sama seperti mode institusi, pada tahap ini penyimpanan profil bersifat lokal menggunakan `SharedPreferences`.
4. **T: Apa fungsi dari `getters` menggunakan lambda di `EditProfilActivity`?**
   - **J**: Agar pengambilan teks dari komponen input dilakukan secara *deferred* (tepat saat tombol Simpan diklik).
5. **T: Bagaimana validasi kolom wajib pada form mandiri?**
   - **J**: Kolom yang masuk dalam koleksi `required` divalidasi kekosongannya; jika kosong, fokus diarahkan ke *EditText* terkait dengan pesan error.
6. **T: Mengapa menu "Informasi Institusi" tidak ada pada Mode Mandiri?**
   - **J**: Karena pengguna Mode Mandiri tidak terikat dengan institusi pendidikan formal tertentu.
7. **T: Bagaimana cara pelajar mandiri beralih kembali ke Mode Institusi?**
   - **J**: Melalui menu *"Mode Pembelajaran"* di `ProfilMenuActivity` yang membuka `ModePembelajaranActivity`.
8. **T: Bagaimana metode *onResume()* membantu pembaruan data profil?**
   - **J**: Setiap kali pengguna kembali dari halaman Edit Profil, `onResume()` memastikan tampilan dimuat ulang dengan data terbaru dari penyimpanan lokal.
9. **T: Apakah field institusional seperti NIM atau Program Studi muncul pada Mode Mandiri?**
   - **J**: Tidak. `ProfileStore.fieldsFor(role, mode)` secara otomatis menyembunyikan field institusional tersebut pada Mode Mandiri.
10. **T: Apakah halaman profil mandiri mendukung orientasi lanskap?**
    - **J**: Tidak, orientasi dikunci ke potret (`portrait`) demi konsistensi tampilan dengan desain Figma.

---

## 10. Daftar Istilah Teknis (Glossary)
1. **ViewModel**: Komponen arsitektur Android untuk mengelola data UI yang tahan terhadap perubahan konfigurasi.
2. **Repository**: Lapisan abstraksi data yang menyembunyikan sumber data asli dari UI.
3. **Lambda**: Fungsi anonim yang dapat diteruskan sebagai parameter untuk dieksekusi nanti.
4. **SharedPreferences**: Penyimpanan lokal berbasis *key-value* di Android.
5. **Singleton**: Pola desain untuk memastikan kelas hanya memiliki satu instansiasi tunggal.
6. **Flow**: Aliran data asinkron reaktif di Kotlin Coroutines.
7. **Activity**: Komponen layar tunggal dalam aplikasi Android.
8. **Intent**: Objek komunikasi untuk berpindah antar komponen Android.
9. **DiffUtil**: Utilitas RecyclerView untuk pembaruan daftar data secara efisien.
10. **CardView**: Komponen tampilan berbentuk kartu dengan sudut melengkung.

---
*Dokumentasi ini disusun untuk melengkapi portofolio penjelasan teknis dan arsitektur aplikasi TemanStudi pada Mode Mandiri.*
