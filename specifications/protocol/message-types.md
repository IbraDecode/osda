# OSP v1 — Jenis Pesan

> **Status: DRAFT.** Daftar tipe berikut adalah **skon desain**. Belum ada tipe yang dinyatakan teruji di perangkat. Sub-tipe berada di dalam `payload` envelope (lihat [`v1-envelope.md`](v1-envelope.md)).

## 1. Pohon kategori

```
OSP v1
├── DISCOVERY   — mencari dan mengenali perangkat nearby
│   ├── ANNOUNCE
│   ├── PEER_FOUND
│   └── PEER_EXPIRED
├── CONNECTION  — membuka/memutuskan tautan transport
│   ├── CONNECT_REQUEST
│   ├── CONNECT_ACCEPT
│   └── DISCONNECT
├── CHANNEL     — kanal logis OSDA Radio
│   ├── CHANNEL_CREATE
│   ├── CHANNEL_JOIN
│   └── CHANNEL_LEAVE
├── VOICE       — suara real-time (PTT)
│   ├── PTT_REQUEST
│   ├── VOICE_PACKET
│   └── PTT_RELEASE
├── MESSAGE     — pesan teks & status
│   ├── TEXT
   ├── ACK
│   └── DELIVERY_STATUS
├── FILE        — transfer potongan file
│   ├── FILE_OFFER
│   ├── FILE_CHUNK
│   └── FILE_COMPLETE
├── LOCATION    — lokasi sementara
│   ├── LOCATION_UPDATE
│   └── LOCATION_EXPIRE
└── MESH        — relay & routing
    ├── NODE_ANNOUNCE
    ├── ROUTE_UPDATE
    └── RELAY_PACKET
```

## 2. Daftar tipe dan perilaku pengiriman

Keterangan kolom **Pengiriman**:

- **Real-time** → mengutamakan latensi; paket terlambat dibuang, tidak diantre ulang.
- **Reliable** → harus sampai; di retry/diaganti sampai ACK atau kedaluwarsa.
- **Kontrol** → kecil, biasanya reliable, mengatur sesi/state.

| Kategori | Sub-tipe | Pengiriman | Fungsi ringkas |
|---|---|---|---|
| DISCOVERY | `ANNOUNCE` | Real-time (periodik) | Mengumumkan keberadaan perangkat + kapabilitas. |
| DISCOVERY | `PEER_FOUND` | Kontrol | Hasil penemuan diteruskan ke aplikasi/UI. |
| DISCOVERY | `PEER_EXPIRED` | Kontrol | Peer tidak terdengar lagi dalam jendela waktu (target 5–15 s). |
| CONNECTION | `CONNECT_REQUEST` | Reliable | Permintaan buka tautan + negosiasi kapabilitas. |
| CONNECTION | `CONNECT_ACCEPT` | Reliable | Persetujuan + versi/kapabilitas hasil negosiasi. |
| CONNECTION | `DISCONNECT` | Reliable | Penutupan tertib; memberitaha kanal terkait. |
| CHANNEL | `CHANNEL_CREATE` | Reliable | Membuat kanal logis baru. |
| CHANNEL | `CHANNEL_JOIN` | Reliable | Bergabung ke kanal; memberi tahu anggota. |
| CHANNEL | `CHANNEL_LEAVE` | Reliable | Keluar kanal; melepaskan floor control bila sedang bicara. |
| VOICE | `PTT_REQUEST` | Real-time (prioritas) | Meminta giliran bicara (floor control). |
| VOICE | `VOICE_PACKET` | Real-time | Frame Opus; urutan dijaga, yang terlambat dibuang. |
| VOICE | `PTT_RELEASE` | Real-time (prioritas) | Melepas giliran bicara. |
| MESSAGE | `TEXT` | Reliable | Pesan teks pendek (target ≤ 4 KiB). |
| MESSAGE | `ACK` | Reliable | Konfirmasi penerimaan `message_id`. |
| MESSAGE | `DELIVERY_STATUS` | Reliable | Status: `SENT`, `DELIVERED`, `FAILED`, `EXPIRED`. |
| FILE | `FILE_OFFER` | Reliable | Mengumumkan file (nama, ukuran, hash, chunk count). |
| FILE | `FILE_CHUNK` | Reliable | Potongan data + nomor chunk. |
| FILE | `FILE_COMPLETE` | Reliable | Semua chunk diterima & hash cocok. |
| LOCATION | `LOCATION_UPDATE` | Reliable, laju rendah | Koordinat + waktu; tidak membanjiri jalur. |
| LOCATION | `LOCATION_EXPIRE` | Kontrol | Menandai lokasi usang. |
| MESH | `NODE_ANNOUNCE` | Real-time/periodik | Node relay mengumumkan dirinya & tetangga. |
| MESH | `ROUTE_UPDATE` | Reliable | Informasi rute/biaya yang diperbarui. |
| MESH | `RELAY_PACKET` | Tergantung isi | Pembungkus pesan lain untuk diteruskan; payload tetap terenkripsi. |

## 3. Perilaku per kategori

### 3.1 DISCOVERY

- `ANNOUNCE` dikirim periodik (target awal: tiap 2–5 s; **perlu validasi** terhadap konsumsi baterai).
- `PEER_FOUND` dibangkitkan lokal dari `ANNOUNCE` yang belum dikenal.
- `PEER_EXPIRED` dibangkitkan bila tidak ada `ANNOUNCE` dalam jendela kedaluwarsa.
- Discovery **tidak menjanjikan** perangkat ditemukan saat layar mati/background (lihat `../compatibility/README.md`).

### 3.2 CONNECTION

- `CONNECT_REQUEST`/`CONNECT_ACCEPT` membawa kapabilitas dan versi yang didukung.
- `DISCONNECT` menutup tautan transportaktif dan membersihkan state kanal.

### 3.3 CHANNEL

- Kanal adalah konsep **logis** OSDA Radio, terpisah dari koneksi transport fisik.
- satu perangkat dapat bergabung ke beberapa kanal (target; perlu diuji).
- `channel_id` menjadi kunci urutan dan floor control.

### 3.4 VOICE — jalur real-time

- `PTT_REQUEST` → penerima mengevaluasi floor control: **satu pembicara per kanal**.
- `VOICE_PACKET` dikirim berurutan memakai `sequence_number`; paket terlambat dibuang, bukan menunggu.
- `PTT_RELEASE` mengakhiri giliran; bila tidak sampai, penerima memakai timeout (target 1–2 s).
- Audio live **tidak boleh** masuk antrean teks/reliable; lihat [`../audio/README.md`](../audio/README.md).

### 3.5 MESSAGE — jalur reliable

- `TEXT` wajib di-ACK. `ACK` memakai `message_id` pesan asli.
- `DELIVERY_STATUS` dilaporkan ke UI setelah ACK/timeout.
- Pengirim menyimpan pesan sampai ACK atau kedaluwarsa (target 30–60 s).

### 3.6 FILE — jalur reliable

- `FILE_OFFER` memuat `file_id`, `name`, `size`, `chunk_count`, `hash` (target: SHA-256; endapan keputusan ada di modul keamanan).
- `FILE_CHUNK` memuat `file_id`, `chunk_index`, `data`.
- `FILE_COMPLETE` hanya dikirim setelah verifikasi hash; bila gagal, minta chunk ulang.

### 3.7 LOCATION

- Laju update sengaja rendah agar tidak mengganggu VOICE (target: 1 update/5–10 s saat aktif; **perlu validasi**).
- Lokasi bersifat sensitif → wajib mengikuti kebijakan E2EE.

### 3.8 MESH

- `RELAY_PACKET` membungkus envelope lain; relay mengurangi `hop_limit` dan **tidak membuka payload terenkripsi**.
- `ROUTE_UPDATE` masih bersifat riset; lihat [`../../research/alternatives/README.md`](../../research/alternatives/README.md).
- Cluster Nearby Connections **mirip mesh** tetapi **bukan routing otomatis**; lihat [`../../research/connectivity/README.md`](../../research/connectivity/README.md).

## 4. Aturan lintas tipe

| Aturan | Penjelasan |
|---|---|
| Prioritas | `PTT_REQUEST`/`PTT_RELEASE`/`VOICE_PACKET` > `ACK` > `CONTROL` > `TEXT`/`FILE`. |
| Identitas | `sender_id` selalu perangkat asli, bukan relay. |
| Duplikasi | `message_id` + `sender_id` dipakai untuk menolak duplikat. |
| Enkripsi | Semua payload aplikasi (VOICE/MESSAGE/FILE/LOCATION) dienkripsi end-to-end; metadata minim. |
| Observability | Setiap perubahan status dicatat untuk diagnostik (tanpa menyimpan isi payload). |

## 5. Sumber resmi

- Nearby Connections: <https://developers.google.com/nearby/connections>
- Android (pembatasan foreground service, Wi-Fi Aware/Direct): <https://developer.android.com>
- Opus: <https://opus-codec.org>
- RFC 9420 (MLS): <https://www.rfc-editor.org/rfc/rfc9420>
