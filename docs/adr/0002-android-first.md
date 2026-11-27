# ADR-0002: Android-first dengan OPPO A60 sebagai Perangkat Validasi Utama

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA menargetkan komunikasi offline lintas perangkat, tetapi pengembangan harus dimulai dari satu platform yang dapat dikendalikan dan diuji. Tim memiliki akses fisik ke perangkat Android **OPPO A60**, sementara iPhone belum tersedia. Di mesin penulisan ADR, `adb`, Java, dan `sdkmanager` **belum terpasang**, dan OPPO A60 **belum tersambung via ADB**. Dengan demikian, perangkat ini menjadi *target validasi yang direncanakan*, bukan perangkat yang sudah diuji.

Pertimbangan tambahan:

- Android menyediakan API jaringan lokal (Nearby Connections, Wi-Fi Direct, Wi-Fi Aware) yang sesuai untuk POC transport pertama.
- Platform iOS memerlukan macOS/Xcode dan perangkat iPhone; keduanya tidak tersedia saat ini.
- Mesin saat ini adalah AlmaLinux 9.7 x86_64, sehingga build iOS tidak memungkinkan.

## Keputusan

Kami memilih **Android sebagai platform pertama** dan **OPPO A60 sebagai perangkat validasi utama** untuk POC OSDA Radio.

- Semua POC transport, audio, dan routing dijalankan dan diverifikasi terlebih dahulu di Android.
- Kompatibilitas iOS **belum dinyatakan**. Implementasi iOS mengikuti [ADR-0006](0006-ios-networking.md) dengan status Future.
- API khusus Android dibungkus di balik abstraksi ([ADR-0003](0003-transport-abstraction.md)) agar keputusan ini tidak mengunci protokol ke vendor.
- Klausul "kompatibel dengan iOS" tidak boleh ditulis dalam materi produk sebelum ada pengujian nyata pada iPhone.

## Alternatif yang Dipertimbangkan

1. **iOS-first** — ditolak karena tidak ada macOS/Xcode dan iPhone; tidak mungkin divalidasi di lingkungan saat ini.
2. **Keduanya paralel sejak awal** — ditolak karena iOS tidak dapat dibangun di Linux dan akan memperlambat POC tanpa bukti.
3. **Emulator-only** — dapat melengkapi pengujian, tetapi tidak menggantikan validasi pada perangkat fisik dengan radio dan perilaku daya nyata.
4. **Android generic tanpa perangkat referensi** — kurang konkret; OPPO A60 memberi target yang jelas untuk pencatatan hasil.

## Konsekuensi

- Positif: satu target nyata untuk iterasi POC dan pencatatan hasil.
- Positif: API Android tersedia untuk eksperimen transport tanpa menunggu platform lain.
- Negatif: hasil POC belum dapat digeneralisasi ke perangkat Android lain ataupun iOS sebelum diuji.
- Negatif: penggunaan fitur yang bergantung pada hardware (misalnya Wi-Fi Aware) harus diverifikasi pada OPPO A60, bukan diasumsikan tersedia ([ADR-0005](0005-android-native-networking.md)).

## Catatan Implementasi

- Prasyarat sebelum validasi: pasang JDK/SDK Android, `adb`, dan `sdkmanager`; hubungkan OPPO A60 via ADB dengan izin pengembang yang sesuai.
- Catat versi Android, build perangkat, dan versi toolchain di setiap laporan pengujian agar hasil dapat direproduksi.
- Jangan mengklaim tes lulus atau koneksi berhasil sebelum perangkat benar-benar terhubung dan log tersedia.
- UI Flutter mengikuti [ADR-0001](0001-cross-platform.md), tetapi prioritas implementasi tetap pada POC transport dan audio.

## Referensi

- Dokumentasi Android Debug Bridge (ADB): https://developer.android.com/tools/adb
- Dokumentasi Nearby Connections: https://developers.google.com/nearby/connections
- Terkait: [ADR-0001](0001-cross-platform.md), [ADR-0004](0004-nearby-connections.md), [ADR-0006](0006-ios-networking.md)
