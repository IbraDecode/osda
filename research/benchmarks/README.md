# Rencana Benchmark Suite OSDA

> **STATUS: RENCANA, BELUM DIJALANKAN.** Seluruh angka di bawah adalah **TARGET/SKON EKSPERIMEN, BUKAN JAMINAN dan BUKAN HASIL PENGUKURAN**. Saat ini toolchain belum terpasang, OPPO A60 belum tersambung ADB, iPhone belum tersedia.

## 1. Tujuan

Menyediakan prosedur terukur untuk menjawab pertanyaan: apakah OSDA Radio benar-benar memenuhi target latensi, keandalan, dan daya? Tanpa data ini, semua klaim performa dilarang.

## 2. Prinsip pencatatan

- Setiap hasil wajib mencantumkan: tanggal, perangkat, versi OS, adapter transport, versi aplikasi, jumlah sampel, dan kondisi lingkungan.
- Gunakan label **`TARGET`** untuk angka rencana dan **`TERUKUR`** hanya bila ada data nyata.
- Jangan membuang sampel gagal; catat sebagai `GAGAL` atau `TIMEOUT`.
- Ulangi tiap skenario minimal sejumlah sampel yang ditetapkan (target: 30–100 sampel metrik waktu; **perlu disepakati**).
- Environment awal: AlmaLinux 9.7 x86_64; Flutter/Java/adb/sdkmanager belum terpasang → **benchmark belum bisa dimulai**.

## 3. Daftar metrik

| # | Metrik | Definisi operasional | Target eksperimen | Label |
|---|---|---|---|---|
| 1 | Discovery time | Waktu dari mulai `discover` sampai `PEER_FOUND` | ≤ 2 s pada kondisi lokal sehat | **TARGET, bukan jaminan** |
| 2 | Connection establishment | Waktu `CONNECT_REQUEST` → `CONNECT_ACCEPT` + negosiasi selesai | ≤ 1 s lokal sehat | **TARGET, bukan jaminan** |
| 3 | End-to-end latency (PTT) | Waktu tekan PTT → suara keluar di penerima | **< 500 ms** pada koneksi lokal sehat | **TARGET, bukan jaminan** |
| 4 | Jitter | Variasi inter-arrival antar `VOICE_PACKET` | Dicatat, target awal buffer 20–60 ms | **TARGET, bukan jaminan** |
| 5 | Packet loss | Persentase `VOICE_PACKET` hilang | Dicatat per skenario; PLC tidak dianggap mengganti penuh | **TARGET, bukan jaminan** |
| 6 | Throughput | Byte/detik untuk `FILE_CHUNK` | Dicatat; batas paket 512–1024 byte per chunk | **TARGET, bukan jaminan** |
| 7 | Reconnection | Waktu pulih setelah putus singkat | ≤ 3 s (target) | **TARGET, bukan jaminan** |
| 8 | Energy consumption | Baterai terpakai per menit PTT/discovery | Dicatat; 5000 mAh sebagai referensi perangkat | **TARGET, bukan jaminan** |
| 9 | Auth test | Pairing QR + fingerprint, penolakan peer palsu | 0 penerimaan tanpa verifikasi | **TARGET, bukan jaminan** |
| 10 | Data integrity | Hash file cocok + 0 duplikat | 100% cocok, 0 duplikat | **TARGET, bukan jaminan** |
| 11 | Device/OS matrix | Android↔Android, iOS↔iOS, Android↔iOS, OS generasi beda | Semua kombinasi dicatat; belum ada yang lulus | **RENCANA** |

## 4. Skenario

| Skenario | Deskripsi | Metrik utama |
|---|---|---|
| S1 Lokal sehat | Dua perangkat berdekatan, Nearby `P2P` | 1, 2, 3, 4, 5 |
| S2 Padat | Beberapa perangkat aktif bersamaan | 1, 4, 5, 8 |
| S3 Relay 1–4 hop | Perangkat perantara, `RELAY_PACKET` | 3, 5, 7 |
| S4 Putus-pulih | Putuskan koneksi singkat lalu sambung lagi | 7, 10 |
| S5 Background/layar mati | Uji batasan Android 12+/14+ dan iOS | 1, 3, 8; **hasil menentukan klaim** |
| S6 Wi-Fi Aware | Hanya bila API melaporkan didukung | 1, 2, 3, 6 |
| S7 Keamanan | Pairing, fingerprint, replay, duplikat | 9, 10 |
| S8 Matrix perangkat | Semua kombinasi di matriks kompatibilitas | 11 |

## 5. Prosedur pengukuran (rencana)

1. **Prasyarat:** pasang Flutter, Java, `adb`, `sdkmanager` di AlmaLinux 9.7; sambungkan OPPO A60; verifikasi perangkat iOS bila tersedia. **Belum dilakukan.**
2. **Kalibrasi:** sinkronkan waktu antarperangkat; gunakan `timestamp` envelope + clock monotonic; catat drift.
3. **Persiapan:** bangun aplikasi dengan adapter transport yang diuji; aktifkan logging diagnostik tanpa isi payload.
4. **Eksekusi:** jalankan tiap skenario, kumpulkan sampel, simpan log mentah.
5. **Analisis:** hitung median, persentil (p50/p95), min/maks; bedakan `TERUKUR` vs `TARGET`.
6. **Pelaporan:** tulis hasil ke dokumen ini dengan tanggal dan konfigurasi; perbarui status di [`../../specifications/compatibility/README.md`](../../specifications/compatibility/README.md).

## 6. Contoh format hasil (KOSONG, sebagai templat)

| Tanggal | Perangkat | OS | Adapter | Skenario | Metrik | p50 | p95 | status |
|---|---|---|---|---|---|---|---|---|
| — | — | — | — | — | — | — | — | `BELUM DIUJI` |

> Tabel ini sengaja kosong. Mengisinya dengan angka rekaan dilarang.

## 7. Hubungan dengan target lain

- PTT < 500 ms → [`../../specifications/audio/README.md`](../../specifications/audio/README.md) (target pipeline audio).
- Batas paket & hop → [`../../specifications/protocol/v1-envelope.md`](../../specifications/protocol/v1-envelope.md) (perlu validasi).
- Kapabilitas & fallback → [`../../specifications/transport/README.md`](../../specifications/transport/README.md).
- Risiko belum selesai → [`feasibility/README.md`](../feasibility/README.md).

## 8. Sumber resmi

- <https://developers.google.com/nearby/connections>
- <https://developer.android.com>
- <https://source.android.com/docs/core/connect/wifi-aware>
- <https://developer.apple.com>
- <https://opus-codec.org>
