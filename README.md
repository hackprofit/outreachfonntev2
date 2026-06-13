# AI Outreach Pro

Aplikasi Android untuk outreach marketing ke WhatsApp dan Instagram secara semi-manual.

## Fitur
- 📋 **Campaign Management** — Buat campaign dengan teks + gambar
- 📱 **WhatsApp** — Kirim teks + gambar langsung ke nomor WA
- 📸 **Instagram** — Teks auto-copy ke clipboard + buka DM (semi-manual, 2 tap)
- 👥 **Import Kontak** — Via CSV atau tambah manual
- 📝 **Template Pesan** — Dengan variabel `{nama}`
- 📊 **Analitik** — Statistik per platform
- ⚙️ **Queue System** — Antrian pengiriman terkelola

## Setup GitHub Actions (Build APK)

1. Fork / upload project ini ke GitHub
2. Pastikan repository **public** atau Actions diaktifkan
3. Push ke branch `main` → GitHub Actions otomatis build APK
4. Download APK dari tab **Actions → Artifacts** atau **Releases**

## Format CSV Import

```
nama,phone,instagram,kategori,catatan
Budi Santoso,628123456789,budisantoso,VIP,Pelanggan lama
Sari Dewi,628987654321,saridewi,,
```

- `phone`: format 628xx (tanpa + atau spasi)
- `instagram`: username tanpa @
- Kolom kategori & catatan opsional

## Alur Penggunaan

1. **Template** → Buat template pesan
2. **Import** → Import kontak CSV atau tambah manual
3. **Campaign** → Buat campaign, pilih template + platform + gambar
4. **Campaign → Kirim** → Pilih kontak → Tambah ke Queue
5. **Queue** → Tekan tombol Kirim untuk setiap kontak

## Alur Instagram (Semi-Manual)

Saat tombol "Kirim" di Queue ditekan untuk kontak IG:
1. ✅ Teks pesan otomatis disalin ke clipboard
2. ✅ Gambar disimpan ke galeri (jika ada)
3. ✅ Instagram dibuka ke profil/DM username tujuan
4. 👆 User: **paste teks** (long-press di kolom DM) + **attach gambar** dari galeri

Hanya **2 tap** oleh user!

## Tech Stack

- Kotlin + Jetpack Compose
- Room Database
- Material Design 3
- Navigation Compose
- Coil (image loading)
- Min SDK: Android 8.0 (API 26)
