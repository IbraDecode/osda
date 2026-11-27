# Pengujian OSDA

Direktori ini menampung rencana dan implementasi pengujian. **Belum ada tes yang dijalankan** pada saat repository diinisialisasi.

| Subdirektori | Tujuan | Status |
| --- | --- | --- |
| `unit/` | Tes logika modul Core tanpa perangkat | Rencana |
| `integration/` | Tes antar modul Core + adapter | Rencana |
| `interoperability/` | Android↔Android, iOS↔iOS, Android↔iOS | Rencana, iPhone belum ada |
| `audio/` | Latency, jitter, packet loss, PTT | Rencana |
| `connectivity/` | Discovery, koneksi, throughput, reconnect | Rencana |
| `security/` | Autentikasi, enkripsi, replay protection | Rencana |

Rencana benchmark dan target eksperimen ada di [research/benchmarks/README.md](../research/benchmarks/README.md). Matriks kompatibilitas ada di [specifications/compatibility/README.md](../specifications/compatibility/README.md).

Aturan penting: jangan menulis hasil tes yang belum benar-benar dijalankan. Setiap laporan harus menyebut perangkat, versi OS, commit, dan kondisi jaringan.
