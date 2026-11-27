# ADR-0011: SQLite untuk Penyimpanan Lokal

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA harus tetap berfungsi tanpa koneksi internet dan tanpa backend wajib ([ADR-0014](0014-backend-policy.md)). Karena itu, sebagian data harus hidup di perangkat: konfigurasi, identitas lokal, metadata percakapan, riwayat pesan teks, dan status pengiriman. Data ini perlu bertahan setelah aplikasi ditutup dan dapat diakses oleh modul native maupun lapisan Flutter melalui kontrak yang jelas.

Belum ada skema final atau implementasi enkripsi lokal yang diuji; rencana enkripsi lokal mengikuti kebijakan [ADR-0010](0010-cryptography.md).

## Keputusan

Kami memilih **SQLite** sebagai penyimpanan lokal OSDA.

- SQLite dipakai untuk:
  - konfigurasi aplikasi dan preferensi pengguna;
  - metadata percakapan dan peer yang dikenal;
  - pesan teks lokal beserta status pengirimannya;
  - catatan minim tentang sesi suara (bukan sampel audio mentah).
- Payload suara yang sudah dikodekan ([ADR-0007](0007-audio-codec.md)) tidak disimpan permanen sebagai file besar dalam skema awal; ini menjadi keputusan terpisah jika dibutuhkan.
- Akses database dikapsulkan dalam modul penyimpanan; UI Flutter tidak menulis SQL langsung.
- **Enkripsi lokal direncanakan** dengan library teraudit sesuai [ADR-0010](0010-cryptography.md), bukan dengan skema buatan sendiri.
- Migrasi skema harus versi dan terdokumentasi agar pembaruan aplikasi tidak merusak data pengguna.

## Alternatif yang Dipertimbangkan

1. **SharedPreferences / UserDefaults saja** — cukup untuk konfigurasi kecil, tetapi tidak sesuai untuk riwayat pesan dan query.
2. **File JSON per percakapan** — sederhana, tetapi sulit untuk indeks, query, dan pembaruan konkuren.
3. **ObjectBox / Realm** — menawarkan ORM, tetapi menambah dependensi dan teknologi baru tanpa kebutuhan yang terbukti.
4. **Penyimpanan hanya di server** — bertentangan dengan prinsip offline-first dan kebijakan backend opsional.

## Konsekuensi

- Positif: SQLite tersedia di Android dan iOS, ringan, dan dikenal luas.
- Positif: transaksi dan skema memberi dasar untuk konsistensi status pesan.
- Negatif: enkripsi lokal belum diterapkan; data di perangkat belum boleh dianggap aman sebelum ada bukti.
- Negatif: perlu perhatian pada migrasi dan konkurensi akses dari modul native dan Flutter.
- Netral: keputusan ini tidak menentukan format pesan di kabel ([ADR-0009](0009-serialization.md)).

## Catatan Implementasi

- Rancang tabel minimal untuk konfigurasi, peer, percakapan, dan pesan; versi skema dicatat sejak awal.
- Gunakan library SQLite yang sudah tersedia untuk platform, bukan mengimplementasikan mesin database sendiri.
- Jangan mengklaim data terenkripsi sebelum implementasi dan pengujian enkripsi lokal selesai.
- Jika kebutuhan penyimpanan audio berubah secara signifikan, buat ADR baru.

## Referensi

- SQLite documentation: https://www.sqlite.org/docs.html
- Android SQLite (android.database.sqlite): https://developer.android.com/reference/android/database/sqlite/package-summary
- Terkait: [ADR-0010](0010-cryptography.md), [ADR-0014](0014-backend-policy.md)
