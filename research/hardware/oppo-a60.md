# Riset Perangkat: OPPO A60 (CPH2631)

> **Status: RISET Awal, BELUM ADA PENGUJIAN ADB.** Perangkat **belum tersambung ADB** pada environment saat ini. Semua analisis di bawah adalah **penilaian kelayakan**, bukan hasil benchmark.

## 1. Environment pengembangan aktual

| Item | Kondisi saat ini |
|---|---|
| Sistem operasi host | **AlmaLinux 9.7** (bukan Ubuntu) |
| Arsitektur | x86_64 |
| Flutter | **Belum terpasang** |
| Java / JDK | **Belum terpasang** |
| `adb` | **Belum terpasang** |
| `sdkmanager` | **Belum terpasang** |
| OPPO A60 | **Belum tersambung ADB** |
| iPhone | **Belum tersedia** |

Konsekuensi: tidak ada perintah `adb devices`, tidak ada build Flutter, tidak ada hasil uji yang bisa diklaim dari perangkat ini.

## 2. Spesifikasi OPPO A60 (CPH2631)

| Komponen | Nilai |
|---|---|
| Model | OPPO A60, kode CPH2631 |
| Chipset | Qualcomm Snapdragon 680 |
| RAM | 8 GB |
| Wi-Fi | Wi-Fi 5, 802.11ac |
| Bluetooth | Bluetooth 5.0 / BLE |
| Sistem | ColorOS 14 / Android 14 |
| Baterai | 5000 mAh |

## 3. Analisis kelayakan

| Aspek | Penilaian | Status |
|---|---|---|
| Flutter UI | Layak **dicoba** setelah toolchain terpasang; belum dibangun. | Rencana |
| Native Kotlin (Android) | Layak untuk POC Nearby Connections; belum diuji. | Rencana |
| Opus encode/decode | Layak diuji di perangkat mid-range; belum diukur latensinya. | Rencana |
| PTT real-time | Target < 500 ms pada koneksi lokal sehat; **belum terukur**. | Target |
| Wi-Fi Direct (P2P) | Perlu pengujian kompatibilitas & izin; belum diuji. | Perlu pengujian |
| Wi-Fi Aware | **Tidak bisa disimpulkan dari Wi-Fi 5.** Wajib dicek lewat Android API. | Perlu pengujian API |
| Multi-hop mesh | Belum ada bukti; Nearby Cluster bukan routing otomatis. | Riset lanjutan |
| Konsumsi baterai (5000 mAh) | Perlu diukur; tidak boleh diklaim "seharian" tanpa data. | Rencana benchmark |
| iOS / Apple | Belum tervalidasi; perangkat belum ada. | Belum tervalidasi |

### 3.1 Catatan penting Wi-Fi Aware

- Wi-Fi 5 (802.11ac) **tidak otomatis** mendukung Wi-Fi Aware.
- Dukungan bergantung pada hardware, driver, vendor, dan versi Android.
- Pemeriksaan wajib dilakukan **lewat Android API** saat runtime, lalu dicatat sebagai `supports_wifi_aware: true/false/unknown`.
- Bila tidak tersedia → fallback ke Nearby Connections / Wi-Fi Direct / BLE sesuai [`../../specifications/transport/README.md`](../../specifications/transport/README.md).
- Rujukan resmi: <https://developer.android.com>, <https://source.android.com/docs/core/connect/wifi-aware>.

### 3.2 Batasan OS yang relevan

- **Android 12+**: pembatasan foreground service yang dimulai dari background.
- **Android 14+**: izin mikrofon runtime wajib dicek sebelum capture audio.
- Karena itu, PTT di background **tidak boleh dijanjikan** sebelum diuji.

## 4. Rencana pengujian (belum dijalankan)

1. Pasang toolchain di host AlmaLinux 9.7 (Flutter/Java/adb/sdkmanager) — **belum dilakukan**.
2. Hubungkan OPPO A60 via ADB dan verifikasi `adb devices` — **belum dilakukan**.
3. Jalankan pemeriksaan dukungan Wi-Fi Aware lewat Android API — **belum dilakukan**.
4. Uji discovery/koneksi Nearby Connections dengan satu perangkat Android lain — **belum dilakukan**.
5. Uji PTT lokal, lalu catat latensi/jitter sesuai prosedur [`benchmarks/README.md`](../benchmarks/README.md).
6. Uji konsumsi baterai dan perilaku background — **belum dilakukan**.

## 5. Kesimpulan sementara

OPPO A60 **layak dijadikan perangkat uji pertama** untuk Flutter UI, Kotlin/Nearby POC, dan Opus, **setelah** toolchain dan koneksi ADB tersedia. Kelayakan Wi-Fi Direct dan Wi-Fi Aware masih terbuka. iOS belum masuk fase validasi. Tidak ada angka performa yang sudah terukur dari perangkat ini.

## 6. Sumber resmi

- <https://developer.android.com> (Wi-Fi Aware, Wi-Fi Direct, foreground service restrictions)
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developers.google.com/nearby/connections>
- <https://opus-codec.org>
