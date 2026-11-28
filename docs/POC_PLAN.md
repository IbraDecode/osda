# POC PLAN — OSDA LAB

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Defined — rencana, belum dieksekusi |
| Prioritas saat ini | **POC-01 (validasi environment)** |
| Terakhir diperbarui | 2026-11-27 |

> **Catatan kejujuran:** Semua kriteria di bawah adalah **target eksperimen, bukan jaminan**. POC-01 sudah dijalankan sebagian — lihat [POC-01-REPORT.md](POC-01-REPORT.md): toolchain terpasang dan APK smoke test berhasil dibangun, tetapi OPPO A60 **belum tersambung via ADB**, sehingga pemasangan APK belum diverifikasi. iPhone tidak tersedia; macOS/Xcode tidak ada. Belum ada pengujian komunikasi antarperangkat.

---

## 1. Daftar POC-01..10

| ID | Nama POC | Tujuan (target eksperimen) | Kriteria lulus (target, bukan jaminan) | Status saat ini |
| --- | --- | --- | --- | --- |
| POC-01 | Environment validation | Membuktikan mesin dapat membangun dan memasang APK | Toolchain terdeteksi; OPPO A60 muncul di `adb devices` (status `device`); perangkat menerima APK | **Sebagian** — build APK lulus, perangkat belum |
| POC-02 | Discovery | Dua Android saling menemukan tanpa internet | Kedua perangkat mendeteksi peer dan menampilkan identitas lokal | **BERHASIL di perangkat** — peer ditemukan (2026-11-28). Status internet-mati belum dikonfirmasi |
| POC-03 | Connection | Koneksi langsung P2P terbentuk | Koneksi established, status terbaca, putus terdeteksi | **BERHASIL di perangkat** — koneksi terbentuk lewat Wi-Fi |
| POC-04 | Data transfer | Pertukaran data biner tanpa server | Payload kecil terkirim dua arah dengan integritas terjaga | **BERHASIL TANPA INTERNET** — uji Mode Pesawat (Wi-Fi + Bluetooth aktif, data mati, Wi-Fi tidak ke router): pesan `halo offline` diterima. Integritas payload besar belum diukur |
| POC-05 | Audio | Pipeline audio real-time ke perangkat lain | Audio dapat didengar di perangkat lain; metrik dicatat, bukan dikarang | **BERHASIL lewat PCM 16-bit** — suara terdengar di 2 perangkat. Opus via MediaCodec gagal di OPPO A60, belum diklaim. Delay/volume sedang dituning |
| POC-06 | PTT | Push-to-talk foreground 1:1 | Tombol menekan/menelepas menghasilkan suara yang terdengar; perilaku background dicatat apa adanya | **BERHASIL** — PTT menekan/menelepas menghasilkan suara yang terdengar. Uji Mode Pesawat dan background belum |
| POC-07 | Security | Identitas, pairing QR, fingerprint, enkripsi | Fingerprint tidak cocok → pairing ditolak; payload dienkripsi; tidak ada kunci di log | Belum dimulai |
| POC-08 | Group | Grup kecil suara & chat | Anggota grup terverifikasi; kunci grup diperbarui saat anggota berubah | Belum dimulai |
| POC-09 | Relay | Relay multi-hop / OSDA Mesh | Relay terbukti **atau** dinyatakan tidak layak dengan bukti; OSDA tetap berfungsi tanpa relay | Belum dibuktikan |
| POC-10 | Stability | Stabilitas, baterai, pemulihan koneksi | Koneksi putus pulih dengan backoff; tidak ada log sensitif; angka pemakaian berasal dari pengukuran | Belum dimulai |

Setiap POC wajib menghasilkan deliverable 8 butir sesuai [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md) bagian 11, termasuk output mentah dan status jujur (`Selesai` / `Sebagian` / `Terblokir` / `Belum dimulai`).

---

## 2. Detail POC-01 — Validasi Environment

### 2.1 Tujuan

Membuktikan bahwa mesin kerja **AlmaLinux 9.7 x86_64** memiliki toolchain yang cukup untuk membangun aplikasi Flutter Android dan bahwa **OPPO A60** dapat menerima APK melalui ADB. Ini adalah prasyarat semua POC lain, bukan hasil akhir produk.

### 2.2 Kondisi awal yang jujur

| Item | Kondisi |
| --- | --- |
| Sistem operasi | AlmaLinux 9.7 (bukan Ubuntu/Debian) — paket memakai `dnf` |
| Git | 2.47.3 |
| GitHub CLI | 2.103.3, login sebagai `IbraDecode` |
| Identitas Git | Ibra Ramdan `<ibradecode@gmail.com>` |
| Flutter / Dart | Belum terdeteksi |
| Java / JDK | Belum terdeteksi |
| Android SDK / `adb` / `sdkmanager` | Belum terdeteksi |
| OPPO A60 (Android 14 / ColorOS 14) | Belum tersambung via ADB |
| iPhone / macOS / Xcode | Tidak tersedia |

### 2.3 Instalasi paket dasar (AlmaLinux/dnf)

Jalankan pada mesin kerja dengan hak `sudo`:

```bash
sudo dnf install -y git curl wget unzip zip xz-utils clang cmake make gcc-c++ pkg-config gtk3-devel libstdc++-devel android-tools
```

> **Catatan penting:** Daftar paket di atas adalah titik awal untuk AlmaLinux/dnf, **bukan jaminan ketersediaan**. Nama paket, versi, dan repository dapat berbeda antar versi/ mirror. Verifikasi dengan `dnf info <paket>` atau `dnf provides <perintah>` sebelum menginstal. Paket `android-tools` mungkin memerlukan repository tambahan; jangan mengasumsikan langsung tersedia. Catat versi hasil instalasi apa adanya.

Flutter dan Android SDK biasanya dipasang manual (unduh arsip, ekstrak, atur `PATH` dan `ANDROID_HOME`/`ANDROID_SDK_ROOT`) karena tidak seluruh komponen tersedia sebagai paket `dnf` standar. Ikuti dokumentasi resmi Flutter dan Android; jangan menyalin perintah Ubuntu/Debian. Status VS Code/Android Studio bukan prasyarat POC-01 — cukup catat terpasang atau tidak.

### 2.4 Validasi toolchain

Jalankan satu per satu dan **simpan output lengkapnya** sebagai bukti:

```bash
flutter doctor -v
flutter --version
adb version
java -version
adb devices
flutter devices
```

| Perintah | Yang dibuktikan | Ekspektasi target (bukan jaminan) |
| --- | --- | --- |
| `flutter doctor -v` | Kesiapan Flutter + Android toolchain | Tidak ada blocker untuk Android; catat item yang masih missing |
| `flutter --version` | Versi Flutter/Dart terpasang | Versi tercatat, bukan "terpasang" tanpa output |
| `adb version` | ADB tersedia | Nomor versi tampil |
| `java -version` | JDK tersedia untuk Gradle | Versi JDK tampil dan sesuai kebutuhan Flutter/Android |
| `adb devices` | Perangkat Android terdeteksi | OPPO A60 tampil dengan status `device` (bukan `unauthorized`/`offline`) |
| `flutter devices` | Flutter melihat perangkat | OPPO A60 tampil sebagai perangkat Android |

Jika perintah belum dikenali (`command not found`), statusnya adalah **terblokir**, bukan gagal diam-diam. Catat pesan persisnya.

### 2.5 Menghubungkan OPPO A60 via USB debugging

1. Di OPPO A60, buka **Settings → About Phone**, tekan **Build Number** berulang kali sampai opsi developer aktif (pesan konfirmasi akan muncul; PIN/password perangkat mungkin diminta).
2. Buka **Settings → Additional Settings → Developer Options** (lokasi bisa sedikit berbeda pada ColorOS 14).
3. Aktifkan **USB Debugging**. Jika ada opsi **USB Debugging (Security Settings)** / opsi "Allow via USB only", catat pilihan yang dipakai.
4. Hubungkan kabel USB ke mesin kerja. Pada prompt di perangkat, pilih **File Transfer / MTP** (bukan "Charge only").
5. Muncul dialog komputer/**RSA fingerprint** di layar ponsel → pilih **Allow** (centang "Always allow from this computer" hanya jika komputer tersebut dipercaya).
6. Jalankan ulang:

   ```bash
   adb devices
   flutter devices
   ```

7. Status `unauthorized` berarti izin belum diberikan → ulangi langkah 5. Status `offline` berarti koneksi bermasalah → coba kabel/port lain.
8. Setelah status `device`, uji koneksi dasar:

   ```bash
   adb shell getprop ro.product.model
   adb shell getprop ro.build.version.release
   ```

   Catat output apa adanya (model dan versi Android).

### 2.6 Penerimaan APK (target eksperimen)

Setelah perangkat terdeteksi, bangun dan pasang APK debug:

```bash
flutter build apk --debug
adb install -r build/app/outputs/flutter-apk/app-debug.apk
```

Kriteria: perintah build selesai tanpa error dan `adb install` melaporkan pemasangan berhasil pada OPPO A60. Jika gagal, catat pesan error lengkap dan hentikan lanjutan ke POC-02 sampai blocker terselesaikan.

### 2.7 Kriteria lulus POC-01 (ringkasan)

| # | Kriteria | Cara pembuktian | Status |
| --- | --- | --- | --- |
| 1 | Perintah `dnf` berhasil menginstal paket yang tersedia | Output instalasi dicatat | Belum dijalankan |
| 2 | `flutter doctor -v` dan `flutter --version` menghasilkan output nyata | Log disimpan | Belum dijalankan |
| 3 | `adb version`, `java -version` menampilkan versi | Log disimpan | Belum dijalankan |
| 4 | **OPPO A60 muncul di `adb devices` dengan status `device`** | Output mentah | Belum dijalankan |
| 5 | **OPPO A60 dapat menerima APK** | Output `adb install` | Belum dijalankan |
| 6 | `flutter devices` menampilkan OPPO A60 | Output mentah | Belum dijalankan |
| 7 | Semua output dicatat dalam format deliverable 8 butir | Laporan POC-01 | Belum dibuat |

**Status POC-01 saat ini: BELUM DIJALANKAN.** Tidak ada kriteria di atas yang sudah terpenuhi.

### 2.8 Template catatan hasil (isi saat eksekusi)

```text
Tanggal              :
Distro / arsitektur  : AlmaLinux 9.7 / x86_64
Perangkat uji        : OPPO A60 (Android 14, ColorOS 14)
Versi Flutter/Dart   : (isi dari output, atau "belum terdeteksi")
Versi Java           : (isi dari output, atau "belum terdeteksi")
Versi adb            : (isi dari output, atau "belum terdeteksi")
adb devices          : (tempel output persis)
flutter devices      : (tempel output persis)
Hasil build APK      : (berhasil / gagal + pesan persis)
Hasil install APK    : (berhasil / gagal + pesan persis)
Blocker              : (jika ada)
Status               : Selesai / Sebagian / Terblokir / Belum dimulai
```

---

## 3. Catatan lintas POC

- **POC-02..04** bergantung pada dua perangkat Android yang keduanya terdeteksi. Jika hanya satu perangkat tersedia, catat sebagai blocker; jangan mengklaim discovery berhasil.
- **POC-05..06** mengukur audio; semua angka latensi/packet loss harus berasal dari pengukuran nyata dan diberi label "target eksperimen, bukan jaminan" sampai terukur.
- **POC-07** wajib ditinjau Security Agent sebelum dianggap selesai.
- **POC-09** boleh berakhir dengan keputusan "mesh belum layak" — itu hasil valid yang sah jika disertai bukti.
- **iOS tidak termasuk POC-01..10** sampai macOS, Xcode, dan iPhone tersedia (ADR-0006).

Risiko terbuka yang memengaruhi seluruh POC ada di [PRD.md](PRD.md) bagian 8 dan [SECURITY.md](SECURITY.md) bagian 5.
