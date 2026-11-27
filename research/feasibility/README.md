# Riset Kelayakan — Empat Risiko yang Belum Selesai

> **Status: BELUM CLEAR.** Dokumen ini sengaja mencatat risiko yang **belum selesai**. Tidak ada satu pun yang dinyatakan aman, lulus, atau terselesaikan. Environment: AlmaLinux 9.7, toolchain Flutter/Java/adb/sdkmanager belum terpasang, OPPO A60 belum tersambung ADB, iPhone belum ada.

## 1. Ringkasan risiko

| # | Risiko | Dampak bila gagal | Status |
|---|---|---|---|
| 1 | Kompatibilitas Nearby Connections lintas perangkat | Discovery/koneksi gagal di sebagian perangkat | **Belum selesai** |
| 2 | PTT/relay saat layar mati atau background | Fitur utama tidak bisa diandalkan | **Belum selesai** |
| 3 | Kelayakan multi-hop mesh | Jangkauan terbatas; relay tidak stabil | **Belum selesai** |
| 4 | Ketersediaan merek "OSDA" secara hukum | Nama produk harus diganti | **Belum selesai** |

## 2. Risiko 1 — Kompatibilitas Nearby lintas perangkat

- Nearby Connections adalah POC utama, tetapi **perilaku lintas perangkat belum diuji**.
- Perlu diuji: Android↔Android (termasuk OPPO A60), Android↔iOS (lewat adapter lain), mode `P2P`/`Star`/`Cluster`, dan versi layanan Google Play yang berbeda.
- Wi-Fi 5 pada OPPO A60 **tidak menjamin** Wi-Fi Aware; dukungan harus dicek lewat Android API.
- Rujukan: <https://developers.google.com/nearby/connections>, <https://developer.android.com>.

**Yang belum dilakukan:** memasang `adb`, menyambung OPPO A60, menjalankan uji discovery, mencatat hasil lintas perangkat.

## 3. Risiko 2 — PTT/relay di background

- **Android 12+** membatasi foreground service yang dimulai dari background.
- **Android 14+** memerlukan izin mikrofon runtime sebelum capture.
- **iOS** lebih ketat terhadap aktivitas jaringan dan audio di latar belakang.
- Karena itu, klaim "PTT selalu aktif" atau "mesh tetap jalan saat layar mati" **tidak boleh dibuat** saat ini.
- Fallback yang direncanakan: minta pengguna membuka aplikasi/izin, atau batasi PTT saat aplikasi aktif.

**Yang belum dilakukan:** uji izin, uji layar mati, uji relay saat background, dokumentasi kebijakan OS per versi. Rujukan: <https://developer.android.com>, <https://developer.apple.com>.

## 4. Risiko 3 — Kelayakan multi-hop mesh

- Nearby `Cluster` **mirip mesh**, tetapi **bukan routing otomatis**.
- OSDA perlu `NODE_ANNOUNCE`, `ROUTE_UPDATE`, `RELAY_PACKET`, dan `hop_limit` sendiri.
- Multi-hop menambah latensi dan kompleksitas kunci grup; E2EE harus tetap terjaga saat relay.
- Belum ada pengukuran apakah target latensi PTT masih terpenuhi setelah 2–4 hop (angka hop pun masih target).

**Yang belum dilakukan:** eksperimen relay nyata, pengukuran latensi per hop, uji node terputus, evaluasi apakah routed mesh layak dipakai atau cukup store-and-forward. Rujukan: <https://developers.google.com/nearby/connections>, <https://source.android.com/docs/core/connect/wifi-aware>.

## 5. Risiko 4 — Ketersediaan merek OSDA secara hukum

| Pemeriksaan | Status | Catatan |
|---|---|---|
| Pencarian nama "OSDA" di **PDKI** (Pangkalan Data Kekayaan Intelektual) | **Belum dilakukan** | Perlu cek kelas merek terkait perangkat lunak/komunikasi. |
| Pemeriksaan kelas merek (mis. kelas 9, 38, 42 — perlu dikonfirmasi penasihat hukum) | **Belum dilakukan** | Daftar kelas bersifat contoh, bukan nasihat hukum. |
| Ketersediaan domain `osda.*` | **Belum dilakukan** | Perlu cek registrar dan negara target. |
| Konflik dengan nama produk/brand existing | **Belum dilakukan** | Perlu pencarian menyeluruh, bukan hanya PDKI. |
| Status hukum akhir | **BELUM CLEAR** | Jangan mengklaim merek sudah aman. |

Tindakan: lakukan pencarian resmi, dokumentasikan temuan, dan **konsultasikan dengan profesional hukum** sebelum mengklaim kepemilikan nama. Dokumen ini tidak memberikan nasihat hukum.

## 6. Rencana penutupan risiko (belum dijalankan)

1. Pasang toolchain di AlmaLinux 9.7 → sambungkan OPPO A60 via ADB.
2. Jalankan matriks kompatibilitas di [`../../specifications/compatibility/README.md`](../../specifications/compatibility/README.md).
3. Jalankan benchmark di [`benchmarks/README.md`](../benchmarks/README.md) dan catat hasil nyata.
4. Uji background/izin di Android 12/13/14 dan iOS saat perangkat tersedia.
5. Eksperimen relay 1–4 hop; evaluasi routed mesh vs store-and-forward.
6. Lakukan pencarian merek PDKI, kelas, dan domain; minta tinjauan hukum.

## 7. Kesimpulan jujur

Keempat risiko masih **terbuka**. Tidak ada yang dinyatakan clear. Visi *"Stay Connected. Without Internet."* tetap menjadi arah desain, tetapi kelayakan teknis dan legalnya masih harus dibuktikan lewat pengujian dan pengecekan resmi.

## 8. Sumber resmi

- <https://developers.google.com/nearby/connections>
- <https://developer.android.com> (Wi-Fi Aware, Wi-Fi Direct, foreground service restrictions)
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developer.apple.com> (Network Framework, TN3213)
