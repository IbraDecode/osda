# Riset Alternatif Topologi — Live Engine vs Delivery Engine

> **Status: RISET / KEPUTUSAN AWAL.** Belum ada topologi yang diuji di perangkat. Semua angka adalah target atau sifat kualitatif, bukan hasil pengukuran.

## 1. Pertanyaan

OSDA Radio butuh dua perilaku yang berbeda:

- **Suara langsung (real-time)** — mementingkan latensi, boleh kehilangan paket.
- **Pesan/file (reliable)** — mementingkan sampai, boleh menunggu.

Satu topologi saja sulit memenuhi keduanya. Karena itu tim mengambil **keputusan dua engine**: **Live Engine** dan **Delivery Engine**, di atas satu envelope OSP v1.

## 2. Perbandingan topologi

| Topologi | Kelebihan | Kekurangan | Cocok untuk |
|---|---|---|---|
| **Direct P2P** | Latensi rendah, sederhana, tidak bergantung pusat | Jangkauan terbatas, satu tautan per pasangan | Live Engine (PTT lokal) |
| **Star** | Grup kecil mudah dikelola | Pusat = titik tunggal kegagalan; semua lewat pusat | Grup kecil, kontrol kanal |
| **Cluster** (Nearby) | Mirip mesh, ada jalur relay | **Bukan routing otomatis**; bandwidth lebih rendah; perilaku belum diuji | Eksperimen relay |
| **Store-and-forward** | Tahan putusnya jaringan; pesan menunggu sampai peer kembali | Bukan real-time; butuh penyimpanan & kebijakan usia | Delivery Engine |
| **Routed mesh** | Jangkauan lebih jauh lewat multi-hop | Kompleks; membutuhkan routing, `hop_limit`, manajemen kunci grup; belum terbukti | Riset lanjutan |

Sumber topologi Nearby: <https://developers.google.com/nearby/connections>. Wi-Fi Aware/Direct: <https://developer.android.com>, <https://source.android.com/docs/core/connect/wifi-aware>. Apple: <https://developer.apple.com>.

## 3. Keputusan dua engine

### 3.1 Live Engine

| Aspek | Keputusan (target) |
|---|---|
| Topologi utama | Direct P2P |
| Isi | `PTT_REQUEST`, `VOICE_PACKET`, `PTT_RELEASE` |
| Codec | Opus, mono, 16–24 kHz, frame 20 ms |
| Jalur | Adaptive jitter buffer, PLC, floor control |
| Prioritas | Tertinggi di transport |
| Kehilangan paket | Dibuang, tidak di-retry |
| Target latensi | < 500 ms pada koneksi lokal sehat (**target, bukan jaminan**) |

Live Engine **tidak** menjanjikan background always-on karena Android 12+/14+ dan iOS membatasi layanan latar belakang.

### 3.2 Delivery Engine

| Aspek | Keputusan (target) |
|---|---|
| Topologi | Bergantung ketersediaan: Direct → Star → Cluster/relay → store-and-forward |
| Isi | `TEXT`, `ACK`, `DELIVERY_STATUS`, `FILE_*`, `LOCATION_*` |
| Jaminan | Reliable: retry sampai ACK/expired |
| Penyimpanan | SQLite untuk antrean (rencana) |
| Kedaluwarsa | 30–60 s default (target, perlu validasi) |
| Integritas | Hash file + `message_id` untuk duplikat |

### 3.3 Hubungan keduanya

- Berbagi **envelope yang sama** (OSP v1) dan **transport abstraction** yang sama.
- Berbagi mekanisme identitas & E2EE.
- Berbeda pada kebijakan antrian dan prioritas: Live Engine **tidak pernah** memakai antrean teks.
- Relay (MESH) melayani Delivery Engine lebih dulu; untuk Live Engine, relay baru dipertimbangkan setelah benchmark multi-hop.

## 4. Mengapa tidak langsung memilih routed mesh

- Nearby Cluster bukan routing otomatis; butuh logika `ROUTE_UPDATE` dan `RELAY_PACKET` sendiri.
- Multi-hop menambah latensi dan kompleksitas kunci grup.
- Belum ada pengukuran pada OPPO A60 (belum tersambung ADB).
- Risiko ini tercatat di [`feasibility/README.md`](../feasibility/README.md).

## 5. Peta keputusan (rencana)

```
PTT / suara langsung  ──► Live Engine  ──► Direct P2P (prioritas tertinggi)
Teks / file / lokasi  ──► Delivery Engine ──► reliable + store-and-forward
Relay / multi-hop     ──►eksperimen Cluster + ROUTE_UPDATE (belum terbukti)
```

## 6. Status jujur

Keputusan dua engine adalah **desain awal**, bukan hasil uji. Belum ada benchmark yang membandingkan Direct/Star/Cluster/store-and-forward di perangkat nyata. Rencana pengukuran ada di [`benchmarks/README.md`](../benchmarks/README.md).

## 7. Sumber resmi

- <https://developers.google.com/nearby/connections>
- <https://developer.android.com>
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developer.apple.com>
- <https://opus-codec.org>
