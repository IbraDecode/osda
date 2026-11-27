# Laporan POC-01 — Validasi Environment

| Field | Nilai |
| --- | --- |
| Tanggal eksekusi | 2026-11-27 |
| Epic | OSDA-001 |
| Status | **Sebagian** — build APK lulus, validasi perangkat belum |
| Mesin | AlmaLinux 9.7 (Moss Jungle Cat), x86_64, kernel 5.14.0 |
| Bukti | Output perintah tercatat di bawah; APK dihasilkan di luar repository |

> Aturan laporan ini: hanya menulis apa yang benar-benar dijalankan. Tidak ada angka yang dikira-kira, tidak ada klaim "lulus" untuk pengujian yang belum dilakukan.

---

## 1. Tujuan

Membuktikan mesin kerja dapat membangun APK Flutter Android dan bahwa OPPO A60 dapat dikenali melalui ADB serta menerima APK. Dua kriteria ini adalah prasyarat seluruh POC berikutnya.

---

## 2. Kondisi awal (sebelum tindakan)

| Item | Kondisi |
| --- | --- |
| Sistem operasi | AlmaLinux 9.7 — paket memakai `dnf`, bukan `apt` |
| Git | 2.47.3 |
| GitHub CLI | 2.103.3, login sebagai `IbraDecode` |
| Flutter / Dart | Belum terdeteksi |
| Java / JDK | Belum terdeteksi |
| Android SDK / ADB | Belum terdeteksi |
| OPPO A60 | Belum tersambung via USB |
| iPhone / macOS / Xcode | Tidak tersedia |

---

## 3. Tindakan yang benar-benar dijalankan

### 3.1 Paket dasar

```bash
dnf install -y git wget unzip zip xz tar \
  clang cmake make gcc-c++ pkg-config gtk3-devel libstdc++-devel \
  java-17-openjdk-devel android-tools ninja-build which file
```

Catatan:

- `curl` sengaja tidak dipasang sebagai paket penuh. AlmaLinux sudah memakai `curl-minimal`, dan paket `curl` penuh konflik. Binary `curl` sudah tersedia.
- `android-tools` kemudian **dihapus** (`dnf remove -y android-tools`) supaya hanya ada satu binary ADB, yaitu dari Android SDK.

### 3.2 Flutter SDK

- Versi stable terbaru yang terdaftar di manifest Google: **3.50.1**
- Framework revision `ae9b586f34`
- Dart **3.14.0**, DevTools **2.61.0**
- Lokasi instalasi: `/opt/flutter`
- Telemetri dinonaktifkan: `flutter --disable-analytics`
- SDK Android diarahkan: `flutter config --android-sdk /opt/android-sdk`

### 3.3 Android SDK

- Command-line tools build `11076708`, lokasi `/opt/android-sdk/cmdline-tools/latest`
- Lisensi SDK diterima: `yes | sdkmanager --licenses` → *All SDK package licenses accepted*
- Paket terpasang: `platform-tools` **37.0.3**, `platforms;android-36`, `build-tools;36.1.0` (dan `36.0.0` terpasang otomatis saat build)
- ADB dari SDK: **Android Debug Bridge 1.0.41 / 37.0.3-16887417**

### 3.4 Environment permanen

Ditulis ke `/etc/profile.d/osda-env.sh`:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export PATH="/opt/flutter/bin:/opt/android-sdk/platform-tools:/opt/android-sdk/cmdline-tools/latest/bin:$PATH"
```

Prosedur lengkap dan dapat diulang ada di [`../tools/scripts/setup-env-almalinux.sh`](../tools/scripts/setup-env-almalinux.sh).

---

## 4. Hasil validasi

### 4.1 `flutter doctor -v` (ringkasan fakta)

| Kategori | Hasil |
| --- | --- |
| Flutter | ✓ 3.50.1, channel stable, `/opt/flutter` |
| Android toolchain | ✓ SDK 36.1.0, platform android-36, build-tools 36.1.0, JDK 17.0.21.1, semua lisensi diterima |
| Chrome | ✗ Tidak ada `google-chrome` — **tidak relevan**, OSDA tidak menargetkan web |
| Linux desktop | ✗ `eglinfo` tidak tersedia; `ninja` sudah dipasang setelah pemeriksaan pertama |
| Connected device | Hanya **Linux (desktop)** yang terdeteksi; **tidak ada perangkat Android** |

### 4.2 Perangkat

Output `adb devices`:

```text
List of devices attached

```

Output `flutter devices`:

```text
Found 1 connected device:
  Linux (desktop) • linux • linux-x64 • AlmaLinux 9.7 (Moss Jungle Cat) 5.14.0
```

Artinya: OPPO A60 **belum terhubung** ke mesin ini. Kriteria "perangkat menerima APK" **belum terpenuhi** dan tidak boleh ditandai lulus.

### 4.3 Build APK smoke test

Aplikasi uji sementara dibuat di luar repository (`/tmp/opencode/osda_smoke`) dengan perintah:

```bash
flutter create --platforms android --project-name osda_smoke --org id.osda.lab /tmp/opencode/osda_smoke
flutter build apk --debug --no-tree-shake-icons --no-pub
```

Hasil:

```text
Running Gradle task 'assembleDebug'...                            182.2s
✓ Built build/app/outputs/flutter-apk/app-debug.apk
```

```text
-rw-r--r-- 1 root root 151M Nov 27 15:42 build/app/outputs/flutter-apk/app-debug.apk
```

**Exit code: 0.** Ini membuktikan toolchain Flutter + Android SDK + JDK mampu menghasilkan APK debug di AlmaLinux 9.7.

Metadata APK hasil pemeriksaan `aapt2 dump badging`:

```text
package: name='id.osda.lab.osda_smoke' versionCode='1' versionName='1.0.0'
platformBuildVersionName='16' platformBuildVersionCode='36'
compileSdkVersion='36'
minSdkVersion:'24'
targetSdkVersion:'36'
application-label:'osda_smoke'
```

Checksum SHA-256:

```text
37ead8ec8e4ec3b949da090b70a19adf65841f217200ae23aa162830c0c45fb0
```

APK ini adalah **smoke test**, bukan aplikasi OSDA, dan disimpan di `/tmp`, bukan di repository.

---

## 5. Kendala yang ditemukan dan ditangani

| Kendala | Penanganan | Status |
| --- | --- | --- |
| Paket `curl` konflik dengan `curl-minimal` | `curl` tidak dipasang; memakai binary bawaan | Selesai |
| Dua binary ADB (`/usr/bin/adb` dan SDK) | Paket `android-tools` dihapus; PATH SDK didahulukan | Selesai |
| Swap tidak bisa diaktifkan di kontainer (`swapon: Operation not permitted`) | Tidak ada swap; heap Gradle diturunkan ke 512 MB, `workers.max=1`, `daemon=false` | Dimanfaatkan |
| Gradle daemon hilang (exit 137 / SIGKILL) | Proses `dart:frontend_server` sisa dibersihkan; `MALLOC_ARENA_MAX=1`, `MALLOC_TRIM_THRESHOLD_=65536` | Selesai, build lulus |
| Peringatan `Invalid depfile` | Berasal dari artefak build lama; build tetap selesai exit 0 | Dicatat, bukan diabaikan diam-diam |

Catatan memori: mesin hanya memiliki **2,0 GB RAM** dan swap tidak diizinkan. Konfigurasi hemat memori di atas perlu dipakai untuk build berikutnya di mesin yang sama.

---

## 6. Kriteria penerimaan

| Kriteria | Status | Bukti |
| --- | --- | --- |
| Toolchain terdeteksi | **Lulus** | `flutter doctor -v`, versi tercatat di atas |
| APK debug berhasil dibangun | **Lulus** | `✓ Built ... app-debug.apk`, exit 0, 151 MB |
| OPPO A60 muncul di `adb devices` status `device` | **Belum** | Output kosong |
| OPPO A60 menerima APK (`adb install`) | **Belum** | Tidak bisa dilakukan tanpa perangkat |

**Kesimpulan: POC-01 = SEBAGIAN.** Dari empat kriteria, dua lulus dan dua terblokir oleh ketiadaan perangkat fisik. Ini **bukan** kegagalan toolchain, dan **bukan** bukti bahwa aplikasi berjalan di HP.

---

## 7. Yang belum boleh diklaim

- OSDA belum terbukti berjalan di OPPO A60.
- Belum ada pengujian discovery, koneksi P2P, transfer data, audio, atau PTT.
- Belum ada angka latency, throughput, atau konsumsi baterai yang diukur di perangkat.
- Kompatibilitas Android–iOS belum ada (iPhone dan macOS/Xcode tidak tersedia).

---

## 8. Langkah berikutnya

1. Hubungkan OPPO A60 lewat USB, aktifkan USB Debugging, setujui prompt RSA di perangkat.
2. Jalankan [`../tools/scripts/verify-device.sh`](../tools/scripts/verify-device.sh). Skrip ini menolak melanjutkan bila `adb devices` tidak menunjukkan status `device`, lalu mencatat model/versi Android, memeriksa fitur Wi-Fi Aware lewat API, memasang APK, dan memverifikasi paket.
3. Jika perlu, pasang manual: `adb install -r /tmp/opencode/osda_smoke/build/app/outputs/flutter-apk/app-debug.apk`.
4. Catat hasilnya ke laporan ini — jangan mengubah status menjadi "lulus" tanpa output perangkat.
5. Cari satu perangkat Android kedua untuk memulai POC-02 discovery.

Dokumen terkait: [POC_PLAN.md](POC_PLAN.md), [STATUS.md](STATUS.md), [research/hardware/oppo-a60.md](../research/hardware/oppo-a60.md).
