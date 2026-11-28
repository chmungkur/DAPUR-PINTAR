# DAPUR PINTAR — Project Android

Aplikasi resep masakan Indonesia berbasis **Kotlin + XML**, dengan database lokal **Room**. Aplikasi tetap dapat membaca resep seed secara offline. Tombol **Perbarui** disediakan untuk mengambil paket resep dari sumber HTTPS yang Anda kelola sendiri.

## Status proyek

- Struktur proyek dan arsip ZIP telah dibuat.
- File sumber belum diuji dengan build Gradle pada perangkat Android pengguna. Jalankan langkah build di bawah untuk memverifikasi lingkungan Acode/Termux.
- Tombol pembaruan belum dapat mengambil data sampai `MANIFEST_URL` diatur ke alamat HTTPS publik milik Anda.
- Isi awal saat ini adalah 5 resep contoh, bukan katalog final besar.
- Tidak ada Firebase, Firestore, Google Sheets, atau Apps Script.

## Fitur starter

- Beranda dengan pencarian nama resep/bahan.
- Detail resep, bahan, dan langkah memasak.
- Room Database untuk penyimpanan lokal/offline.
- Impor seed awal dari `app/src/main/assets/recipes_seed.json`.
- Kerangka pembaruan satu tombol dengan pemeriksaan SHA-256.

## Build melalui Termux

1. Ekstrak folder `DAPUR-PINTAR` ke penyimpanan HP.
2. Buka Termux, pastikan Java 17 dan Android SDK sudah terpasang.
3. Masuk ke folder proyek. Contoh jika berada di penyimpanan bersama:

```bash
termux-setup-storage
cd /storage/emulated/0/DAPUR-PINTAR
```

4. Jika perintah `gradle` tersedia, jalankan:

```bash
gradle assembleDebug
```

Jika Gradle meminta konfigurasi atau gagal mengunduh plugin/dependensi, simpan keluaran error lengkap untuk diperiksa. Proyek ini belum menyertakan Gradle Wrapper.

APK jika build sukses akan berada di:
`app/build/outputs/apk/debug/app-debug.apk`

## Menyiapkan pembaruan resep online

Pembaruan satu tombol memerlukan dua file yang di-host pada URL HTTPS publik:

1. `recipes.json`: array JSON dengan skema yang sama seperti file seed.
2. `manifest.json`: contoh isi:

```json
{
  "dataUrl": "https://domain-anda.id/dapur-pintar/recipes.json",
  "sha256": "HASH_SHA256_DARI_FILE_RECIPES_JSON"
}
```

Hitung hash file JSON persis seperti yang di-host (byte UTF-8), misalnya di Termux:

```bash
sha256sum recipes.json
```

Kemudian ubah `MANIFEST_URL` pada `app/src/main/java/com/dapurpintar/app/update/UpdateConfig.kt` ke URL manifest HTTPS Anda. Jangan gunakan URL contoh. Setelah manifest dan paket dapat diakses publik, tombol Perbarui akan mengunduh, memeriksa hash, lalu menyimpan resep ke Room.

**Catatan penting:** Room adalah database lokal, bukan server. Agar pembaruan otomatis tersedia untuk semua pengguna, file JSON dan manifest harus diletakkan di hosting HTTPS yang dapat diakses publik. Tidak ada biaya database server dari aplikasi ini; biaya/kuota hosting mengikuti penyedia yang dipilih.

## Struktur utama

- `MainActivity.kt` — beranda, pencarian, dan tombol pembaruan.
- `RecipeDetailActivity.kt` — tampilan detail resep.
- `data/` — entity, DAO, Room database, parser seed.
- `update/` — konfigurasi dan pengelola pembaruan.
- `assets/recipes_seed.json` — resep awal.

## Catatan pengembangan

Ini adalah fondasi awal yang bisa dikembangkan. Sebelum rilis publik, tambahkan pengujian, katalog resep yang tervalidasi, gambar berlisensi, favorit dan perencana menu, aksesibilitas, kebijakan privasi, serta pengujian build pada perangkat target. Jangan memasukkan klaim nutrisi/alergen tanpa sumber yang dapat dipertanggungjawabkan.
