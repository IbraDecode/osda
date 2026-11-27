# OSDA — Arsitektur Sistem

Status: **Proposed** (belum diimplementasikan, belum divalidasi di perangkat).
Tanggal: 2026-11-27.

Dokumen ini menjelaskan batas layer dan tanggung jawab modul. Ia mengikat keputusan di [docs/adr/](adr/) dan menjadi rujukan bagi semua agent. Jika ada konflik antara dokumen ini dan ADR, **ADR yang berlaku**, lalu ajukan ADR baru untuk mengubahnya.

---

## 1. Prinsip arsitektur

1. **Offline-first.** Fungsi inti tidak boleh membutuhkan internet atau akun.
2. **Transport dapat diganti.** Protokol dan logika aplikasi tidak boleh tahu detail Nearby Connections, Wi-Fi Direct, atau Network Framework.
3. **Protokol independen.** Spesifikasi pesan tidak terikat bahasa pemrograman maupun vendor.
4. **Native untuk hal sensitif.** Networking, audio, lifecycle, dan kriptografi ditangani kode native, bukan Flutter/Dart.
5. **Real-time dan reliable dipisahkan.** Paket suara live tidak boleh lewat antrean pesan teks.
6. **Lifecycle eksplisit.** Aplikasi tidak boleh menganggap perangkat selalu aktif di background.
7. **Security by default.** Relay hanya meneruskan data terenkripsi.
8. **Mesh opsional.** Komunikasi dasar harus bekerja tanpa mesh.

---

## 2. Peta layer

```text
┌──────────────────────────────────────────────────────────────┐
│  OSDA Application — Flutter UI (Android & iOS)               │
│  Radio · Chat · Locate · Network · Settings                  │
├──────────────────────────────────────────────────────────────┤
│  OSDA Client API (Dart) — bind ke Core via MethodChannel     │
├──────────────────────────────────────────────────────────────┤
│  OSDA Core Engine                                            │
│  Identity · Session · Channel · Messaging · Security · Data  │
│  ├── OSDA Live Engine     (voice real-time, latency)         │
│  └── OSDA Delivery Engine (chat, file, store-and-forward)    │
├──────────────────────┬───────────────────────────────────────┤
│  OSDA Audio Engine   │  OSDA Mesh Engine                     │
│  Capture · Opus ·    │  Discovery · Neighbor table · Routing │
│  Jitter · Playback   │  Dedup · TTL · Relay · Recovery       │
├──────────────────────┴───────────────────────────────────────┤
│  OSDA Transport Interface (satu kontrak, banyak adapter)     │
│  Nearby · Android Wi-Fi P2P/Aware · Apple Network Framework  │
├──────────────────────┬───────────────────────────────────────┤
│  Android Adapter     │  iOS Adapter                          │
│  Kotlin              │  Swift (future)                       │
│  Connectivity/Audio  │  Connectivity/Audio                   │
│  Lifecycle/Security  │  Lifecycle/Security                   │
├──────────────────────┴───────────────────────────────────────┤
│  Sistem operasi + hardware (Wi-Fi, BLE, mikrofon, Keystore)  │
└──────────────────────────────────────────────────────────────┘
```

Rust **belum** menjadi layer aktif. Ia masuk sebagai shared native core hanya setelah protokol dan performa terbukti (ADR-015).

---

## 3. Tanggung jawab modul

### 3.1 OSDA Application (Flutter)

- Menampilkan navigasi: Radio, Chat, Locate, Network, Settings.
- Tidak melakukan discover koneksi, enkripsi, atau encoding audio sendiri.
- Berkomunikasi dengan Core lewat Client API yang stabil.
- Boleh diganti implementasinya tanpa mengubah Core.

### 3.2 OSDA Client API

- Satu kontrak Dart untuk dipanggil UI.
- Menjembatani Dart ↔ Kotlin/Swift (MethodChannel / Pigeon — pilihan final menyusul setelah POC).
- Menyediakan stream status koneksi, daftar peer, dan status PTT.

### 3.3 OSDA Core Engine

| Modul | Tanggung jawab |
| --- | --- |
| Identity | Device ID, key pair, nama tampilan, daftar perangkat tepercaya |
| Session | Pembukaan/penutupan sesi, status koneksi, reconnect |
| Channel | Buat/gabung/keluar channel, keanggotaan, floor control |
| Messaging | Pesan teks, ACK, status pengiriman, antrean offline |
| Security | Enkripsi, autentikasi, verifikasi fingerprint, rotasi kunci |
| Data | Metadata, konfigurasi, riwayat lokal |
| Live Engine | Suara real-time: prioritas latency, sequence, jitter, PTT |
| Delivery Engine | Pesan/file: prioritas kelengkapan, dedup, store-and-forward |

Pemisahan Live Engine dan Delivery Engine adalah keputusan inti (ADR-012). Keduanya memakai OSDA Protocol dan OSDA Security yang sama, tetapi aturan delivery berbeda.

### 3.4 OSDA Audio Engine

Pipeline:

```text
Mikrofon → Audio Processing → Opus Encoder → OSDA Secure Transport
         → Opus Decoder → Adaptive Jitter Buffer → Speaker
```

- Audio Processing: noise suppression, echo control, gain.
- Frame awal 20 ms, mono, 16–24 kHz (target eksperimen).
- Half-duplex PTT: satu pembicara per channel pada versi awal.
- Packet yang terlambat dibuang, bukan diputar belakangan.
- Tidak memakai antrean reliable untuk audio live.

### 3.5 OSDA Mesh Engine

Dibangun **di atas** koneksi antarperangkat, bukan disediakan otomatis oleh Nearby Connections.

Fungsi yang harus ada:

- Node discovery & neighbor table.
- Route selection & relay packet.
- Message identification, duplicate detection, hop limit / TTL.
- Connection health, reconnection, congestion management.
- Store-and-forward untuk pesan (bukan untuk suara live).

Tahap awal: **controlled flooding** dengan batas hop dan deduplikasi untuk teks. Untuk suara, jalur relay lebih terkontrol. Evaluasi routing berbasis kualitas koneksi setelah pengujian.

Peran node: Origin, Receiver, Relay, Group Coordinator, opsional Gateway. Gateway tidak dibutuhkan untuk komunikasi offline dasar.

### 3.6 OSDA Transport Interface

Satu interface, banyak adapter. Pseudocode (bukan implementasi teruji):

```rust
trait OsdaTransport {
    async fn discover(&self);
    async fn connect(&self, peer_id: &str);
    async fn disconnect(&self, peer_id: &str);
    async fn send(&self, peer_id: &str, packet: &[u8]);
    async fn receive(&self);
    async fn capabilities(&self);
}
```

Adapter yang direncanakan:

| Adapter | Platform | Status |
| --- | --- | --- |
| Nearby | Android + iOS | POC pertama |
| Android Wi-Fi P2P / Aware | Android | Research, tergantung capability |
| Apple Network Framework | iOS | Future, butuh macOS/Xcode |
| Lainnya | Future | Lewat ADR baru |

**Negosiasi kapabilitas wajib.** Dua perangkat yang bertemu harus saling mengetahui versi protokol, dukungan Wi-Fi P2P/Aware, BLE, audio, dan batasan background. Perangkat tanpa Wi-Fi Aware tidak boleh dianggap gagal — harus ada fallback.

### 3.7 Adapter native

- **Kotlin (Android):** connectivity, audio, lifecycle, security.
- **Swift (iOS):** OSDAConnectivity, OSDAAudio, OSDALifecycle, OSDASecurity. Belum bisa dibangun di mesin Linux ini.
- Adapter **dilarang** memuat business logic. Logika ada di Core.

---

## 4. Alur data utama

### 4.1 Discovery → koneksi

```text
Peer ditemukan → capability negotiation → verifikasi identitas (QR/fingerprint)
→ sesi aman dibangun → channel dibuat/digabung → komunikasi mulai
```

### 4.2 PTT (real-time)

```text
Tombol ditekan → PTT_REQUEST → floor control → mikrofon aktif
→ frame Opus 20 ms → envelope OSP v1 → enkripsi → transport
→ penerima: decrypt → urutkan → jitter buffer → decode → speaker
→ tombol dilepas → PTT_RELEASE → floor dibebaskan
```

Jika dua perangkat menekan PTT bersamaan, Core menentukan satu pemegang floor. Audio tidak boleh tercampur tanpa pengaturan.

### 4.3 Pesan teks (reliable)

```text
TEXT → envelope + message_id → antrean kirim → transport
→ penerima: dedup → ACK → status pengiriman
→ bila terputus: simpan → kirim ulang saat koneksi kembali
```

File memakai `FILE_OFFER → FILE_CHUNK → FILE_COMPLETE` dengan verifikasi integritas dan kelanjutan transfer yang terputus. Lokasi memiliki masa berlaku supaya data lama tidak dianggap posisi terkini.

---

## 5. Batasan yang harus dihormati

| Kemampuan | Android | iOS |
| --- | --- | --- |
| PTT saat aplikasi aktif | Target utama | Target utama |
| Discovery saat aktif | Ya | Ya |
| PTT layar mati | Perlu pengujian & izin | Perlu desain khusus |
| Relay di background | Terbatas | Sangat terbatas |
| Always-on mesh | Tidak dijamin | Tidak dijamin |

Android 12+ membatasi foreground service yang dimulai dari background; Android 14+ memeriksa izin mikrofon saat service dibuat. iOS dapat menangguhkan atau menghentikan aplikasi meski Bluetooth background diizinkan.

Dua mode yang diakui:

- **Active Network** — sesi communications berjalan saat pengguna mengaktifkan sesi.
- **Background-Aware** — hanya fungsi yang diizinkan sistem, dengan kemampuan berbeda tiap OS.

Kita **tidak** menjanjikan always-on mesh lintas platform sebelum ada bukti tes.

---

## 6. Hubungan dengan spesifikasi lain

| Dokumen | Hubungan |
| --- | --- |
| [PRD](PRD.md) | Menentukan apa yang dibangun |
| [Protocol v1](../specifications/protocol/v1-envelope.md) | Menentukan bentuk pesan antarmodul |
| [Transport](../specifications/transport/README.md) | Menentukan kontrak adapter |
| [Audio](../specifications/audio/README.md) | Menentukan pipeline suara |
| [Security](../specifications/security/README.md) | Menentukan identitas & enkripsi |
| [ADR](adr/README.md) | Menyimpan alasan keputusan |

---

## 7. Status implementasi

Seluruh layer di atas masih berupa **desain**. Belum ada kode produksi, belum ada build APK, belum ada uji dua perangkat. Implementasi pertama adalah aplikasi laboratorium `apps/osda_lab` untuk membuktikan discovery, koneksi, dan transfer data pada Android sebelum UI Flutter dibangun.
