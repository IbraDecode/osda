# OSDA Protocol v1 (OSP v1) — Indeks Spesifikasi

> **Status: DRAFT.** Seluruh angka dan perilaku di dalam paket spesifikasi ini adalah **target/skon desain**, bukan hasil pengukuran atau pengujian. Belum ada implementasi yang dinyatakan lulus.

## 1. Tujuan

OSDA Protocol v1 (singkatnya **OSP v1**) adalah lapisan pesan yang menghubungkan aplikasi OSDA dengan lapisan transport yang dapat diganti-ganti. Protokol ini dirancang untuk komunikasi **offline** dalam ekosistem **OSDA Radio** dengan visi *"Stay Connected. Without Internet."*

OSP v1 **bukan** protokol walkie-talkie sederhana: ia harus mampu membawa suara (PTT), pesan teks, file, lokasi, dan sinyal kontrol jaringan, dengan kemampuan relay, dalam satu kerangka pesan yang sama.

## 2. Prinsip desain

| Prinsip | Penjelasan |
|---|---|
| **Independen bahasa** | Spesifikasi ditulis dalam skema konseptual (protobuf sebagai kandidat), bukan terikat pada satu bahasa implementasi. Dart, Kotlin, Swift, dan (masa depan) Rust dapat membaca skema yang sama. |
| **Independen transport** | Envelope tidak mengetahui apakah pesan dikirim lewat Nearby Connections, Wi-Fi Direct, Wi-Fi Aware, BLE, atau Apple Network Framework. Transport hanya membawa byte. |
| **Independen vendor** | Tidak ada field yang mengasumsikan API Google atau Apple. Nama tipe, field, dan aturan ditetapkan oleh OSDA, bukan oleh vendor. |
| **Dapat diawasi (observable)** | Setiap pesan memiliki `message_id`, `sequence_number`, dan `timestamp` agar duplikasi, kehilangan, dan kedaluwarsa dapat dideteksi. |
| **Aman secara default** | Metadata keamanan adalah bagian dari envelope, bukan tambahan opsional di luar pesan. |
| **Evolutif** | Nomor versi, daftar kapabilitas, dan aturan *unknown field* disepakati sejak awal agar versi lama dan baru dapat hidup berdampingan. |

## 3. Peta dokumen

| Dokumen | Isi | Status |
|---|---|---|
| [`v1-envelope.md`](v1-envelope.md) | Struktur envelope konseptual, arti setiap field, batas ukuran paket (**usulan, perlu validasi**), dan aturan kompatibilitas. | Draft |
| [`message-types.md`](message-types.md) | Pohon kategori pesan: DISCOVERY, CONNECTION, CHANNEL, VOICE, MESSAGE, FILE, LOCATION, MESH. Pemisahan *real-time* vs *reliable*. | Draft |

## 4. Hubungan dengan dokumen lain

- Lapisan di bawah protokol: [`../transport/README.md`](../transport/README.md) — abstraksi transport yang dapat diganti.
- Profil penggunaan audio: [`../audio/README.md`](../audio/README.md).
- Lapisan keamanan: [`../security/README.md`](../security/README.md).
- Matrix yang harus diuji: [`../compatibility/README.md`](../compatibility/README.md).
- Riset pendukung: [`../../research/README.md`](../../research/README.md).

## 5. Status dan batasan saat ini

- Spesifikasi ini **draft** dan belum diverifikasi terhadap implementasi nyata.
- Environment pengembangan yang tercatat: **AlmaLinux 9.7 x86_64**; Flutter, Java, `adb`, dan `sdkmanager` **belum terpasang**; perangkat uji **OPPO A60 belum tersambung ADB**; **iPhone belum tersedia**.
- Karena itu, tidak ada klaim pengujian lintas perangkat, angka latensi, atau angka throughput yang sudah terukur di dokumen ini.
- Semua angka (ukuran paket, batas hop, waktu kedaluwarsa, dan sejenisnya) wajib dibaca sebagai **target/skon yang perlu divalidasi** melalui rencana benchmark di [`../../research/benchmarks/README.md`](../../research/benchmarks/README.md).

## 6. Sumber resmi terkait

Dokumen ini tidak mengutuk hasil eksperimen pihak ketiga. Rujukan resmi yang digunakan tim adalah:

- Nearby Connections — <https://developers.google.com/nearby/connections>
- Android Wi-Fi Aware / Wi-Fi Direct / pembatasan foreground service — <https://developer.android.com>
- Wi-Fi Aware di AOSP — <https://source.android.com/docs/core/connect/wifi-aware>
- Apple Network Framework dan TN3213 — <https://developer.apple.com>
- Opus — <https://opus-codec.org>
- RFC 9420 (MLS) — <https://www.rfc-editor.org/rfc/rfc9420>
