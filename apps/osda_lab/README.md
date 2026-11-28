# OSDA LAB — Android Native (POC-02/03/04)

**Engineering Prototype — BUKAN produk konsumen.**

OSDA = platform komunikasi offline. Produk utama: **OSDA Radio**. Visi: *Stay Connected. Without Internet.*

Laboratorium ini memvalidasi teknologi **sebelum** diintegrasikan ke OSDA Radio.

| POC | Fokus | Status kode | Status perangkat |
| --- | --- | --- | --- |
| 01 | Environment dan toolchain | Selesai (lihat `../../docs/POC-01-REPORT.md`) | Build APK smoke lulus; OPPO A60 dipasangi APK oleh owner (di luar mesin ini) |
| 02 | Device discovery | Diimplementasikan (advertising + discovery Nearby) | **BERHASIL** — peer ditemukan di 2 Android (2026-11-28) |
| 03 | Koneksi P2P | Diimplementasikan (request → accept → status) | **BERHASIL** — koneksi terbentuk lewat Wi-Fi |
| 04 | Transfer data | Diimplementasikan (envelope OSP sementara) | **BERHASIL TANPA INTERNET** — pesan `halo offline` diterima dalam Mode Pesawat |
| 05–10 | Audio, PTT, keamanan, grup, relay, stabilitas | Belum ada di laboratorium ini | Belum dimulai |

> **Hasil perangkat (2026-11-28):** setelah perbaikan package name dan izin Nearby, owner menguji dua HP Android: **peer ditemukan, koneksi terbentuk, dan pesan uji diterima lewat Wi-Fi**. Uji pertama masih dengan internet menyala. **Uji ulang dalam Mode Pesawat** (Wi-Fi + Bluetooth tetap aktif, data seluler mati, Wi-Fi tidak terhubung ke router) juga **berhasil**: pesan `halo offline` diterima. Ini adalah bukti nyata pertama untuk klaim *Stay Connected. Without Internet.* — **khusus pertukaran pesan teks dasar**. Belum ada bukti offline untuk audio/PTT, grup, relay, atau background. Belum ada angka latency/throughput/baterai. Enkripsi dan protobuf final juga belum ada.

---

## 1. Arsitektur (modular)

```
MainActivity.kt     UI programmatic + izin runtime; TIDAK berisi logika transport
      │
      ▼
OsdaTransport.kt    Interface vendor-agnostic (ADR-0003)
      │
      ▼
NearbyTransport.kt  Adapter Google Nearby Connections (ADR-0004)
      │
      ▼
OsdaEnvelope.kt     Kodek OSP v1 SEMENTARA, murni Kotlin/JVM, bisa di-unit-test
```

Kontrak `OsdaTransport` mencakup `discover()`, `advertise()`, `connect(peerId)`, `disconnect(peerId)`, `send(peerId, packet)`, `stop()`, serta callback `onPeerFound`, `onConnectionState`, `onPacket` (dan `onStatus` untuk log). `PeerInfo` dan `DeviceCapabilities` tidak menyimpan tipe API vendor.

Ketika dua perangkat terhubung, adapter mengirim pesan **HELLO** berisi `protocol_version = 1`, `platform = "android"`, nama perangkat, dan kapabilitas hasil deteksi nyata (JSON via `org.json`). Kapabilitas Wi-Fi Aware dicek dengan `packageManager.hasSystemFeature` mulai API 26; hasil negatif **bukan kegagalan**, hanya dicatat.

---

## 2. Format OSP v1 sementara — BUKAN protobuf final

`OsdaEnvelope.kt` memakai `ByteBuffer` big-endian dengan layout:

```
magic "OSP1" | protocol_version | message_id | sender_id | destination_id
| channel_id | type | sequence_number | timestamp | hop_limit
| panjang payload | payload
```

- Batas paket: **4096 byte**; batas payload dihitung dari header terbesar (4 string × 128 byte) sehingga paket tidak pernah melebihi batas.
- Validasi: magic, versi (`1`), panjang string, panjang payload, jumlah byte sisa, dan `hop_limit`.
- `OsdaDedup` menolak `message_id` duplikat dengan kapasitas terbatas (default 1024, eviction access-order).
- Ini adalah **dummy format buatan sendiri**, sementara menunggu keputusan final ADR-0009 (Protobuf). Jangan mengira ini sudah protobuf.
- **Belum ada `security_metadata`, tanda tangan, atau enkripsi** (ADR-0010: jangan membuat kriptografi sendiri). Payload teks uji dikirim apa adanya.

---

## 3. Membangun dan menguji (JVM only)

Environment terverifikasi: AlmaLinux 9.7, JDK 17, Gradle wrapper 9.5.0, AGP 9.3.1, Kotlin 2.4.20, Android SDK `/opt/android-sdk` (platform android-36, build-tools 36.1.0), play-services-nearby 19.5.1, junit 4.13.2. Proyek adalah **Gradle Kotlin DSL murni**, tanpa plugin Flutter.

```bash
cd /root/osda/apps/osda_lab/android
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

Hasil build unit test: `app/build/reports/tests/testDebugUnitTest/index.html`.
APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

Konfigurasi `gradle.properties` di repository memakai `workers.max=1`, `daemon=false`, `parallel=false`, dan kompilator Kotlin in-process. **Batas memori sengaja tidak ditaruh di sini**, karena CI runner memiliki RAM jauh lebih besar; `MaxMetaspaceSize` kecil pernah menyebabkan `OutOfMemoryError: Metaspace` di GitHub Actions. `local.properties` berisi `sdk.dir=/opt/android-sdk` dan bersifat lokal mesin (di-`.gitignore`).

### Mesin 2 GB RAM

Pada mesin pengembangan ini (2 GB RAM, swap tidak diizinkan), batas memori diletakkan di file pengguna Gradle **di luar repository**:

```bash
# /root/.gradle/gradle.properties
org.gradle.jvmargs=-Xmx512m -XX:MaxMetaspaceSize=512m
```

File itu tidak ikut ter-commit, sehingga CI memakai pengaturan default yang sesuai untuk runner. Jangan menyalin batas memori ini ke `android/gradle.properties`.

### Verifikasi yang benar-benar dijalankan (2026-11-27)

Perintah dijalankan dari `/root/osda/apps/osda_lab/android` dengan `JAVA_HOME`, `ANDROID_HOME`, dan `ANDROID_SDK_ROOT` seperti di atas. Tidak ada satupun yang dijalankan di HP.

| # | Perintah | Hasil asli (ringkasan output) | Exit code |
| --- | --- | --- | --- |
| 1 | `./gradlew :app:testDebugUnitTest --no-daemon` | `e: ... app/build.gradle.kts:8:5: Unresolved reference 'applicationId'.` → `BUILD FAILED in 15s` (perbaikan: `applicationId` dipindah ke dalam `defaultConfig`) | 1 |
| 2 | `./gradlew :app:testDebugUnitTest --no-daemon` | Beberapa error kompilasi Kotlin: `Only one companion object is allowed per class`, `No value passed for parameter 'messageId'`, `addOnFailureListener` pada `Unit` (`stopAdvertising`/`stopDiscovery` mengembalikan `void`), `FEATURE_WIFI_P2P` tidak ada di android-36, `Function invocation 'remaining()' expected` → `BUILD FAILED in 35s` | 1 |
| 3 | `./gradlew :app:testDebugUnitTest --no-daemon` | `OsdaEnvelopeTest > tolakPanjangPayloadMelebihiBatas FAILED / java.nio.BufferOverflowException at OsdaEnvelopeTest.kt:131`; `7 tests completed, 1 failed` → `BUILD FAILED in 26s` (perbaikan: buffer uji 64 → 128 byte) | 1 |
| 4 | `./gradlew :app:testDebugUnitTest --no-daemon` | `> Task :app:testDebugUnitTest` lalu `BUILD SUCCESSFUL in 15s`; XML: `tests="7" skipped="0" failures="0" errors="0"` | 0 |
| 5 | `./gradlew :app:assembleDebug --no-daemon` | `> Task :app:assembleDebug` lalu `BUILD SUCCESSFUL in 36s`; APK: `app/build/outputs/apk/debug/app-debug.apk` (2,8 MB) | 0 |

**Verifikasi independen (QA):** perintah `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` dijalankan ulang oleh QA Agent menghasilkan `BUILD SUCCESSFUL in 9s`, `7 tests / 0 failures / 0 errors`, dan APK 2,8 MB. GitHub Actions `OSDA LAB — Unit Test & Build APK` juga **sukses** pada commit `0526fe1` (run `46078697054`). Ini hanya membuktikan kompilasi dan unit test JVM, **bukan** pengujian perangkat.

Catatan CI: percobaan pertama gagal karena `MaxMetaspaceSize=256m` ikut ter-commit; batas memori sekarang hanya ada di file Gradle pengguna lokal untuk mesin 2 GB.

Catatan output: setiap build menampilkan peringatan AGP 9.3.1 bahwa `android.builtInKotlin=false` / `android.newDsl=false` dan plugin `org.jetbrains.kotlin.android` sudah deprecated di AGP 9. Karena versi Kotlin yang diverifikasi adalah 2.4.20 dan proyek sengaja memakai plugin itu, peringatan tersebut **dibiarkan dan dicatat**, bukan disembunyikan. Tidak ada kegagalan karena memori.

Pemeriksaan perangkat:

```text
$ adb devices
List of devices attached

```

Artinya: **pada mesin pengembangan ini** tidak ada perangkat Android yang terhubung via ADB. Owner memasang APK di OPPO A60 secara mandiri, di luar mesin ini, dan melaporkan force close saat aplikasi dibuka. Laporan/logcat dari perangkat itu **belum diterima**.

### Pasang ke perangkat

```bash
adb devices
adb install -r /root/osda/apps/osda_lab/android/app/build/outputs/apk/debug/app-debug.apk
```

Langkah USB debugging OPPO A60 (ColorOS 14):

1. **Settings → About Phone**, tekan **Build Number** berulang kali sampai opsi developer aktif (PIN/password mungkin diminta).
2. **Settings → Additional Settings → Developer Options** (lokasi dapat sedikit berbeda).
3. Aktifkan **USB Debugging**. Jika ada opsi "USB Debugging (Security Settings)", catat pilihannya.
4. Hubungkan kabel USB; pada prompt ponsel pilih **File Transfer / MTP**, bukan "Charge only".
5. Muncul dialog **RSA fingerprint** → pilih **Allow** (centang "Always allow from this computer" hanya untuk komputer yang dipercaya).
6. Jalankan `adb devices`. Status harus `device` (bukan `unauthorized`/`offline`).
7. Periksa `adb shell getprop ro.product.model` dan `adb shell getprop ro.build.version.release`, lalu catat output apa adanya.
8. Uji POC-02/03/04 memerlukan **dua perangkat Android** dengan APK yang sama: satu menekan "Mulai Advertising", satu lagi "Mulai Discovery", lalu tombol "Hubungkan ke ...", lalu "Kirim".

Pada API 31+ aplikasi meminta `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE`; pada API 30 ke bawah meminta `ACCESS_FINE_LOCATION`. **Tidak ada notifikasi / POST_NOTIFICATIONS** yang dipakai atau diminta.

---

## 4. Diagnosa force close di perangkat

**Status: akar masalah ditemukan, perbaikan sudah dibangun tetapi belum dicoba di HP.**

Owner melaporkan APK OSDA LAB berhasil dipasang di OPPO A60 (Android 14), tetapi langsung force close sebelum UI muncul. Eksperimen pembanding menunjukkan:

| APK uji | Hasil di HP |
| --- | --- |
| `osda-minimal` (tanpa dependency) | **Berjalan** |
| `osda-lab-sdk34` (targetSdk 34) | Force close |
| `osda-gms-only` (GMS ada, kode Nearby tidak dipanggil) | Force close |
| `osda-lab-appdiag` (aplikasi penuh + handler di level Application) | Force close |
| `osda-no-gms` (tanpa dependency GMS) | Force close |
| minimal + izin OSDA | Berjalan |
| minimal + package `id.osda.lab.osda_lab` | Berjalan |

Karena minimal + izin + package semuanya berjalan, masalah bukan di perangkat, izin, target SDK, maupun dependency GMS. Pemeriksaan APK menunjukkan manifest mendeklarasikan `id.osda.lab.osda_lab.MainActivity` (dengan underscore), sedangkan kelas Kotlin sebenarnya berada di `id.osda.lab.osdalab.MainActivity` (tanpa underscore). Android tidak menemukan Activity sehingga aplikasi ditutup sebelum `MainActivity` dibuat — itulah sebabnya handler crash di dalam Activity tidak pernah muncul.

**Perbaikan 1:** `namespace` dan `applicationId` di `app/build.gradle.kts` disamakan dengan paket kode menjadi `id.osda.lab.osdalab`. Manifest dan DEX kini cocok. Rilis `osda-lab-fix-1`.

**Hasil uji `osda-lab-fix-1` di OPPO A60 (CPH2631):** aplikasi **berhasil dibuka**. Tombol dan UI tampil. Namun `startAdvertising`/`startDiscovery` gagal dengan `8032: MISSING_PERMISSION_ACCESS_WIFI_STATE`.

**Perbaikan 2:** manifest ditambah `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, dan `ACCESS_COARSE_LOCATION` (maxSdk 30). Rilis `osda-lab-fix-2`.

**Hasil uji `osda-lab-fix-2` di OPPO A60:** error `8032` hilang. Bluetooth SCAN/CONNECT/ADVERTISE diberikan, tetapi `startDiscovery` masih gagal dengan `8029: MISSING_PERMISSION_NEARBY_WIFI_DEVICES`.

**Perbaikan 3 (sesuai panduan resmi Google):** tambah `NEARBY_WIFI_DEVICES` (minSdk 33, `neverForLocation`), `neverForLocation` pada `BLUETOOTH_SCAN`, dan permintaan runtime yang menyesuaikan API. Rilis `osda-lab-fix-3`. **Belum divalidasi di HP** sampai owner mencoba lagi.

Sumber: https://developers.google.com/nearby/connections/android/get-started

**Hasil uji `osda-lab-fix-3` di OPPO A60 (CPH2631):** izin `NEARBY_WIFI_DEVICES`, `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`, dan `BLUETOOTH_ADVERTISE` diberikan; `startDiscovery` berhasil dengan status `Discovery aktif (P2P_CLUSTER)`. Kapabilitas lokal terbaca: `protocolVersion=1`, `wifiP2p=true`, `wifiAware=false`, `ble=true`, `audio=false`, `backgroundRelayRestricted=true`.

Ini **hanya** membuktikan discovery bisa dimulai pada satu perangkat. Belum ada peer yang ditemukan, belum ada koneksi, dan belum ada transfer data — semua itu memerlukan perangkat Android kedua.

Catatan: `Nearby Connections tersedia` di layar hanya berarti `GoogleApiAvailability` sukses. Itu **bukan** bukti discovery/koneksi berhasil.

Yang ditambahkan di `MainActivity.kt`:

- `Thread.setDefaultUncaughtExceptionHandler` dipasang **segera setelah `super.onCreate`**. Handler menulis timestamp, `Build.VERSION.RELEASE`, `Build.MODEL`, package name, dan stack trace lengkap ke `crash.txt` di `getExternalFilesDir(null)`, juga `Log.e("OSDA_CRASH", ...)`, lalu tetap memanggil handler bawaan.
- Jika `crash.txt` ada ketika aplikasi dibuka, tampil **layar laporan crash**: seluruh isi file di `ScrollView`/`TextView` yang bisa di-scroll, tombol **Salin laporan** (`ClipboardManager`, tanpa izin khusus), dan tombol **Hapus dan lanjut** (menghapus file lalu masuk ke UI normal).
- Pembuatan `NearbyTransport` dibungkus `try/catch` (termasuk `Throwable`, misalnya `NoClassDefFoundError`). Bila gagal, pesan kesalahan ditampilkan di layar dan tombol yang bergantung pada transport dinonaktifkan; Activity tidak dibiarkan mati. Semua akses transport memakai referensi nullable, jadi tidak ada `lateinit` yang dibaca sebelum diisi.
- Sebelum inisialisasi transport dicek `GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this)`. Bila bukan `SUCCESS`, muncul pesan "Google Play Services tidak tersedia — Nearby Connections belum bisa dipakai" dan transport tidak dipaksa berjalan. Ini **bukan klaim** bahwa aplikasi bekerja tanpa Play Services.
- Format OSP v1 dan logika transport **tidak diubah**. `GoogleApiAvailability` tersedia transitif dari `play-services-nearby`; **tidak ada dependency baru**.

### Langkah untuk owner

1. Pasang APK diagnostik ini, timpa APK sebelumnya (`adb install -r` bila HP tersambung, atau pasang manual dari file APK yang dikirim).
2. Buka aplikasi. Jika force close terjadi lagi, **buka aplikasi sekali lagi**.
3. Akan muncul layar **LAPORAN FORCE CLOSE OSDA LAB** berisi seluruh isi `crash.txt`.
4. Tekan **Salin laporan**, lalu tempel/kirimkan ke developer melalui chat. File juga berada di `Android/data/id.osda.lab.osdalab/files/crash.txt` pada penyimpanan internal aplikasi (path tampilan dapat berbeda antar HP). Catatan: path ini berlaku untuk package lama `id.osda.lab.osda_lab`; pada build perbaikan package-nya `id.osda.lab.osdalab`.
5. Tekan **Hapus dan lanjut** untuk melanjutkan ke aplikasi. File akan dibuat ulang bila crash berikutnya terjadi.
6. Alternatif bila HP tersambung ke mesin ini:

   ```bash
   adb logcat -d | grep OSDA_CRASH
   # atau: adb logcat -d -s OSDA_CRASH:E
   ```

### Verifikasi build diagnostik (benar-benar dijalankan)

Dijalankan dari `/root/osda/apps/osda_lab/android`, memakai `~/.gradle/gradle.properties` untuk batas memori lokal (file itu **tidak** disalin ke repository).

| # | Perintah | Hasil asli | Exit code |
| --- | --- | --- | --- |
| 1 | `./gradlew :app:testDebugUnitTest --no-daemon` | `e: ... MainActivity.kt:294:35 'val' cannot be reassigned.` (`ClipboardManager.primaryClip` terbaca sebagai `val`) → `BUILD FAILED in 14s`. Diperbaiki dengan `clipboard.setPrimaryClip(...)`. | 1 |
| 2 | `./gradlew :app:testDebugUnitTest --no-daemon` | `> Task :app:testDebugUnitTest`, `BUILD SUCCESSFUL in 18s`; XML: `tests="7" skipped="0" failures="0" errors="0"` | 0 |
| 3 | `./gradlew :app:assembleDebug --no-daemon` | `> Task :app:assembleDebug`, `BUILD SUCCESSFUL in 11s` | 0 |

Path APK: `/root/osda/apps/osda_lab/android/app/build/outputs/apk/debug/app-debug.apk`

Ukuran: `2955974` byte (2,8 MB). SHA-256: `a431bca30b257cb44fb348ca6ad08ae6895ac1a36dbe40ac70cf4035016724a7`.

Hasil ini hanya membuktikan kompilasi dan 7 unit test JVM. **APK belum dicoba lagi di HP setelah perubahan ini**, jadi status force close masih belum diketahui.

---

## 5. Keterbatasan yang wajib diingat

1. **Belum tervalidasi di perangkat.** Owner melaporkan force close saat aplikasi dibuka; penyebabnya masih belum diketahui sampai laporan `crash.txt`/logcat diterima. Tidak ada bukti discovery/koneksi/transfer antar HP. Kode POC-02/03/04 sudah ada, tetapi statusnya tetap *belum tervalidasi* sampai diukur di dua perangkat.
2. **Belum enkripsi.** Sesuai ADR-0010, kriptografi tidak dibuat sendiri; POC ini tidak menyediakan kerahasiaan/autentikasi. Jangan dipakai untuk data sensitif.
3. **Bukan protobuf final.** Format OSP v1 di sini adalah kodek biner sementara; ADR-0009 masih *proposed*.
4. **Cluster bukan mesh.** `Strategy.P2P_CLUSTER` membantu discovery banyak-ke-banyak, **bukan** routing otomatis, bukan relay multi-hop, dan bukan jaminan jangkauan. POC hanya 1:1.
5. **Foreground only.** Tidak ada foreground service; perilaku saat aplikasi di-background tidak diuji dan tidak diklaim.
6. **Play Services dependency.** Nearby Connections bergantung pada Google Play Services.
7. **Izin INTERNET di manifest.** Diperlukan oleh Google Play Services, **bukan** untuk komunikasi OSDA. Ini **bukan klaim** bahwa aplikasi sudah bebas internet; klaim tersebut harus menunggu pengukuran nyata dengan internet dimatikan.
8. **Jalur real-time belum ada.** Adapter memakai pengiriman reliable (`sendPayload`); audio/PTT (POC-05/06) belum diimplementasikan.
9. Tidak ada dependency di luar daftar yang disetujui: `play-services-nearby:19.5.1` dan `junit:junit:4.13.2` saja. `org.json`, `ByteBuffer`, dan Android framework sudah menjadi bagian platform.

---

## 6. Daftar file yang dibuat

```
apps/osda_lab/
├── README.md                         (dokumen ini)
└── android/
    ├── settings.gradle.kts
    ├── build.gradle.kts
    ├── gradle.properties
    ├── local.properties              (lokal mesin; tidak untuk dicommit)
    ├── .gitignore
    ├── gradlew / gradlew.bat
    ├── gradle/wrapper/gradle-wrapper.jar
    ├── gradle/wrapper/gradle-wrapper.properties
    └── app/
        ├── build.gradle.kts
        ├── src/main/AndroidManifest.xml
        ├── src/main/java/id/osda/lab/osdalab/
        │   ├── OsdaTransport.kt
        │   ├── OsdaEnvelope.kt
        │   ├── NearbyTransport.kt
        │   └── MainActivity.kt       (UI + penulis laporan crash + pemeriksaan Play Services)
        └── src/test/java/id/osda/lab/osdalab/OsdaEnvelopeTest.kt
```

Lihat `../../docs/POC_PLAN.md` untuk kriteria lulus dan `../../docs/STATUS.md` untuk status program.
