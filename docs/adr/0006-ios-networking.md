# ADR-0006: Jaringan iOS dengan Swift dan Network Framework

- **Status**: Future
- **Tanggal**: 2026-11-27

## Konteks

OSDA adalah platform lintas perangkat, sehingga dukungan iOS masuk dalam arah produk. Namun pada saat penulisan ADR ini, iPhone **belum tersedia**, macOS/Xcode tidak ada di lingkungan kerja, dan mesin yang dipakai adalah AlmaLinux 9.7 x86_64. Kode Swift untuk iOS **tidak dapat dibangun atau diuji di Linux**. Karena itu, iOS tidak bisa dinyatakan kompatibel sekarang ([ADR-0002](0002-android-first.md)).

Apple Network Framework menyediakan API modern untuk konektivitas peer-ke-peer (misalnya melalui NWConnection dan NWListener), sementara MultipeerConnectivity menjadi alternatif untuk penemuan perangkat nearby. Keduanya perlu dievaluasi di perangkat dan Xcode sebelum diputuskan.

## Keputusan

Kami menetapkan **Swift + Apple Network Framework sebagai arah rencana** untuk implementasi jaringan iOS OSDA.

- Implementasi iOS akan dibuat sebagai adapter yang memenuhi kontrak [ADR-0003](0003-transport-abstraction.md), bukan sebagai cabang protokol terpisah.
- Network Framework menjadi titik awal evaluasi; MultipeerConnectivity tetap menjadi alternatif yang perlu dibandingkan.
- Status **Future**: belum ada kode iOS yang dibangun, diuji, atau dinyatakan kompatibel pada ADR ini.
- Prasyarat minimum sebelum status diubah: tersedia macOS dengan Xcode, perangkat iPhone fisik, dan hasil pengujian yang dicatat.
- Protokol, serialisasi, dan kriptografi tetap mengikuti ADR terkait yang berlaku, agar perilaku konsisten dengan Android.

## Alternatif yang Dipertimbangkan

1. **MultipeerConnectivity sebagai API utama** — lebih mudah untuk penemuan nearby, tetapi perlu dibandingkan dengan Network Framework dari sisi kontrol koneksi dan kapabilitas.
2. **Socket lintas platform (misalnya UDP/TCP)** — lebih portabel, tetapi kehilangan integrasi penemuan perangkat dan manajemen izin dari API Apple.
3. **Flutter plugin lintas platform yang menyamarkan iOS** — tetap memerlukan kode native iOS; tidak menghilangkan kebutuhan Xcode.
4. **Menunda iOS tanpa rencana** — ditolak karena OSDA adalah platform lintas perangkat; perlu arah yang jelas meski belum dieksekusi.

## Konsekuensi

- Positif: arah iOS jelas tanpa klaim kompatibilitas yang tidak berdasar.
- Positif: adapter iOS tidak akan memaksa perubahan protokol jika kontrak transport dijaga.
- Negatif: belum dapat diverifikasi di lingkungan saat ini; risiko perubahan API Apple tetap ada.
- Negatif: diperlukan investasi perangkat dan lingkungan build sebelum status dapat dinaikkan.

## Catatan Implementasi

- Jangan menambah dependensi iOS atau plugin Flutter baru tanpa ADR atau catatan keputusan tersendiri.
- Saat Xcode tersedia, evaluasi juga perilaku latar belakang dan izin lokal; jangan menjanjikan operasi background sebelum diuji.
- Uji interoperabilitas dengan adapter Android menggunakan kontrak transport yang sama.
- Perubahan status Future menjadi POC/Accepted wajib melalui ADR baru dengan bukti hasil.

## Referensi

- Apple Network Framework: https://developer.apple.com/documentation/network
- Apple MultipeerConnectivity: https://developer.apple.com/documentation/multipeerconnectivity
- Terkait: [ADR-0001](0001-cross-platform.md), [ADR-0002](0002-android-first.md), [ADR-0003](0003-transport-abstraction.md)
