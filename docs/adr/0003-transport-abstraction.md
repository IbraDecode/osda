# ADR-0003: Abstraksi Transport OSDA

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA harus tetap berfungsi tanpa internet dan tidak boleh terikat pada satu teknologi transport. POC pertama menggunakan Nearby Connections ([ADR-0004](0004-nearby-connections.md)), sementara Wi-Fi Direct/Wi-Fi Aware ([ADR-0005](0005-android-native-networking.md)) dan Network Framework ([ADR-0006](0006-ios-networking.md)) masih dalam tahap evaluasi atau rencana. Jika protokol, audio, dan routing ditulis langsung terhadap API satu vendor, penggantian transport akan memaksa penulisan ulang seluruh aplikasi.

Kebutuhan yang harus dipenuhi abstraksi:

- protokol tidak bergantung pada vendor atau API sistem operasi tertentu;
- adapter transport dapat ditambahkan atau diganti tanpa mengubah lapisan protokol;
- perbedaan karakteristik transport (real-time vs reliable, ukuran payload, koneksi langsung vs broadcast) dapat dinyatakan secara eksplisit;
- implementasi dapat diganti untuk keperluan pengujian (mock transport).

## Keputusan

Kami mendefinisikan **antarmuka transport OSDA** sebagai kontrak antara protokol dan media pengiriman.

- Lapisan protokol hanya berbicara melalui antarmuka transport, bukan langsung ke Nearby Connections, Wi-Fi Direct, socket, atau API iOS.
- Setiap teknologi diimplementasikan sebagai **adapter** yang memenuhi antarmuka tersebut (misalnya adapter Nearby Connections untuk POC).
- Kontrak sekurang-kurangnya mencakup: identifikasi peer, pengiriman pesan, penerimaan pesan, pendaftaran/(un)register listener, status koneksi, dan penutupan sumber daya.
- Kontrak harus mengekspos **kapabilitas** (misalnya dukungan pengiriman real-time dan reliable, batas ukuran payload, estimasi latensi jika terukur) agar routing dan audio dapat memilih jalur yang sesuai ([ADR-0008](0008-audio-pipeline.md), [ADR-0012](0012-mesh-routing.md)).
- Detail vendor boleh berada di dalam adapter, tetapi tidak boleh bocor ke lapisan protokol.
- Pengujian protokol boleh memakai adapter tiruan (mock) yang deterministik.

## Alternatif yang Dipertimbangkan

1. **Memanggil API transport langsung dari protokol** — lebih cepat untuk POC tunggal, tetapi mengunci arsitektur ke Nearby Connections dan menyulitkan evaluasi Wi-Fi Aware atau iOS.
2. **Abstraksi di level socket generik saja** — terlalu rendah; tidak menangkap perbedaan kapabilitas antar transport modern Android/iOS.
3. **Plugin system yang sepenuhnya dinamis** — terlalu kompleks untuk POC; menambah teknologi baru tanpa bukti kebutuhan.
4. **Abstraksi transport + routing digabung** — ditolak karena routing adalah perhatian tersendiri ([ADR-0012](0012-mesh-routing.md)).

## Konsekuensi

- Positif: protokol tetap vendor-agnostic; eksperimen transport baru tidak merusak lapisan atas.
- Positif: pengujian dapat dilakukan dengan adapter tiruan sebelum perangkat fisik tersedia.
- Negatif: dibutuhkan disiplin menjaga ketatnya kontrak; godaan untuk memanggil API vendor langsung dari UI harus dihindari.
- Negatif: desain antarmuka perlu review ulang saat kapabilitas baru ditemukan; perubahan kontrak harus dicatat sebagai ADR baru jika bersifat signifikan.

## Catatan Implementasi

- Tentukan kontrak dalam bahasa yang dapat dipakai bersama oleh modul Dart dan native; dokumentasikan pemetaannya di kode.
- Hindari asumsi "semua transport mendukung mode yang sama"; nyatakan kapabilitas secara eksplisit.
- Jangan mengklaim adapter mana pun sudah tervalidasi sebelum pengujian pada OPPO A60 dilakukan ([ADR-0002](0002-android-first.md)).
- Menambah adapter baru wajib melalui ADR baru sesuai aturan di [README](README.md).

## Referensi

- Pola abstraksi antarmuka umum: https://en.wikipedia.org/wiki/Interface_(computing)
- Terkait: [ADR-0004](0004-nearby-connections.md), [ADR-0005](0005-android-native-networking.md), [ADR-0006](0006-ios-networking.md), [ADR-0012](0012-mesh-routing.md)
