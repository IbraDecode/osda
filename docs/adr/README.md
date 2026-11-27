# Architecture Decision Records (ADR) — OSDA

Direktori ini berisi catatan keputusan arsitektur untuk **OSDA**, platform komunikasi offline lintas perangkat. Produk utama adalah **OSDA Radio**. Visi: **"Stay Connected. Without Internet."**

OSDA bukan sekadar aplikasi walkie-talkie: protokol, transport, routing, dan aplikasi dipisahkan agar dapat dikembangkan dan diuji secara independen.

## Indeks ADR

| ADR | Judul | Status | Inti keputusan |
| --- | --- | --- | --- |
| [0001](0001-cross-platform.md) | Flutter sebagai framework UI lintas platform | Accepted | Flutter untuk UI; modul native untuk networking dan audio |
| [0002](0002-android-first.md) | Android-first dengan OPPO A60 sebagai perangkat validasi | Accepted | Android didahulukan; iOS belum dinyatakan kompatibel |
| [0003](0003-transport-abstraction.md) | Abstraksi transport OSDA | Accepted | Adapter transport dapat diganti tanpa mengubah protokol |
| [0004](0004-nearby-connections.md) | Nearby Connections sebagai transport POC pertama | POC | Digunakan untuk validasi awal, bukan fondasi permanen |
| [0005](0005-android-native-networking.md) | Wi-Fi Direct / Wi-Fi Aware di Android | Research | Dievaluasi lewat capability detection, bergantung hardware |
| [0006](0006-ios-networking.md) | Jaringan iOS dengan Swift dan Network Framework | Future | Rencana; butuh macOS/Xcode dan iPhone |
| [0007](0007-audio-codec.md) | Opus sebagai codec audio awal | Accepted | RFC 6716, mono, 16–24 kHz, frame 20 ms sebagai titik awal eksperimen |
| [0008](0008-audio-pipeline.md) | Pemisahan pipeline audio | Accepted | capture → encoding → transport → decoding → playback; real-time ≠ reliable |
| [0009](0009-serialization.md) | Protocol Buffers sebagai kandidat serialisasi | Proposed | Perlu uji overhead dan evolusi schema sebelum final |
| [0010](0010-cryptography.md) | Kebijakan kriptografi | Accepted | Tidak membuat algoritma sendiri; library teraudit; E2EE |
| [0011](0011-local-storage.md) | SQLite untuk penyimpanan lokal | Accepted | Metadata, konfigurasi, pesan lokal; enkripsi lokal direncanakan |
| [0012](0012-mesh-routing.md) | Routing engine terpisah dari transport | Research | Live Engine vs Delivery Engine; flood terkontrol untuk teks, relay suara terkontrol |
| [0013](0013-source-strategy.md) | Strategi sumber hybrid | Accepted | Core/protocol SDK open-source, aplikasi resmi dan internal tools private |
| [0014](0014-backend-policy.md) | Kebijakan backend | Accepted | Tidak ada backend wajib untuk fungsi offline; server opsional di masa depan |
| [0015](0015-rust-adoption.md) | Adopsi Rust ditunda | Deferred | Dipertimbangkan ulang jika kebutuhan shared core terbukti |

## Status yang digunakan

- **Accepted** — keputusan berlaku untuk implementasi saat ini.
- **POC** — diterapkan terbatas untuk pembuktian konsep; tidak dianggap final.
- **Research** — sedang dievaluasi; belum menjadi keputusan implementasi.
- **Proposed** — usulan yang menunggu bukti atau persetujuan.
- **Future** — direncanakan, tetapi belum dapat dieksekusi di lingkungan saat ini.
- **Deferred** — sengaja ditunda dengan syarat evaluasi ulang yang jelas.

## Aturan perubahan ADR

1. Seluruh isi ADR ditulis dalam **bahasa Indonesia**.
2. ADR dengan status **Accepted** tidak diedit untuk mengubah keputusan. Agen yang ingin mengubahnya **wajib membuat ADR baru** (nomor berikutnya) yang menyatakan ADR mana yang digantikan, membandingkan alternatif, menyertakan benchmark atau bukti yang dapat direproduksi, dan meminta persetujuan **owner** sebelum diterapkan.
3. Angka performa, hasil benchmark, atau klaim "tes lulus" **hanya boleh ditulis jika berasal dari pengujian nyata** yang dicatat sumbernya. Dilarang mengarang angka.
4. **Tidak boleh menambah teknologi baru** ke dalam stack tanpa ADR baru yang menjelaskan alasan, alternatif, dan konsekuensinya.
5. Status harus jujur terhadap kondisi aktual. Jangan menulis bahwa toolchain terpasang atau pengujian berhasil tanpa bukti.
6. Nomor ADR bersifat monoton dan tidak digunakan ulang; ADR lama tidak dihapus.
7. Perubahan arsitektur hanya dicatat di direktori ini. File di luar `/root/osda/docs/adr/` tidak diubah oleh proses penulisan ADR.

## Konteks lingkungan saat penulisan

Kondisi mesin yang jujur pada tanggal 2026-11-27: AlmaLinux 9.7 (bukan Ubuntu/Debian), arsitektur x86_64, git 2.47.3, GitHub CLI 2.103.3 Login sebagai **IbraDecode**, identitas git **Ibra Ramdan <ibradecode@gmail.com>**. Flutter, Java, `adb`, dan `sdkmanager` **belum terpasang**. OPPO A60 **belum tersambung via ADB**. iPhone **belum tersedia**. Karena itu, seluruh rencana pengujian perangkat dalam ADR bersifat **rencana**, bukan hasil yang sudah dicapai.

## Referensi internal

- Visi produk dan batasan strategi: konteks yang diberikan tim rekayasa OSDA (2026-11-27).
- Hubungan antar-keputusan: lihat tautan pada kolom ADR di atas.
