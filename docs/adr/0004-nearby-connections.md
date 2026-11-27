# ADR-0004: Nearby Connections sebagai Transport POC Pertama

- **Status**: POC
- **Tanggal**: 2026-11-27

## Konteks

OSDA Radio membutuhkan jalur komunikasi offline untuk membuktikan bahwa dua perangkat dapat saling bertukar pesan suara dan teks tanpa internet. Dari pilihan transport Android yang tersedia, Nearby Connections menyediakan API relatif tinggi untuk discovery dan koneksi peer-ke-peer tanpa harus mengelola socket dan Wi-Fi Direct secara manual. Ini cocok untuk membuktikan alur dasar lebih cepat.

Batasan yang harus diingat:

- Nearby Connections adalah teknologi Google Play Services; ketersediaannya bergantung pada perangkat dan layanan yang terpasang.
- Status ADR ini sengaja **POC**, bukan Accepted permanen, karena kemampuan mesh, jangkauan, dan konsumsi daya belum terukur di perangkat nyata.
- OPPO A60 belum tersambung via ADB, dan toolchain Android belum terpasang, sehingga belum ada hasil pengujian perangkat.

## Keputusan

Kami menggunakan **Nearby Connections sebagai transport pertama untuk POC** OSDA Radio.

- Adapter Nearby Connections diimplementasikan sesuai kontrak [ADR-0003](0003-transport-abstraction.md).
- Adapter ini hanya dipakai untuk membuktikan discovery, koneksi, dan pertukaran pesan dasar antara perangkat Android.
- Kami **tidak** menjadikan Nearby Connections sebagai fondasi permanen OSDA; evaluasi Wi-Fi Direct/Wi-Fi Aware tetap berjalan ([ADR-0005](0005-android-native-networking.md)) dan dukungan iOS tetap direncanakan terpisah ([ADR-0006](0006-ios-networking.md)).
- Semua hasil dari POC ini harus dicatat sebagai observasi, bukan sebagai jaminan produksi.

## Alternatif yang Dipertimbangkan

1. **Wi-Fi Direct langsung** — kontrol lebih besar, tetapi kompleksitas konfigurasi dan izin lebih tinggi; cocok untuk research tahap kedua.
2. **Wi-Fi Aware** — menarik untuk jangkauan dan topologi, tetapi bergantung pada hardware dan dukungan Android yang belum diverifikasi pada OPPO A60.
3. **Bluetooth Classic/BLE** — berguna untuk fallback daya rendah, tapi bandwidth untuk audio perlu dibuktikan; belum masuk ADR tersendiri sehingga tidak ditambahkan.
4. **Socket TCP/UDP over Wi-Fi hotspot** — sederhana, tetapi mengharuskan pengelolaan jaringan ad-hoc dan bukan tujuan POC pertama.

## Konsekuensi

- Positif: alur POC dapat dibangun lebih cepat dengan API discovery dan koneksi yang sudah disediakan platform.
- Positif: keputusan POC memberi data nyata untuk membandingkan transport berikutnya.
- Negatif: ketergantungan pada layanan Google perlu dicatat sebagai risiko untuk perangkat tanpa Play Services.
- Negatif: status POC berarti tidak boleh dipakai sebagai dasar klaim "OSDA sudah mendukung mesh" atau klaim performa.
- Netral: perpindahan ke adapter lain seharusnya tidak mengubah protokol berkat [ADR-0003](0003-transport-abstraction.md).

## Catatan Implementasi

- Pasang dan konfigurasi toolchain Android serta sambungkan OPPO A60 via ADB sebelum menjalankan POC ([ADR-0002](0002-android-first.md)).
- Catat versi Google Play Services, versi Android, dan hasil discovery/koneksi secara faktual pada laporan POC.
- Uji dua jalur pengiriman yang berbeda (real-time dan reliable) sesuai [ADR-0008](0008-audio-pipeline.md), tanpa mengklaim hasil sebelum pengujian.
- Jika POC menunjukkan batasan yang mengubah arsitektur, buat ADR baru, bukan mengedit ADR ini.

## Referensi

- Dokumentasi Nearby Connections: https://developers.google.com/nearby/connections
- Nearby Connections Android API: https://developers.google.com/android/reference/com/google/android/gms/nearby/connection/Connections
- Terkait: [ADR-0002](0002-android-first.md), [ADR-0003](0003-transport-abstraction.md), [ADR-0005](0005-android-native-networking.md)
