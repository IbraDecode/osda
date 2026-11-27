# OSDA LAB

**Engineering Prototype**

Aplikasi laboratorium untuk memvalidasi teknologi komunikasi offline **sebelum** diintegrasikan ke OSDA Radio. Ini bukan produk konsumen.

Tujuan eksperimen:

| POC | Fokus |
| --- | --- |
| 01 | Environment dan toolchain |
| 02 | Device discovery |
| 03 | Koneksi P2P |
| 04 | Transfer data tanpa internet |
| 05 | Audio |
| 06 | PTT |
| 07 | Identitas & enkripsi |
| 08 | Grup |
| 09 | Relay |
| 10 | Stabilitas & reconnect |

Status: **belum diimplementasikan**. Kode aplikasi menyusul setelah [POC-01](../../docs/POC_PLAN.md) lulus, yaitu ketika Flutter/Android SDK terpasang di AlmaLinux 9.7 dan OPPO A60 terdeteksi melalui `adb devices`.

Keluaran yang diharapkan dari setiap eksperimen: waktu discovery, waktu pairing, waktu koneksi, latency audio, packet loss, throughput, penggunaan CPU, konsumsi baterai, dan stabilitas setelah reconnect — **semua harus diukur, bukan dikira-kira**.

Lihat [docs/POC_PLAN.md](../../docs/POC_PLAN.md) untuk kriteria lulus dan [docs/STATUS.md](../../docs/STATUS.md) untuk status terkini.
