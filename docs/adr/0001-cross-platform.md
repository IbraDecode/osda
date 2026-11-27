# ADR-0001: Flutter sebagai Framework UI Lintas Platform

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA adalah platform komunikasi offline lintas perangkat, bukan hanya satu aplikasi walkie-talkie. Tim terdiri dari developer dan agen AI, sehingga konsistensi struktur proyek dan kemampuan menghasilkan UI dari satu basis kode penting. Fokus saat ini adalah Android terlebih dahulu, dengan POC sebelum perbagus UI, tetapi arah produk tetap lintas platform.

Kebutuan utama lapisan UI:

- satu implementasi antarmuka yang dapat dipakai ulang di Android dan, di masa depan, iOS;
- pemisahan yang jelas antara tampilan dan logika native yang sensitif terhadap platform (jaringan, audio, izin, dan kemampuan perangkat);
- kemampuan membangun prototipe cepat tanpa mengunci desain ke satu vendor sistem operasi.

Di mesin penulisan ADR ini, Flutter **belum terpasang**, sehingga keputusan ini adalah keputusan arsitektur, bukan pernyataan bahwa proyek sudah dapat dibangun.

## Keputusan

Kami memilih **Flutter** sebagai framework UI untuk OSDA.

- Seluruh antarmuka pengguna OSDA ditulis dengan Flutter/Dart.
- Fungsi yang bergantung pada sistem operasi — networking, audio capture/playback, deteksi kemampuan perangkat, dan izin — diimplementasikan sebagai **modul native** yang dipanggil melalui jembatan/platform channel dari Flutter.
- Lapisan Flutter tidak boleh berisi logika protokol, routing, atau kriptografi; lapisan tersebut berada di luar UI (lihat [ADR-0003](0003-transport-abstraction.md), [ADR-0008](0008-audio-pipeline.md), [ADR-0010](0010-cryptography.md)).
- Kontrak antara Flutter dan modul native dibuat eksplisit dan didokumentasikan agar dapat diuji terpisah.

## Alternatif yang Dipertimbangkan

1. **Native Android (Kotlin) untuk seluruh aplikasi** — lebih dekat ke API perangkat, tetapi UI harus ditulis ulang untuk iOS dan tidak mendukung target lintas platform tanpa biaya tambahan.
2. **React Native** — juga lintas platform, tetapi menambah lapisan jembatan JavaScript dan bukan pilihan yang disepakati tim untuk basis kode ini.
3. **UI native terpisah per platform dengan protokol bersama** — fleksibel, tetapi duplikasi UI bertentangan dengan fokus POC cepat dan keterbatasan sumber daya tim.
4. **Web UI (Flutter Web/HTML)** — cocok untuk alat internal, tetapi tidak sesuai untuk fungsi offline yang bergantung pada kemampuan radio perangkat.

## Konsekuensi

- Positif: satu basis kode UI untuk Android dan rencana iOS; iterasi tampilan cepat; batas yang jelas antara tampilan dan modul native.
- Negatif: dibutuhkan disiplin menjaga platform channel tetap tipis; bugs jembatan dapat menyulitkan debugging lintas bahasa.
- Negatif: Flutter harus dipasang dan dikonfigurasi sebelum implementasi UI dimulai; belum tersedia di mesin saat ADR ini ditulis.
- Netral: keputusan ini **tidak** memilih teknologi transport, codec, atau penyimpanan — semua itu diatur oleh ADR tersendiri.

## Catatan Implementasi

- Pasang Flutter dan toolchain Android sesuai kondisi mesin AlmaLinux 9.7; jangan mengasumsikan lingkungan Ubuntu/Debian.
- Java, `adb`, dan `sdkmanager` juga belum terpasang; ini menjadi prasyarat sebelum pengujian pada OPPO A60 ([ADR-0002](0002-android-first.md)).
- Modul native awal difokuskan pada networking dan audio; UI menyusul setelah POC transport berjalan ([ADR-0004](0004-nearby-connections.md)).
- Jangan menambah library UI atau plugin baru tanpa ADR atau catatan keputusan yang menjelaskan keperluannya.

## Referensi

- Dokumentasi resmi Flutter: https://docs.flutter.dev/
- Flutter platform channels: https://docs.flutter.dev/platform-integration/platform-channels
- Terkait: [ADR-0002](0002-android-first.md), [ADR-0003](0003-transport-abstraction.md), [ADR-0006](0006-ios-networking.md)
