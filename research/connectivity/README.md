# Riset Konektivitas — Perbandingan Opsi Transport

> **Status: RISET, BELUM ADA VALIDASI PERANGKAT.** Perbandingan berikut berdasarkan dokumentasi resmi dan sifat umum teknologi. Tidak ada angka throughput/latensi yang diukur oleh tim.

## 1. Tujuan

Memilih transport untuk OSDA Radio tanpa **mengunci satu vendor**. Lapisan protokol OSP v1 dan abstraksi transport ([`../../specifications/transport/README.md`](../../specifications/transport/README.md)) dirancang agar adapter bisa diganti.

## 2. Perbandingan

| Teknologi | Topologi alami | Kelebihan | Kekurangan | Peran di OSDA |
|---|---|---|---|---|
| **Nearby Connections** (`P2P`) | Direct peer-to-peer | POC cepat, API tinggi, resmi Google | Terikat ekosistem Android/Google Play; perilaku lintas perangkat belum diuji | **POC utama** (Android) |
| **Nearby Connections** (`Star`) | Satu pusat, banyak klien | Sederhana untuk grup kecil | Pusat menjadi titik tunggal kegagalan | Rencana, uji nanti |
| **Nearby Connections** (`Cluster`) | Mirip mesh | Mendekati kebutuhan grup/relay | **Bukan routing otomatis**; bandwidth lebih rendah; belum diuji | Riset relay |
| **Wi-Fi Direct** | P2P | Tanpa internet, transfer langsung | Izin/fragmentasi perangkat; setup lebih rumit | Adapter alternatif |
| **Wi-Fi Aware** | P2P berbasis Wi-Fi | Potensi latensi/throughput baik, layanan langsung | **Tidak otomatis ada di Wi-Fi 5**; wajib cek lewat Android API; dukungan/vendor terbatas | Riset, bersyarat |
| **BLE** | P2P / broadcast kecil | Daya rendah, cocok discovery | Bandwidth sangat kecil; tidak cocok audio | Penemuan & kontrol |
| **Apple Network Framework** | P2P / jaringan lokal | Jalur resmi Apple, masa depan iOS | Lebih ketat di background; bukan Google; belum ada perangkat uji | Masa depan (iOS) |

Sumber: <https://developers.google.com/nearby/connections>, <https://developer.android.com>, <https://source.android.com/docs/core/connect/wifi-aware>, <https://developer.apple.com>.

## 3. Catatan kritis Nearby Cluster

- Cluster **mirip mesh** dari sisi topologi, tetapi **bukan routing otomatis**.
- Aplikasi tetap harus mengatur siapa meneruskan (`RELAY_PACKET`, `NODE_ANNOUNCE`, `ROUTE_UPDATE`).
- Bandwidth Cluster lebih rendah dibanding direct P2P; ini **pernyataan kualitatif**, bukan angka hasil uji.
- Karena itu, cluster tidak boleh dijadikan jaminan "mesh OSDA sudah berfungsi".

## 4. Matriks keputusan

| Kebutuhan OSDA | Pilihan sementara | Alasan | Status |
|---|---|---|---|
| POC Android cepat | Nearby Connections `P2P` | API resmi, dokumentasi jelas | Rencana |
| Grup kecil | Nearby `Star` | Topologi sederhana | Rencana |
| Relay/mesh | Nearby `Cluster` + `RELAY_PACKET` | Mendekati kebutuhan, tapi bukan routing otomatis | Riset |
| Alternatif tanpa layanan Google | Wi-Fi Direct | Koneksi lokal langsung | Perlu pengujian |
| Opsi Wi-Fi langsung | Wi-Fi Aware | Potensi bagus, **hanya jika API melaporkan didukung** | Bersyarat |
| Discovery hemat daya | BLE | `ANNOUNCE`, kontrol | Rencana |
| iOS (masa depan) | Apple Network Framework / TN3213 | Satu-satunya jalur resmi Apple | Belum tervalidasi |
| Audio live | Transport apa pun yang memenuhi MTU | Opus packet-based, lihat spesifikasi audio | Target |

## 5. Mengapa tidak mengunci satu vendor

1. **Protokol independen vendor** adalah prinsip OSDA; envelope tidak menyimpan detail vendor.
2. Android dan iOS memiliki API berbeda; satu adapter tidak bisa mencakup keduanya.
3. Dukungan Wi-Fi Aware tidak seragam, meski perangkat memiliki Wi-Fi 5.
4. Pembatasan OS (Android 12+/14+, iOS) berubah antarversi; abstraksi memberi ruang penyesuaian.
5. Nearby Cluster bukan routing otomatis → OSDA tetap perlu logika relay sendiri.
6. Fallback harus tersedia bila satu transport gagal ([`../../specifications/transport/README.md`](../../specifications/transport/README.md)).

## 6. Rencana validasi (belum dijalankan)

- Uji Nearby `P2P`/`Star`/`Cluster` dengan dua perangkat Android.
- Cek dukungan Wi-Fi Aware lewat Android API (OPPO A60 belum tersambung ADB).
- Uji Wi-Fi Direct dan BLE untuk discovery.
- Uji Apple Network Framework setelah perangkat iOS tersedia.
- Catat hasil di [`compatibility/README.md`](../../specifications/compatibility/README.md) dan [`benchmarks/README.md`](../benchmarks/README.md).

## 7. Sumber resmi

- <https://developers.google.com/nearby/connections>
- <https://developer.android.com>
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developer.apple.com>
