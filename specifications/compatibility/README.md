# OSDA — Matrix Kompatibilitas yang Harus Diuji

> **Status: BELUM TERVALIDASI.** Seluruh sel di bawah adalah **rencana pengujian**, bukan hasil. Belum ada pengujian lintas perangkat yang dilakukan. Environment saat ini: AlmaLinux 9.7 x86_64, Flutter/Java/adb/sdkmanager belum terpasang, OPPO A60 belum tersambung ADB, iPhone belum tersedia.

## 1. Tujuan

Matriks ini menjadi daftar wajib untuk benchmark dan integration test. Suatu kombinasi **tidak boleh dinyatakan kompatibel** hanya karena spesifikasi tertulis "mirip" atau karena vendor yang sama.

Legenda status (semua dimulai dari `BELUM DIUJI`):

| Status | Arti |
|---|---|
| `BELUM DIUJI` | Belum ada percobaan; tidak boleh diklaim lulus. |
| `RENCANA` | Prosedur sudah ditulis, belum dijalankan. |
| `LULUS` | Hanya boleh dipakai setelah ada bukti hasil pengujian nyata. |
| `GAGAL` | Ada temuan; wajib dicatat dan diperbaiki. |

## 2. Matrix utama

| # | Kombinasi | Yang diuji | Status |
|---|---|---|---|
| 1 | Android ↔ Android (dua perangkat, Nearby P2P) | Discovery, koneksi, PTT, teks, file | `BELUM DIUJI` (`RENCANA`) |
| 2 | Android ↔ Android (Nearby Star/Cluster) | Broadcast, relay, perilaku Cluster | `BELUM DIUJI` (`RENCANA`) |
| 3 | iOS ↔ iOS | Apple Network Framework, background, PTT | `BELUM DIUJI` (`RENCANA`, perangkat belum ada) |
| 4 | Android ↔ iOS | Cross-platform envelope, codec, E2EE, negosiasi | `BELUM DIUJI` (`RENCANA`, iPhone belum ada) |
| 5 | Wi-Fi 5 ↔ Wi-Fi 6 / generasi berbeda | Nearby, Wi-Fi Direct, Wi-Fi Aware (jika tersedia) | `BELUM DIUJI` (`RENCANA`) |
| 6 | Bluetooth 5.0 ↔ BLE lebih baru | Penemuan, kontrol, stabilitas | `BELUM DIUJI` (`RENCANA`) |
| 7 | Layar mati / background (Android 12+/14+) | Kelangsungan PTT, izin mikrofon, foreground service | `BELUM DIUJI` (`RENCANA`) |
| 8 | Layar mati / background (iOS) | Pembatasan Apple Network Framework | `BELUM DIUJI` (`RENCANA`) |
| 9 | Jaringan padat (banyak perangkat) | Discovery time, jitter, packet loss, konsumsi daya | `BELUM DIUJI` (`RENCANA`) |
| 10 | Node terputus saat relay | `PEER_EXPIRED`, `ROUTE_UPDATE`, fallback, `hop_limit` | `BELUM DIUJI` (`RENCANA`) |
| 11 | Versi OS berbeda (Android 12–14, iOS lintas versi) | Negosiasi kapabilitas, izin | `BELUM DIUJI` (`RENCANA`) |
| 12 | Pairing QR + fingerprint lintas platform | Verifikasi dua arah, pencabutan | `BELUM DIUJI` (`RENCANA`) |

## 3. Fokus pengujian per kombinasi

### 3.1 Android ↔ Android

- Pasangan pertama yang direncanakan: **OPPO A60 (CPH2631)** dengan perangkat Android lain.
- OPPO A60: Snapdragon 680, 8 GB RAM, Wi-Fi 5 802.11ac, Bluetooth 5.0/BLE, ColorOS 14 / Android 14, baterai 5000 mAh.
- **Wi-Fi 5 tidak otomatis mendukung Wi-Fi Aware** — wajib dicek lewat Android API.
- Rujukan: <https://developers.google.com/nearby/connections>, <https://developer.android.com>, <https://source.android.com/docs/core/connect/wifi-aware>.

### 3.2 iOS ↔ iOS dan Android ↔ iOS

- iOS lebih ketat terhadap background; jangan menjanjikan always-on mesh/PTT.
- Envelope OSP v1 harus sama persis di kedua platform; negosiasi kapabilitas menjadi penentu codec/batas paket.
- Rujukan: <https://developer.apple.com> (Network Framework, TN3213).

### 3.3 Generasi Wi-Fi/Bluetooth berbeda

- Uji apakah `supports_wifi_aware` benar-benar tersedia atau harus fallback.
- Uji batas `supported_packet_bytes` terkecil dipakai bersama.

### 3.4 Layar mati / background

- Android 12+: pembatasan foreground service dari background.
- Android 14+: izin mikrofon saat runtime.
- Hasil pengujian akan menentukan apakah klaim "PTT di background" boleh dibuat. **Saat ini tidak boleh.**

### 3.5 Jaringan padat & node terputus

- Amati discovery storm, duplikat `ANNOUNCE`, jitter, dan konsumsi baterai.
- Amati perilaku saat node relay hilang: `PEER_EXPIRED`, fallback rute, `DELIVERY_STATUS = FAILED`.

## 4. Kriteria lulus (target, bukan hasil)

| Metrik | Target | Bukan jaminan |
|---|---|---|
| PTT end-to-end lokal sehat | < 500 ms | Ya |
| Keberhasilan discovery lokal | tinggi (nilai pasti ditetapkan saat benchmark) | Ya |
| Duplikat pesan | 0 setelah mekanisme `message_id` | Ya |
| Integritas file | hash cocok | Ya |
| E2EE | payload tidak terbaca oleh relay | Ya |
| PTT background | **belum ada target** — tergantung hasil uji OS | Ya |

## 5. Sumber resmi

- <https://developers.google.com/nearby/connections>
- <https://developer.android.com> (Wi-Fi Aware, Wi-Fi Direct, foreground service restrictions)
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developer.apple.com> (Network Framework, TN3213)
- <https://opus-codec.org>
