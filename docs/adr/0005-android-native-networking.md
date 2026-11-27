# ADR-0005: Evaluasi Wi-Fi Direct dan Wi-Fi Aware di Android

- **Status**: Research
- **Tanggal**: 2026-11-27

## Konteks

Nearby Connections dipilih sebagai transport POC pertama ([ADR-0004](0004-nearby-connections.md)), tetapi OSDA tidak boleh bergantung pada satu teknologi. Android menyediakan Wi-Fi Direct untuk koneksi peer-ke-peer dan Wi-Fi Aware (Neighbor Awareness Networking) untuk penemuan dan koneksi langsung tanpa access point. Keduanya berpotensi memberi kontrol lebih besar atas topologi dan jangkauan.

Ketidakpastian yang mendasari status Research:

- dukungan Wi-Fi Aware bergantung pada hardware, driver, dan versi Android perangkat;
- OPPO A60 belum tersambung via ADB, sehingga belum ada bukti kemampuan radio perangkat tersebut;
- izin, perilaku latar belakang (background), dan konsumsi daya belum diukur;
- toolchain Android belum terpasang di mesin AlmaLinux 9.7 ini.

## Keputusan

Kami melakukan **evaluasi berbasis capability detection** terhadap Wi-Fi Direct dan Wi-Fi Aware sebelum memutuskan penggunaannya.

- Implementasikan pemeriksaan kemampuan perangkat (fitur sistem, izin, dan dukungan Wi-Fi Aware) pada lapisan adapter, bukan asumsi statis.
- Hasil deteksi dipetakan ke kapabilitas transport dalam kontrak [ADR-0003](0003-transport-abstraction.md).
- Wi-Fi Direct dan Wi-Fi Aware **belum** menjadi transport produksi; keduanya tetap berstatus Research sampai ada bukti pengujian pada perangkat nyata.
- Eksperimen dilakukan dengan adapter terpisah agar tidak mengganggu POC Nearby Connections.
- Jika hasil deteksi menunjukkan dukungan tidak tersedia, adapter harus gagal dengan jelas dan protokol dapat memilih transport lain.

## Alternatif yang Dipertimbangkan

1. **Menggunakan Wi-Fi Direct sebagai pengganti Nearby Connections sejak awal** — ditolak karena kompleksitas izin dan konfigurasi lebih tinggi untuk POC.
2. **Mengasumsikan Wi-Fi Aware tersedia di semua perangkat Android modern** — ditolak karena bergantung hardware dan belum diverifikasi pada OPPO A60.
3. **Bluetooth sebagai jalur utama** — belum memiliki ADR sendiri; tidak ditambahkan tanpa keputusan terpisah.
4. **Hotspot Wi-Fi manual oleh pengguna** — berguna sebagai skenario uji, tetapi bukan pengganti API sistem yang terdeteksi otomatis.

## Konsekuensi

- Positif: keputusan bersifat adaptif terhadap perangkat tanpa klaim kompatibilitas berlebihan.
- Positif: data capability detection menjadi dasar perbandingan objektif antar transport.
- Negatif: menambah kode eksperimen dan kebutuhan pencatatan hasil deteksi.
- Negatif: hasil pada OPPO A60 belum bisa digeneralisasi ke perangkat lain.
- Risiko: izin lokasi dan pembatasan latar belakang Android dapat mengubah perilaku; ini harus diuji, bukan dijanjikan.

## Catatan Implementasi

- Rencanakan urutan: siapkan toolchain → sambungkan OPPO A60 → jalankan deteksi kemampuan → catat hasil → baru uji koneksi.
- Jangan menulis "always-on mesh" atau janji operasi latar belakang tanpa bukti pengujian.
- Simpan hasil deteksi sebagai data, bukan sebagai hardcoded flag per merk perangkat.
- Perubahan status dari Research ke Accepted memerlukan ADR baru dengan bukti pengujian ([README](README.md)).

## Referensi

- Dokumentasi Wi-Fi Direct (P2P) Android: https://developer.android.com/guide/topics/connectivity/wifip2p
- Dokumentasi Wi-Fi Aware: https://developer.android.com/guide/topics/connectivity/wifi-aware
- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0004](0004-nearby-connections.md), [ADR-0012](0012-mesh-routing.md)
