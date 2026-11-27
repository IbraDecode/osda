# OSDA Security — Identitas, Pairing, dan Enkripsi

> **Status: DRAFT.** Desain keamanan belum diaudit dan belum diimplementasikan. **Jangan mengimplementasikan kriptografi sendiri** untuk protokol grup; gunakan pustaka teraudit dan evaluasi MLS.

## 1. Prinsip

- Identitas perangkat adalah akar kepercayaan, bukan alamat IP/MAC atau nama endpoint vendor.
- Enkripsi end-to-end (E2EE) berlaku untuk payload aplikasi (VOICE, MESSAGE, FILE, LOCATION).
- Relay hanya meneruskan byte terenkripsi: ia **tidak perlu** membuka isi.
- Kunci disimpan di penyimpanan aman OS, bukan di preferensi biasa.

## 2. Identitas perangkat

| Item | Aturan (target) |
|---|---|
| Device ID | String stabil, mis. UUID, dibuat saat first-run. Bukan IMEI/MAC (privasi). |
| keypair | Pasangan kunci publik/privat per perangkat. |
| Android | Disimpan di **Android Keystore**; kunci privat tidak boleh diekspor. Rujukan: <https://developer.android.com>. |
| iOS (masa depan) | Disimpan di **Keychain**; tanda tangan perangkat via API Apple. Rujukan: <https://developer.apple.com>. |
| Rotasi kunci | Didukung lewat `key_version` di `SecurityMetadata` (lihat envelope). |
| Backup | Belum diputuskan; jangan menyimpan kunci privat di server/cloud. |

## 3. Pairing QR + verifikasi fingerprint

Alur yang direncanakan:

1. Perangkat A menampilkan QR berisi `device_id`, kunci publik, dan kapabilitas.
2. Perangkat B memindai QR, lalu menampilkan **fingerprint** (sidik jari kunci) dalam bentuk yang mudah dibaca pengguna (mis. kelompok digit/heksadesimal).
3. Pengguna pada **kedua** perangkat membandingkan fingerprint secara visual dan menyetujui.
4. Hanya setelah persetujuan, `CONNECT_ACCEPT` dikirim dengan kapabilitas hasil negosiasi.

| Aturan | Penjelasan |
|---|---|
| QR bukan otorisasi penuh | QR hanya pembawa kunci; **verifikasi fingerprint wajib**. |
| Tidak ada "trust on first use" otomatis | Pertemuan pertama tetap butuh konfirmasi pengguna. |
| Fingerprint ditampilkan di kedua sisi | Mencegah serangan orang-di-tengah saat pairing. |
| Pairing dapat dicabut | Pengguna bisa menghapus perangkat terpasang (target). |

> Ini adalah **rencana alur**, bukan bukti bahwa pairing sudah diuji lintas perangkat.

## 4. E2EE dan manajemen kunci grup

- Payload dienkripsi dengan kunci sesi/grup; hanya anggota kanal yang sah yang dapat membuka.
- `SecurityMetadata.authenticity_tag` mengautentikasi pengirim dan integritas envelope.
- Kunci grup berubah saat anggota bergabung/keluar (target: *forward secrecy* dan *post-compromise security*).
- Kunci tidak dikirim melalui kanal transport biasa tanpa perlindungan; gunakan jalur pairing yang terverifikasi.
- Metadata (mis. `channel_id`, `timestamp`) tetap terlihat oleh transport/relay → **minimalkan metadata sensitif**.

## 5. Evaluasi MLS RFC 9420

| Aspek | Evaluasi (rencana) |
|---|---|
| Referensi | RFC 9420 — <https://www.rfc-editor.org/rfc/rfc9420> |
| Cocok untuk | Grup dinamis OSDA Radio: anggota masuk/keluar, kunci grup berputar. |
| Kelebihan | Formal, diaudit komunitas, menyediakan *forward secrecy* & *post-compromise security*. |
| Risiko | Kompleksitas implementasi, ukuran pesan, ketergantungan pustaka di Dart/Kotlin/Swift. |
| Keputusan sementara | **Evaluasi dulu, jangan implementasi sendiri.** Jangan mengklaim MLS sudah dipakai. |
| Langkah | Survei pustaka yang tersedia, uji interoperabilitas, lalu ambil keputusan ADR terpisah. |

> RFC 9420 adalah rujukan resmi yang diizinkan. Tidak ada klaim bahwa implementasi MLS sudah lulus audit.

## 6. Relay hanya meneruskan data terenkripsi

- `RELAY_PACKET` membungkus envelope dari pengirim asli.
- Node perantara mengurangi `hop_limit`, lalu meneruskan; ia **tidak** mengubah `payload`, `security_metadata`, atau `sender_id`.
- Karena E2EE, relay tidak dapat membaca suara/teks/file.
- Relay tetap dapat melihat metadata minimum: `type`, `channel_id`, `timestamp`, `hop_limit` → batasi paparan lokasi identitas.
- Node nakal dapat menjatuhkan paket; itu risiko ketersediaan, bukan kerahasiaan.

## 7. Threat model ringkas

| Ancaman | Penanggulangan (target) | Status |
|---|---|---|
| Orang-di-tengah saat pairing | Verifikasi fingerprint dua arah | Rencana, belum diuji |
| Penyamarannya peer | `device_id` + tanda tangan kunci privat | Rencana |
| Relay membaca isi | E2EE; payload opaque bagi relay | Rencana |
| Replay pesan lama | `message_id`, `timestamp`, expiration policy | Rencana |
| Duplikat/disorder | `sequence_number` + recent ID cache | Rencana |
| Pencurian kunci dari perangkat | Android Keystore / Keychain | Rencana, belum diverifikasi |
| Perangkat hilang | Pencabutan pairing + rotasi kunci grup (target) | Rencana |
| Serangan availability (drop/banjir) | Batas ukuran paket, rate limit (target) | Rencana |
| Background/service abuse | Patuh pembatasan Android 12+/14+ dan iOS | Rencana |

## 8. Sumber resmi

- Android Keystore / izin / foreground service: <https://developer.android.com>
- Apple Keychain / Network Framework / TN3213: <https://developer.apple.com>
- RFC 9420 (MLS): <https://www.rfc-editor.org/rfc/rfc9420>
- Nearby Connections: <https://developers.google.com/nearby/connections>
