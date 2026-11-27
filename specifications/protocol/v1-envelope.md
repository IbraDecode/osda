# OSP v1 — Envelope Pesan (Konseptual)

> **Status: DRAFT.** Struktur di bawah adalah **usulan desain**. Blok protobuf dipakai sebagai *bahasa spesifikasi konseptual*, bukan bukti bahwa implementasi protobuf sudah terpasang atau teruji. Semua angka adalah **target/skon** dan **perlu validasi**.

## 1. Prinsip

Envelope adalah "amplop" tetap yang membungkus semua pesan OSP v1. Aplikasi hanya mengisi `payload` sesuai `type`; transport hanya meneruskan byte envelope; keamanan dibaca dari `security_metadata`.

Aturan utama:

1. Envelope **tidak boleh** berisi field spesifik vendor (misalnya nama endpoint Nearby atau identitas Apple).
2. Field wajib selalu ada; field opsional boleh kosong sesuai aturan tiap tipe pesan.
3. Envelope dapat dikirim ulang oleh node perantara (relay) tanpa mengubah isi payload yang terenkripsi.

## 2. Blok skema konseptual

```protobuf
syntax = "proto3";

package osda.protocol.v1;

// Jenis pesan didefinisikan lebih lanjut di message-types.md.
enum MessageType {
  MESSAGE_TYPE_UNSPECIFIED = 0;
  DISCOVERY = 1;
  CONNECTION = 2;
  CHANNEL = 3;
  VOICE = 4;
  MESSAGE = 5;
  FILE = 6;
  LOCATION = 7;
  MESH = 8;
}

message SecurityMetadata {
  // Identitas pengirim yang sudah diverifikasi (bukan sekadar alamat transport).
  string signer_device_id = 1;
  // Versi skema kunci yang dipakai; dipakai saat rotasi kunci.
  uint32 key_version = 2;
  // Tanda tangan/autentikator atas envelope+payload. Format akhir ditentukan
  // oleh modul keamanan (lihat ../security/README.md).
  bytes authenticity_tag = 3;
  // Penanda apakah payload dienkripsi secara end-to-end.
  bool payload_encrypted = 4;
}

message Envelope {
  // --- Identitas & versi ---
  uint32 protocol_version = 1;   // mis. 1 untuk OSP v1 (TARGET).
  string message_id = 2;         // ID unik pesan, target: UUID 16 byte (PERLU VALIDASI).
  string sender_id = 3;          // ID perangkat pengirim asli.
  string destination_id = 4;     // ID tujuan; kosong = broadcast/grup.

  // --- Routing & kanal ---
  string channel_id = 5;         // Kanal logis OSDA Radio; kosong untuk DISCOVERY/CONNECTION.
  MessageType type = 6;          // Kategori utama pesan.
  uint64 sequence_number = 7;    // Nomor urut per (sender_id, channel_id, type).
  int64 timestamp = 8;           // UTC epoch milidetik saat pembuatan (TARGET).
  uint32 hop_limit = 9;          // Sisa hop relay; 0 = jangan diteruskan (TARGET).

  // --- Isi ---
  bytes payload = 10;            // Isi spesifik tipe pesan (terenkripsi bila E2EE).

  // --- Keamanan ---
  SecurityMetadata security_metadata = 11;
}
```

## 3. Penjelasan field

| Field | Tipe | Wajib? | Arti & aturan |
|---|---|---|---|
| `protocol_version` | `uint32` | Ya | Versi skema envelope. Penerima menolak pesan dengan versi yang tidak didukung **kecuali** masuk rentang kompatibilitas (lihat §5.1). Target awal: `1`. |
| `message_id` | `string` | Ya | Idempotensi. Penerima menyimpan recent IDs untuk menolak duplikat (lihat §5.5). Target: UUID 16 byte; **perlu validasi** terhadap ukuran paket. |
| `sender_id` | `string` | Ya | Perangkat **asli** pengirim, bukan relay. Nilai berasal dari identitas perangkat (lihat `../security/README.md`). |
| `destination_id` | `string` | Tidak | Kosong = broadcast/grup. Bila diisi, hanya perangkat dengan ID tersebut yang boleh memproses; relay tetap dapat meneruskan. |
| `channel_id` | `string` | Tidak | Kanal logis OSDA Radio. Kosong untuk pesan discovery/koneksi. Dipakai sebagai kunci urutan dan Floor Control audio. |
| `type` | `enum` | Ya | Kategori utama. Sub-tipe ada di dalam `payload`. Lihat [`message-types.md`](message-types.md). |
| `sequence_number` | `uint64` | Ya | Urutan per `(sender_id, channel_id, type)`. Dipakai untuk deteksi celah, duplikat, dan *reordering*. Dimulai dari 1 (target). |
| `timestamp` | `int64` | Ya | UTC epoch ms. Penerima menghitung usia pesan; lewat batas → dibuang (lihat §5.6). **Perlu validasi** drift jam antarperangkat; rencana: gunakan clock monotonic + sinkronisasi relatif. |
| `hop_limit` | `uint32` | Ya | Sisa hop. Node relay mengurangi 1 sebelum meneruskan; pesan dengan `hop_limit == 0` tidak diteruskan. Target awal: 2–4 (PERLU VALIDASI lewat benchmark mesh). |
| `payload` | `bytes` | Ya | Isi pesan. Bisa dienkripsi. Untuk file, berisi potongan (chunk), bukan seluruh file. |
| `security_metadata` | `message` | Ya | Identitas penandatangan, versi kunci, tag autentikasi, dan penanda enkripsi. Relay tidak mengubah field ini. |

## 4. Batas ukuran paket — **USULAN, PERLU VALIDASI**

Berikut adalah **target awal** untuk menjadi bahan diskusi dan benchmark. Angka ini **belum diukur** di perangkat mana pun, termasuk OPPO A60 yang belum tersambung ADB.

| Item | Target awal | Alasan / catatan validasi |
|---|---|---|
| MTU transport aman | ~1200 byte | Target agar tidak terfragmentasi pada jalur P2P/BLE; **harus diuji** per adapter transport. |
| Envelope + payload (real-time/VOICE) | ≤ 1200 byte | Frame Opus 20 ms harus muat dalam satu paket. |
| Ukuran chunk FILE | 512–1024 byte payload | Perlu disesuaikan dengan MTU setelah benchmark. |
| Ukuran pesan teks | ≤ 4 KiB | Di luar itu wajib masuk jalur FILE. |
| Ukuran maksimal envelope (non-file) | ≤ 16 KiB | Perlindungan terhadap alokasi memori berlebih. |
| `hop_limit` awal | 2–4 | Perlu diuji pada skenario multi-hop. |
| Jumlah `recent message_id` disimpan | 1024–4096 per pengirim | Perlu disesuaikan dengan memori perangkat. |
| Usia pesan real-time sebelum dibuang | 1–2 s (target) | Di luar itu PTT/audio tidak relevan. |
| Usia pesan reliable sebelum dibuang | 30–60 s (target) | Dapat di retry oleh lapisan reliable. |

> **Peringatan:** tabel ini bukan hasil benchmark. Lihat [`../../research/benchmarks/README.md`](../../research/benchmarks/README.md) untuk prosedur pengukuran yang direncanakan.

## 5. Aturan kompatibilitas

### 5.1 Version negotiation

1. Saat koneksi terbentuk, kedua perangkat mengirim kapabilitas yang mencakup `supported_protocol_versions` (target: daftar seperti `[1]`).
2. Versi terbesar yang **didukung kedua sisi** dipakai untuk sesi tersebut.
3. Bila tidak ada irisan, koneksi ditolak dengan alasan `INCOMPATIBLE_PROTOCOL` dan dicatat.
4. Pesan dengan `protocol_version` di luar irisan diabaikan, bukan menyebabkan crash.
5. Negosiasi terjadi **sebelum** pesan aplikasi pertama dikirim.

### 5.2 Unknown field handling

- Protobuf 3 secara alami melewati field yang tidak dikenal. Aturan OSDA:
  - Field unknown **boleh diabaikan** bukan dianggap error.
  - Field unknown **tidak boleh diubah/diteruskan kembali dengan nilai cache** oleh relay kecuali sebagai byte envelope asli.
  - Field unknown yang berada di dalam payload khusus tipe pesan tetap diteruskan apa adanya.
- Penambahan field baru wajib bersifat opsional dan tidak mengubah arti field lama.

### 5.3 Capability negotiation

Dinegosiasi per koneksi, bukan diasumsikan dari merek/model:

| Kapabilitas | Contoh nilai | Dampak |
|---|---|---|
| `supported_protocol_versions` | `[1]` | Menentukan versi envelope. |
| `supported_message_types` | daftar `MessageType` | Pesan yang tidak didukung → `UNSUPPORTED_TYPE`. |
| `supported_codecs` | `["opus"]` | Audio hanya dikirim bila codec cocok; jika tidak, fallback teks. |
| `max_packet_bytes` | target `1200` | Pengirim memecah payload sesuai batas penerima. |
| `transport_features` | `relay`, `broadcast`, `encryption` | Menentukan apakah MESH/grup bisa dipakai. |
| `supports_wifi_aware` | `true/false/unknown` | **Harus dicek lewat Android API**, tidak boleh ditebak dari Wi-Fi 5. |

Contoh negosiasi dan fallback ada di [`../transport/README.md`](../transport/README.md).

### 5.4 Schema migration

- Perubahan yang **kompatibel**: menambah field, menambah enum value baru, menambah tipe pesan baru.
- Perubahan yang **tidak kompatibel**: mengubah tipe data field, mengubah arti field lama, menghapus field wajib.
- Perubahan tidak kompatibel wajib menaikkan `protocol_version` dan meminta negosiasi ulang.
- Migrasi disiapkan dengan skema lama tetap bisa dibaca minimal satu siklus rilis (target kebijakan; perlu disepakati tim).

### 5.5 Message validation & duplicate rejection

Urutan validasi penerima (target):

1. Ukuran envelope ≤ batas yang dinegosiasi → tolak bila lebih besar.
2. `protocol_version` masuk irisan → tolak bila tidak.
3. Field wajib tidak kosong → tolak bila tidak.
4. `security_metadata.authenticity_tag` valid → tolak bila tidak (lihat `../security/README.md`).
5. `message_id` belum pernah diterima dari `sender_id` → tolak duplikat.
6. `sequence_number` sesuai jendela yang diharapkan → celah dicatat, bukan langsung fatal.
7. `timestamp` tidak kedaluwarsa dan tidak terlalu jadi di masa depan (target toleransi: ±5 s; **perlu validasi** drift jam).

### 5.6 Expiration policy

| Kelas pesan | Target kedaluwarsa | Perlakuan |
|---|---|---|
| VOICE / real-time | 1–2 s | Dibuang; PLC/jitter buffer menggantikan. |
| DISCOVERY | 5–15 s | `PEER_EXPIRED` bila tidak ada ANNOUNCE baru. |
| CONNECTION / CHANNEL | 30 s | Dianggap gagal, perlu retry/koneksi ulang. |
| MESSAGE / FILE reliable | 30–60 s | Dapat retry sebelum expired; setelah itu dilaporkan gagal. |
| LOCATION | mengikuti `LOCATION_EXPIRE` | Ditandai usang di UI. |

> Seluruh angka di tabel ini adalah **target/skon**, bukan hasil pengujian.

## 6. Sumber resmi

- Nearby Connections: <https://developers.google.com/nearby/connections>
- Android (Wi-Fi Aware / Wi-Fi Direct / foreground service): <https://developer.android.com>
- Wi-Fi Aware (AOSP): <https://source.android.com/docs/core/connect/wifi-aware>
- Opus: <https://opus-codec.org>
