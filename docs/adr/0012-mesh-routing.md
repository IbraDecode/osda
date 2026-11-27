# ADR-0012: Routing Engine Terpisah dari Transport

- **Status**: Research
- **Tanggal**: 2026-11-27

## Konteks

OSDA adalah platform komunikasi offline lintas perangkat, sehingga pesan mungkin harus melewati perangkat perantara. Namun kami belum membuktikan bahwa jaringan multi-hop bekerja andal pada perangkat nyata: Nearby Connections baru sebatas POC ([ADR-0004](0004-nearby-connections.md)), dan kemampuan Wi-Fi Direct/Wi-Fi Aware masih dievaluasi ([ADR-0005](0005-android-native-networking.md)). Menjanjikan "always-on mesh" tanpa bukti tidak diperbolehkan.

Perlu juga dibedakan dua kebutuhan:

- **Live Engine** — untuk suara langsung, di mana keterlambatan lebih merugikan daripada paket yang hilang.
- **Delivery Engine** — untuk pesan teks/data, di mana pesan harus sampai dan tidak duplikat.

## Keputusan

Kami menetapkan arah berikut, dengan status **Research**:

- **Routing engine dibuat terpisah dari transport** dan berkomunikasi hanya melalui kontrak [ADR-0003](0003-transport-abstraction.md).
- Dua mode logis dibedakan:
  - **Live Engine** untuk jalur real-time; paket terlambat boleh dibuang, relay suara dilakukan secara **terkontrol** dan hanya bila ada bukti bahwa jalur tersebut membantu.
  - **Delivery Engine** untuk jalur reliable; mencakup penyimpanan pesan lokal ([ADR-0011](0011-local-storage.md)) dan status pengiriman.
- Untuk teks, strategi awal yang dievaluasi adalah **controlled flooding dengan deduplikasi dan TTL** (hop count atau masa berlaku) agar pesan tidak berputar tanpa batas.
- Untuk suara, strategi awal yang dievaluasi adalah **relay terkontrol**, bukan flooding penuh.
- Semua parameter (TTL, jumlah relay, kriteria penerusan) harus berasal dari pengujian; belum ada nilai final.
- Routing tidak boleh mengasumsikan topologi mesh permanen atau ketersediaan perangkat perantara.

## Alternatif yang Dipertimbangkan

1. **Flooding penuh untuk semua pesan** — sederhana, tetapi berisiko duplikasi dan boros daya; belum diuji.
2. **Routing table statis** — tidak cocok untuk perangkat yang datang dan pergi.
3. **Routing disatukan dengan adapter transport** — mengunci logika ke vendor dan menyulitkan evaluasi Wi-Fi Aware atau iOS ([ADR-0006](0006-ios-networking.md)).
4. **Mengandalkan server pusat untuk meneruskan pesan** — bertentangan dengan kebijakan backend opsional ([ADR-0014](0014-backend-policy.md)).

## Konsekuensi

- Positif: protokol dapat dievaluasi dengan adapter transport tiruan sebelum perangkat tersedia.
- Positif: perbedaan perlakuan suara dan teks menjadi jelas sejak awal.
- Negatif: kompleksitas desain tinggi; status Research berarti belum ada jaminan multi-hop berfungsi.
- Negatif: memerlukan pengujian bertahap: dua perangkat dulu, baru tiga atau lebih.
- Risiko: klaim "mesh" di luar ADR ini tidak memiliki dasar bukti sampai pengujian dilakukan.

## Catatan Implementasi

- Mulai dengan skenario dua perangkat pada OPPO A60 dan perangkat Android lain yang tersedia; catat hasil secara faktual ([ADR-0002](0002-android-first.md)).
- Simpan identitas pesan untuk deduplikasi; gunakan batas TTL yang dapat dikonfigurasi, bukan angka yang dikarang.
- Uji jalur real-time dan reliable secara terpisah sesuai [ADR-0008](0008-audio-pipeline.md).
- Jika hasil research mengubah arsitektur, naikkan status melalui ADR baru dengan bukti pengujian.

## Referensi

- Dokumentasi Nearby Connections (batasan dan kapabilitas transport): https://developers.google.com/nearby/connections
- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0004](0004-nearby-connections.md), [ADR-0008](0008-audio-pipeline.md), [ADR-0011](0011-local-storage.md)
