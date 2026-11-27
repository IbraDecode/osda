# Indeks Riset OSDA

> **Status: RISK / DRAFT.** Kumpulan riset pendukung keputusan teknis OSDA Radio. **Belum ada pengujian perangkat yang selesai.** Semua angka di dalam folder ini adalah **target/skon**, bukan hasil.

Brand: **OSDA**. Produk utama: **OSDA Radio**. Visi: **"Stay Connected. Without Internet."** Platform komunikasi offline — bukan walkie-talkie sederhana.

## 1. Daftar dokumen

| Dokumen | Isi | Status |
|---|---|---|
| [`hardware/oppo-a60.md`](hardware/oppo-a60.md) | Spesifikasi OPPO A60 (CPH2631), analisis kelayakan, catatan Wi-Fi Aware wajib dicek via API. | Riset awal; ADB belum tersambung |
| [`connectivity/README.md`](connectivity/README.md) | Perbandingan Nearby (P2P/Star/Cluster), Wi-Fi Direct, Wi-Fi Aware, Apple Network Framework, BLE; matriks keputusan. | Riset; belum tervalidasi |
| [`alternatives/README.md`](alternatives/README.md) | Topologi Direct P2P vs Star vs Cluster vs store-and-forward vs routed mesh; keputusan **Live Engine** & **Delivery Engine**. | Keputusan awal; belum diuji |
| [`feasibility/README.md`](feasibility/README.md) | Empat risiko belum selesai: Nearby lintas perangkat, PTT/relay background, multi-hop mesh, merek OSDA secara hukum. | **Belum clear** |
| [`benchmarks/README.md`](benchmarks/README.md) | Rencana benchmark suite, target eksperimen, templat hasil yang sengaja kosong. | Rencana; belum dijalankan |

## 2. Aturan sumber resmi

Hanya sumber resmi berikut yang boleh dicantumkan sebagai rujukan dalam dokumen tim:

| Sumber | Topik yang diizinkan |
|---|---|
| <https://developers.google.com/nearby/connections> | Nearby Connections (P2P/Star/Cluster) |
| <https://developer.android.com> | Wi-Fi Aware, Wi-Fi Direct, pembatasan foreground service, izin, Keystore |
| <https://source.android.com/docs/core/connect/wifi-aware> | Wi-Fi Aware sisi AOSP |
| <https://developer.apple.com> | Network Framework, TN3213, Keychain, kebijakan background iOS |
| <https://opus-codec.org> | Codec Opus |
| <https://www.rfc-editor.org/rfc/rfc9420> | MLS (RFC 9420) |

Aturan tambahan:

- Sumber di luar daftar di atas **tidak boleh** dicantumkan tanpa persetujuan tim.
- Jangan mengutip blog, forum, atau hasil benchmark pihak ketiga sebagai bukti angka performa OSDA.
- Jangan menulis angka hasil eksperimen yang tidak pernah dijalankan.
- Bedakan secara eksplisit antara **TARGET**, **RENCANA**, **TERUKUR**, dan **BELUM DIUJI**.

## 3. Konteks environment (jujur)

| Item | Kondisi |
|---|---|
| Host | AlmaLinux 9.7, x86_64 (bukan Ubuntu) |
| Flutter / Java / `adb` / `sdkmanager` | **Belum terpasang** |
| OPPO A60 (CPH2631) | **Belum tersambung ADB** |
| iPhone | **Belum tersedia** |
| Wi-Fi 5 di OPPO A60 | **Tidak otomatis** berarti Wi-Fi Aware; cek lewat Android API |

## 4. Prinsip teknis yang dipakai lintas dokumen

- Flutter untuk UI, Kotlin untuk Android, Swift untuk masa depan.
- Nearby Connections untuk POC; Wi-Fi Direct/Aware sebagai riset; Apple Network Framework untuk masa depan.
- Opus untuk audio; Protocol Buffers sebagai kandidat skema; SQLite untuk penyimpanan lokal.
- Kriptografi teraudit; evaluasi MLS RFC 9420; **jangan menulis kriptografi sendiri**.
- Rust ditunda.
- Transport harus bisa diganti lewat abstraksi; protokol independen dari vendor.
- Android 12+ membatasi foreground service dari background; Android 14+ cek izin mikrofon; iOS lebih ketat. **Tidak menjanjikan always-on mesh/background.**

## 5. Hubungan dengan spesifikasi

Dokumen riset ini menjadi dasar bagi:

- [`../specifications/protocol/README.md`](../specifications/protocol/README.md) dan turunannya.
- [`../specifications/transport/README.md`](../specifications/transport/README.md).
- [`../specifications/audio/README.md`](../specifications/audio/README.md).
- [`../specifications/security/README.md`](../specifications/security/README.md).
- [`../specifications/compatibility/README.md`](../specifications/compatibility/README.md).

## 6. Status akhir

Belum ada dokumen riset yang menyatakan pengujian lulus atau angka performa terukur. Semua klaim baru boleh dibuat setelah benchmark nyata dijalankan dan dicatat di [`benchmarks/README.md`](benchmarks/README.md).
