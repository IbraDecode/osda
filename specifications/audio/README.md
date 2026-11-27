# OSDA Audio — Pipeline Suara Real-Time

> **Status: DRAFT.** Parameter di bawah adalah **target awal/skon**, bukan hasil pengukuran. Belum ada pipeline audio yang diuji di OPPO A60 (belum tersambung ADB) maupun di iOS (perangkat belum tersedia).

## 1. Tujuan

OSDA Radio memakai suara **push-to-talk (PTT)** sebagai jalur utama. Pipeline harus mengutamakan **latensi rendah** di atas kelengkapan data: paket yang terlambat lebih baik dibuang daripada menahan antrean.

Visi: *"Stay Connected. Without Internet."* — pipeline ini berjalan di atas transport apa pun lewat [`../transport/README.md`](../transport/README.md), dan pesan dibungkus envelope [`../protocol/v1-envelope.md`](../protocol/v1-envelope.md).

## 2. Pipeline

```
Mikrofon
  → capture (frame 20 ms, mono)
  → Opus encode
  → envelope OSP v1 (VOICE_PACKET)
  → transport (Nearby / Wi-Fi Direct / Aware / BLE / Apple)
  → terima + urutkan sequence_number
  → adaptive jitter buffer
  → Opus decode (+ packet loss concealment)
  → playback low-latency
```

### 2.1 Tahap dan aturan

| Tahap | Aturan (target) |
|---|---|
| Capture | Mono, 16–24 kHz, frame 20 ms. Izin mikrofon dicek dulu di Android 14+ dan iOS. |
| Encode | Opus, mode low-latency, bitrate awal 24–32 kbps (PERLU VALIDASI). |
| Envelope | `type = VOICE`, `channel_id`, `sequence_number`, `timestamp`, `hop_limit`. |
| Transport | Satu frame = satu paket bila memungkinkan; batas MTU hasil negosiasi. |
| Ordering | `sequence_number` dipakai untuk menyusun ulang; paket duplikat dibuang. |
| Jitter buffer | **Adaptive**: menyesuaikan ukuran buffer terhadap jaringan, target awal 20–60 ms. |
| Decode | Opus decode; gunakan PLC bawaan untuk paket hilang. |
| Playback | Low-latency output; hindari buffer sistem besar. |
| floor control | **Satu pembicara per kanal** — lihat §5. |

> **Catatan koreksi:** istilah yang dipakai adalah **floor control** (kontrol giliran bicara). Tidak ada istilah lain yang dipakai dalam dokumen ini.

## 3. Parameter awal — **TARGET, PERLU VALIDASI**

| Parameter | Target awal | Catatan |
|---|---|---|
| Codec | Opus | <https://opus-codec.org> |
| Kanal audio | Mono | Hemat bandwidth untuk PTT. |
| Sample rate | 16–24 kHz | 16 kHz untuk suara; 24 kHz bila bandwidth mengizinkan. |
| Frame duration | 20 ms | Keseimbangan latensi vs overhead. |
| Bitrate | 24–32 kbps | Perlu diuji pada koneksi padat. |
| Packetization | Packet-based, 1 frame/paket | Jangan menunggu mengumpulkan beberapa frame. |
| Jitter buffer | Adaptive, 20–60 ms (target) | Bukan buffer tetap. |
| Playback | Low-latency | Hindari antrean panjang. |
| Duplex | Half-duplex (PTT) | Satu pembicara aktif per kanal. |
| PTT latensi (end-to-end) | < 500 ms pada koneksi lokal sehat | **TARGET, bukan jaminan**; lihat benchmark. |
| Maksimal paket VOICE | ≤ MTU hasil negosiasi (target ~1200 byte) | Perlu validasi per adapter. |

Semua angka di atas **belum terukur**; prosedur pengukuran ada di [`../../research/benchmarks/README.md`](../../research/benchmarks/README.md).

## 4. Adaptive jitter buffer

1. Ukur variasi kedatangan (`inter-arrival jitter`) dari `sequence_number` + `timestamp`.
2. Perbesar buffer saat jitter naik; perkecil perlahan saat jaringan stabil.
3. Batas atas mengikuti target latensi PTT (≤ 500 ms end-to-end); bila terlampaui, **turunkan kualitas** (bitrate/frame) daripada menambah buffer.
4. Paket yang tiba setelah jendela buffer ditutup → dibuang (tidak masuk antrean reliable).
5. Jangan pernah mem-blok playback menunggu paket yang hilang: pakai PLC.

## 5. Sequence ordering, PLC, dan floor control

### 5.1 Sequence ordering

- Setiap `VOICE_PACKET` memakai `sequence_number` yang naik per `(sender_id, channel_id)`.
- Penerima menjaga jendela urutan kecil; paket di luar jendela dibuang.
- Duplikat (`message_id` sama) diabaikan.
- Celah urutan menandakan packet loss → PLC mengisi, lalu log diagnostik.

### 5.2 Packet loss concealment (PLC)

- Gunakan mekanisme PLC bawaan Opus (<https://opus-codec.org>).
- Tidak mengarang hasil: tingkat keberhasilan PLC **belum diuji**; akan diukur dalam benchmark `jitter/packet loss`.
- Bila kehilangan berkepanjangan, UI menandai kualitas buruk, bukan mengklaim suara terdengar sempurna.

### 5.3 floor control

- `PTT_REQUEST` memberi giliran bicara; penerima hanya menerima `VOICE_PACKET` dari pemegang giliran.
- **Satu pembicara per kanal** — aturan ini tidak bisa dimatikan oleh pengguna.
- `PTT_RELEASE` mengembalikan status kanal ke idle. Bila tidak tiba, pakai timeout target 1–2 s.
- Konflik dua `PTT_REQUEST` bersamaan: menang yang `timestamp` lebih awal; yang lain ditolak dengan alasan `BUSY`.
- `CHANNEL_LEAVE` wajib melepas floor control.

### 5.4 Audio live tidak memakai antrean teks

- `VOICE_PACKET` **dilarang** masuk ke jalur reliable/antrean `TEXT` atau `FILE`.
- Tidak ada retry untuk frame yang terlambat; retry milik pesan/file (`MESSAGE`, `FILE`).
- Prioritas transport: `PTT_REQUEST`/`PTT_RELEASE`/`VOICE_PACKET` > `ACK` > kontrol > teks/file.

## 6. Batasan platform

- **Android 12+**: pembatasan foreground service dari background; PTT terus-menerus di background **tidak dijanjikan**. Lihat <https://developer.android.com>.
- **Android 14+**: izin mikrofon runtime wajib dicek sebelum capture.
- **iOS**: kebijakan background lebih ketat; desain belum tervalidasi. Lihat <https://developer.apple.com>.

## 7. Status jujur

Belum ada angka yang terukur. Semua nilai adalah target. Tidak ada klaim "PTT < 500 ms sudah tercapai"; klaim tersebut hanya akan dibuat setelah benchmark nyata.
