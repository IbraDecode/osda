# OSDA LAB — Android Native (POC-02/03/04/05/06)

**Engineering Prototype — BUKAN produk konsumen.**

OSDA = platform komunikasi offline. Produk utama: **OSDA Radio**. Visi: *Stay Connected. Without Internet.*

Laboratorium ini memvalidasi teknologi **sebelum** diintegrasikan ke OSDA Radio.

| POC | Fokus | Status kode | Status perangkat |
| --- | --- | --- | --- |
| 01 | Environment dan toolchain | Selesai (lihat `../../docs/POC-01-REPORT.md`) | Build APK smoke lulus; OPPO A60 dipasangi APK oleh owner (di luar mesin ini) |
| 02 | Device discovery | Diimplementasikan (advertising + discovery Nearby) | **BERHASIL** — peer ditemukan di 2 Android (2026-11-28) |
| 03 | Koneksi P2P | Diimplementasikan (request → accept → status) | **BERHASIL** — koneksi terbentuk lewat Wi-Fi |
| 04 | Transfer data | Diimplementasikan (envelope OSP sementara) | **BERHASIL TANPA INTERNET** — pesan `halo offline` diterima dalam Mode Pesawat |
| 05 | Audio: fallback PCM 16-bit (jalur utama) + Opus riset | Diimplementasikan (PCM 640 byte/frame, ~32 kB/s, tanpa MediaCodec; gain 2,5x) | **BERHASIL TERDENGAR** di HP lain lewat PCM (`osda-lab-pcm-2`, 2026-11-28). Delay dan volume sedang dituning |
| 06 | Push-to-talk (PTT) + floor control lokal | Diimplementasikan (tombol "TEKAN UNTUK BICARA") | **BERHASIL** — PTT menyalurkan suara ke HP lain lewat PCM; floor control lintas perangkat belum ada |
| 07–10 | Keamanan, grup, relay, stabilitas | Belum ada di laboratorium ini | Belum dimulai |

> **Hasil perangkat (2026-11-28):** setelah perbaikan package name dan izin Nearby, owner menguji dua HP Android: **peer ditemukan, koneksi terbentuk, dan pesan uji diterima lewat Wi-Fi**. Uji pertama masih dengan internet menyala. **Uji ulang dalam Mode Pesawat** (Wi-Fi + Bluetooth tetap aktif, data seluler mati, Wi-Fi tidak terhubung ke router) juga **berhasil**: pesan `halo offline` diterima. Ini adalah bukti nyata pertama untuk klaim *Stay Connected. Without Internet.* — **khusus pertukaran pesan teks dasar**. Belum ada bukti offline untuk audio/PTT, grup, relay, atau background. Belum ada angka latency/throughput/baterai. Enkripsi dan protobuf final juga belum ada.
>
> **Hasil audio `osda-lab-audio-1` (2026-11-28, dari owner):** dua HP saling terhubung,
> PTT ditekan di satu HP, HP lain menerima paket audio (log UI menampilkan
> `Audio dari <id>: seq=950, 55 byte. jitter: antrean=6 late=0 dup=0 gap=0 buang=943`),
> tetapi **suara tidak terdengar sama sekali**. Counter `buang` terus bertambah.
> Artinya transport dan envelope berfungsi; yang belum terbukti adalah decoder/
> playback. `osda-lab-audio-2` adalah build diagnostik untuk mencari tahu kenapa.
>
> **Hasil `osda-lab-audio-diag-1` (OPPO A60 CPH2631):** log UI berulang kali
> menampilkan `dequeueOutputBuffer gagal: IllegalStateException: Invalid to call at
> Released state; only valid in executing state`. Decoder ternyata dibuat ulang
> setiap KONFIG tiba, sehingga ada akses ke codec yang sudah dilepas. Build
> `diag-2` membuat decoder tepat sekali dan mencatat error hanya sekali.
>
> **HASIL TERBARU (2026-11-28, `osda-lab-pcm-2`):** owner mengonfirmasi
> **suara berhasil terdengar di HP lain** melalui jalur PCM 16-bit (tanpa
> MediaCodec). Catatan owner: **delay masih terasa dan volume masih kecil**.
> Jadi POC-05/06 secara fungsional berhasil, tetapi kenyamanan (latency/level)
> sedang dituning. Build saat ini menambah gain PCM 2,5x dan memperpendek
> jitter buffer PCM; **belum ada konfirmasi bahwa delay/volume sudah memuaskan**.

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
       ▲
       └── dipakai juga oleh OsdaAudioEngine untuk envelope VOICE

OsdaAudioEngine.kt  Pipeline audio Opus POC-05/06 (capture → encode → decode → playback)
       │
       ▼
OsdaJitterBuffer.kt  Murni Kotlin/JVM, di-unit-test terpisah (tanpa Android)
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

### Verifikasi build tuning gain PCM (2026-11-28)

Perintah dijalankan dari `/root/osda/apps/osda_lab/android` dengan
`JAVA_HOME`, `ANDROID_HOME`, dan `ANDROID_SDK_ROOT` seperti di atas.

| # | Perintah | Hasil asli | Exit code |
| --- | --- | --- | --- |
| 1 | `./gradlew :app:testDebugUnitTest --no-daemon` (dijalankan ulang dengan `--rerun-tasks` agar benar-benar eksekusi) | `> Task :app:testDebugUnitTest`, `BUILD SUCCESSFUL in 26s`, `24 actionable tasks: 24 executed`. XML: `OsdaAudioTest tests="7" skipped="0" failures="0" errors="0"` dan `OsdaEnvelopeTest tests="7" skipped="0" failures="0" errors="0"` → **14 test, 0 gagal, 0 error** | 0 |
| 2 | `./gradlew :app:assembleDebug --no-daemon` | `> Task :app:assembleDebug`, `BUILD SUCCESSFUL in 12s`, `34 actionable tasks: 3 executed, 31 up-to-date` | 0 |

APK hasil verifikasi: `app/build/outputs/apk/debug/app-debug.apk`

```text
Ukuran: 3008616 byte (~2,9 MB)
SHA-256: a6377e4435caed165fac0827ca68e5136caac2d34e4d3f4c0dc2212d8c552532
```

Satu error kompilasi terjadi selama iterasi (`Function invocation 'statistikDekode()'
expected` pada interpolation string) dan sudah diperbaiki menjadi
`${statistikDekode()}`. Peringatan build yang tersisa hanya peringatan plugin Kotlin
AGP 9; referensi `INFO_OUTPUT_BUFFERS_CHANGED` yang deprecated sudah dihapus.

Ini **hanya** membuktikan kompilasi dan 14 unit test JVM. Suara PCM memang sudah
terdengar di build `osda-lab-pcm-2` menurut owner, tetapi **build gain/jitter ini
belum dicoba**, sehingga delay dan volume belum dinyatakan memuaskan. Opus juga
belum diklaim bekerja — pengujian di OPPO A60 menunjukkan kegagalan (lihat 5.6).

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

## 5. POC-05/06 Audio & PTT — kode ada, BELUM diuji di perangkat

Status jujur: bagian ini hanya **implementasi POC**. Tidak ada satu pun uji audio
atau PTT di HP sampai dokumen ini ditulis. Jangan mengira "build lulus" berarti
suara terdengar. Konfirmasi akhir harus datang dari dua perangkat nyata.

### 5.1 Spesifikasi eksperimen

| Item | Nilai / keputusan |
| --- | --- |
| Codec | Opus melalui `MediaCodec` (`MIMETYPE_AUDIO_OPUS`, API 21+), sesuai ADR-0007 |
| Sample rate | 16000 Hz, mono (`CHANNEL_IN_MONO` / `CHANNEL_OUT_MONO`) |
| Frame | 20 ms = 320 sampel = 640 byte PCM 16-bit |
| Bitrate | 24000 bit/s (~24 kbps), konfigurasi awal eksperimen |
| Arah | Half-duplex PTT; hanya satu pengirim aktif per aplikasi |
| Capture | `AudioRecord` dari MIC → PCM 16-bit → encoder Opus |
| Playback | decoder Opus → `AudioTrack` `MODE_STREAM`, `USAGE_VOICE_COMMUNICATION`, low-latency pada API 26+ |
| Envelope | `OsdaMessageType.VOICE = 4`, `hop_limit = 0`, memakai `sequence_number` dan `timestamp` OSP v1 |
| Jalur audio utama | **PCM 16-bit mentah**, 640 byte/frame, ~32 kB/s (16 kHz × 2 byte) — tanpa MediaCodec |
| Jitter buffer | dua buffer terpisah (PCM dan Opus), masing-masing maksimal 40 frame, usia 120 ms, dedup/urutan menurut `sequence_number` |
| PLC | PLC sederhana: diam maksimal 10 frame (200 ms), lalu berhenti menyisipkan diam; bukan PLC Opus asli |
| Enkripsi | **Tidak ada** (ADR-0010: jangan membuat kriptografi sendiri) |

Tahapan mengikuti ADR-0008 dan sengaja dipisah:
`capture → encode → envelope VOICE → transport → jitter buffer → decode → playback`.

### 5.2 Payload VOICE sementara

Karena protobuf final (ADR-0009) belum diputuskan, payload envelope `VOICE`
mempakai satu byte penanda di awal:

| Byte pertama | Arti |
| --- | --- |
| `1` | `PTT_REQUEST` (PTT ditekan) |
| `2` | `PTT_RELEASE` (PTT dilepas) |
| `3` | konfigurasi decoder: `[3][2 byte panjang csd0][csd0][csd1 opsional]` |
| `16` | paket Opus mentah; sisanya adalah byte packet (kode riset) |
| `17` | frame PCM 16-bit mono 16 kHz, tepat 640 byte (jalur fallback utama) |

`csd0`/`csd1` pada jalur Opus diambil dari `INFO_OUTPUT_FORMAT_CHANGED` encoder.
Pada OPPO A60 nilainya 0 byte, sehingga jalur Opus tidak bisa diandalkan — lihat
5.6. Jalur PCM tidak memakai `csd` sama sekali.

Enkripsi **belum** ada: ini bukan format final dan jangan dipakai untuk data sensitif.

### 5.3 Cara uji dua HP (belum dilakukan di mesin ini)

1. Pasang APK debug yang sama di dua Android (`adb install -r app-debug.apk`).
2. Berikan izin Nearby saat diminta. Jalankan **Mulai Advertising** di HP A dan
   **Mulai Discovery** di HP B, lalu **Hubungkan ke ...** di salah satu HP.
3. Pastikan pesan teks uji masih bisa dikirim diterima — ini mengonfirmasi
   transport lama tidak rusak.
4. Di **kedua HP**, tekan **Uji PCM Lokal** (izin `RECORD_AUDIO` diminta bila
   belum ada). Ini merekam 1 detik dan memutarnya kembali tanpa MediaCodec.
   Baris sukses: `Uji PCM lokal SELESAI: 50 frame → 32000 byte ditulis`.
5. Di HP A, tekan dan tahan **TEKAN UNTUK BICARA**. HP B seharusnya mencatat
   `PTT_REQUEST` dan baris `Mode PCM aktif (640 byte/frame, 32 kB/s)`.
6. Lepaskan tombol → HP B mencatat `PTT_RELEASE`. Selama tombol ditekan, tombol
   dikunci secara lokal (hanya satu pengirim aktif di aplikasi itu).
7. Perhatikan log ringkas penerimaan audio (nomor urut dan ukuran saja; isi audio
   tidak pernah dicetak), `statistikPcm`, dan statistik jitter lokal.
8. Uji ulang dalam Mode Pesawat (Wi-Fi + Bluetooth aktif, data seluler mati)
   hanya **setelah** suara benar-benar terdengar di uji pertama.
9. Catat hasil apa adanya. Jangan menulis "berhasil" bila suara tidak terdengar.

### 5.4 Keterbatasan POC-05/06

- **Sudah diuji sekali di HP, tetapi suara tidak terdengar** (`osda-lab-audio-1`).
  Paket audio masuk, tetapi frame dibuang; kompilasi/test JVM bukan bukti audio.
- **Belum enkripsi** (ADR-0010). Payload Opus dikirim apa adanya.
- **Floor control hanya lokal.** Tidak ada koordinasi antarperangkat, sehingga
  dua HP bisa menekan PTT bersamaan (tabrakan).
- **Jalur masih reliable.** `NearbyTransport` sengaja tidak diubah dan memakai
  `Payload.fromBytes`; ini bisa menambah latency. Jalur real-time belum dibuat.
- **Belum ada angka** latency, jitter nyata, MOS, throughput, atau baterai.
- **Opus gagal di OPPO A60**: `csd0/csd1` = 0 byte dan decoder melempar
  `IllegalStateException: Pending dequeue output buffer request cancelled`
  (lihat 5.6). Jalur utama sekarang PCM mentah; Opus hanya riset dan **tidak
  diklaim bekerja**.
- Kapabilitas `audio` pada HELLO sengaja tetap `false` sampai ada bukti di HP.
- Penanda satu byte adalah format sementara, bukan protobuf final.
- Tombol Advertising/Discovery/Kirim tidak diubah: mereka tetap meminta hanya
  izin Nearby. `RECORD_AUDIO` diminta terpisah saat PTT.

### 5.5 Diagnosa audio tidak terdengar (build `osda-lab-audio-2`)

Build ini **hanya diagnostik**. Perubahan utama:

1. Decoder Opus **tidak dibuat lagi di `onCreate`**. `OsdaAudioEngine`
   mengumpulkan `csd0/csd1` lebih dulu, lalu thread playback membuat decoder baru
   dengan `format.setByteBuffer("csd0", ...)` sebelum `configure()`/`start()`.
   Bila `csd0` belum tiba, engine menunggu; bila audio sudah mengantre lebih dari
   2 detik tanpa `csd0`, engine tetap mencoba decoder tanpa csd dan menulis
   `Fallback: decoder dibuat tanpa csd0 ...` ke layar supaya jelas.
   Thread lain tidak pernah membaca/menyuntik decoder yang sedang berjalan.
2. Log tambahan di layar HP (tanpa logcat):
   - `Encoder Opus siap, csd0=N byte`
   - `AudioTrack siap: state=... playState=... mode=STREAM volume=1f minBuffer=...`
   - `Konfigurasi Opus diterima: csd0=N byte`
   - `Decoder Opus siap, csd0=ada (N byte)` / `csd0=tiada`
   - `Dekode: masuk=N, PCM ditulis=N, decoder gagal=N` tiap 50 frame
   - Baris error memuat `javaClass.simpleName` dan `message` apa adanya.
3. Counter `Dekode` menjawab pertanyaan penting: bila `masuk` tetap 0 sementara
   `buang` bertambah, frame tidak pernah sampai ke decoder. Bila `masuk` naik
   tetapi `PCM ditulis` tetap 0, decoder menerima packet tapi tidak menghasilkan
   PCM (kemungkinan csd/format Opus bermasalah).
4. `AudioTrack` kini memakai `MODE_STREAM`, `setVolume(1f)`, `play()`, dan
   state/playState-nya ditulis ke layar.
5. **Perbaikan `released state` (build `osda-lab-audio-diag-2`):** hasil uji
   `osda-lab-audio-diag-1` di OPPO A60 menunjukkan pengulangan
   `dequeueOutputBuffer gagal: IllegalStateException: Invalid to call at Released state`.
   Penyebabnya: decoder dibuat ulang setiap kali `csd0` berubah (KONFIG dikirim
   ulang tiap PTT), sehingga ada akses ke codec yang sudah di-`release`.
   Sekarang decoder dibuat **tepat sekali** dan tidak pernah dibuat ulang atau
   di-release selama playback berjalan, walaupun `csd0` berubah; `csdDigunakan`
   hanya dipakai untuk log. Bila decoder tidak sehat, `drainDecoder` mengembalikan
   sinyal `false`, loop playback berhenti aman, dan error dicatat **sekali**
   (`Decoder ... gagal (dicatat sekali): ...`) — tidak lagi membanjiri layar.
   Perbaikan ini **sudah dicoba dibangun, tetapi BELUM dikonfirmasi terdengar di HP**.

#### Langkah uji yang diminta owner

1. Pasang APK diagnostik ini di **kedua** HP.
2. Di **setiap HP**, tekan **Uji Speaker**. Seharusnya terdengar nada 440 Hz
   sekitar 1 detik. Lihat baris `AudioTrack siap: ... playState=3 ... usage=MEDIA ...` dan
   `Uji speaker selesai: 16000 sampel ...`.
   - Bila nada **tidak** terdengar di salah satu HP, masalahnya ada di speaker/
     volume perangkat, bukan di Opus atau jaringan.
3. Di **setiap HP**, tekan **Uji Opus Lokal** (merekam ~1 detik, encode+decode
   Opus di HP yang sama, lalu diputar kembali). Perhatikan baris:
   `Uji Opus lokal: N packet, csd0=M byte, csd1=K byte` lalu
   `Uji Opus lokal SELESAI: ... frame PCM ...`.
   - Bila muncul `Uji Opus lokal GAGAL: <NamaException>: <pesan>`, berarti
     `MediaCodec` Opus tidak tersedia/ gagal di perangkat itu — catat persis
     nama exception dan pesannya.
   - Bila suara masih tidak terdengar padahal `Uji Speaker` berhasil, masalahnya
     di codec/config Opus, bukan speaker.
4. Ulangi uji PTT dua HP seperti biasa. Amati baris `Decoder Opus siap`,
   `Dekode: masuk=..., PCM ditulis=..., decoder gagal=...`, dan `statistikJitter`.
5. Kirim **screenshot log UI** yang berisi baris-baris di atas, terutama:
   `Decoder Opus siap`, `Dekode: ...`, atau baris error apa pun. Sertakan model HP
   dan versi Android. Jangan kirim hanya "tidak terdengar" tanpa baris ini.

Catatan: uji lokal memakai mikrofon dan speaker HP yang sama, jadi jangan
menekan PTT bersamaan (uji lokal dibatalkan bila PTT aktif).

### 5.6 Fallback PCM 16-bit — jalur utama POC-05/06

Debug Opus **dihentikan**. Hasil uji `osda-lab-audio-diag-1` di OPPO A60
CPH2631:

```text
Uji Opus lokal: 49 packet, csd0=0 byte, csd1=0 byte.
Uji Opus lokal: perangkat tidak memberi csd0; memakai OpusHead sintetis.
Uji Opus lokal GAGAL: IllegalStateException: Pending dequeue output buffer request cancelled
```

Artinya `MediaCodec` Opus tidak bisa diandalkan di perangkat ini, walaupun
header OpusHead/OpusTags sudah disusun manual sesuai spesifikasi. Opus tetap
disimpan sebagai **kode riset**, tetapi bukan satu-satunya jalur.

| Aspek | Nilai fallback PCM |
| --- | --- |
| Penanda payload | `17` (`OsdaVoice.PCM`) |
| Format | PCM 16-bit signed, mono, 16000 Hz (tanpa kompresi) |
| Frame | 320 sampel = **640 byte** = 20 ms |
| Laju data | **~32 kB/s** (640 byte × 50 frame/detik), belum termasuk header envelope |
| Codec | Tidak ada `MediaCodec` — `AudioRecord` → envelope → `AudioTrack` |
| Jitter buffer | `jitterPcm` terpisah dari buffer Opus |

Perubahan implementasi:

1. `loopTangkap` mengirim `OsdaVoice.framePcm(pcm)` tiap frame dan mencatat
   **sekali**: `Mode PCM aktif (640 byte/frame, 32 kB/s)`. Konstanta
   `KIRIM_OPUS_JUGA = false` membuat encoder Opus tidak dipakai pada jalur PTT;
   bila diubah menjadi `true`, PCM tetap dikirim lebih dulu.
2. `enqueueVoicePacket` memisah penanda `17` ke `jitterPcm` dan penanda `16`
   ke buffer Opus, sehingga nomor urut dan PLC tidak saling mengganggu.
3. `loopPutar` menulis frame PCM **langsung ke AudioTrack** sebelum masuk ke
   logika decoder. Bila jalur Opus tidak sehat, hanya jalur Opus yang dimatikan;
   PCM tetap diputar.
4. Tombol **Uji PCM Lokal** merekam 50 frame, memutarnya kembali tanpa
   MediaCodec, dan menulis `Uji PCM lokal SELESAI: 50 frame → 32000 byte ditulis`.
   Ini uji yang paling mungkin membuktikan jalur audio di HP.

**Ini adalah POC, bukan produk final.** PCM tidak dikompresi (~32 kB/s), belum
enkripsi, dan memakai jalur reliable Nearby. Build `osda-lab-pcm-2` sudah
dibuktikan terdengar oleh owner, tetapi delay/volume belum memuaskan.

### 5.7 Tuning gain dan jitter PCM (build saat ini)

- **Gain perangkat lunak default 2,5x** diterapkan pada setiap sampel PCM yang
  diterima, sebelum `AudioTrack.write`. Sampel 16-bit little-endian dibaca,
  dikalikan gain, lalu **di-clamp** ke `Short.MIN_VALUE..Short.MAX_VALUE`
  (`-32768..32767`) supaya tidak overflow/distorsi.
- `aturGainPCM(nilai)` membatasi nilai ke rentang **1,0x..6,0x** dan menulis
  `Gain PCM diubah menjadi Xx` ke log UI. `gainPCM()` mengembalikan nilai aktif.
- Di UI ada dua tombol kecil **Volume −** dan **Volume +** (langkah 0,5x) di
  dekat **Uji PCM Lokal**. Owner bisa mencari level nyaman **tanpa rebuild**.
  Tombol ini tidak menyentuh izin maupun alur Advertising/Discovery/Kirim/PTT.
- Jitter buffer PCM diperkecil jadi **20 frame / 60 ms** (dulu 40 / 120 ms)
  untuk mengurangi buffered delay. Buffer Opus untuk riset **tidak diubah**.
- Log berkala tiap ~100 frame: `PCM: ditulis=... byte, gain=..., antrean=...`.
  Bila `antrean` terus naik, berarti paket menumpuk dan delay bertambah.
- `KIRIM_OPUS_JUGA` tetap `false`; Opus tidak dipakai pada jalur PTT.

Keterbatasan yang masih berlaku: jalur reliable Nearby masih menambah latency;
Opus belum bekerja di OPPO A60; PCM ~32 kB/s dan belum enkripsi. **Delay dan
volume belum dinyatakan memuaskan** — penilaian akhir ada di owner setelah
mencoba build ini.

---

## 6. Keterbatasan yang wajib diingat

1. **Status perangkat harus dibaca per POC.** POC-02/03/04 sudah terbukti di dua HP (termasuk Mode Pesawat). POC-05/06 **berhasil terdengar** lewat PCM (`osda-lab-pcm-2`), tetapi delay/volume sedang dituning dan build gain ini belum dicoba owner. Force close lama sudah teratasi (lihat bagian 4).
2. **Belum enkripsi.** Sesuai ADR-0010, kriptografi tidak dibuat sendiri; POC ini tidak menyediakan kerahasiaan/autentikasi. Jangan dipakai untuk data sensitif.
3. **Bukan protobuf final.** Format OSP v1 di sini adalah kodek biner sementara; ADR-0009 masih *proposed*.
4. **Cluster bukan mesh.** `Strategy.P2P_CLUSTER` membantu discovery banyak-ke-banyak, **bukan** routing otomatis, bukan relay multi-hop, dan bukan jaminan jangkauan. POC hanya 1:1.
5. **Foreground only.** Tidak ada foreground service; perilaku saat aplikasi di-background tidak diuji dan tidak diklaim.
6. **Play Services dependency.** Nearby Connections bergantung pada Google Play Services.
7. **Izin INTERNET di manifest.** Diperlukan oleh Google Play Services, **bukan** untuk komunikasi OSDA. Ini **bukan klaim** bahwa aplikasi sudah bebas internet; klaim tersebut harus menunggu pengukuran nyata dengan internet dimatikan.
8. **Audio/PTT memakai jalur reliable yang sama.** Adapter tidak diubah dan tetap memakai `Payload.fromBytes`; jalur real-time belum ada, belum ada angka latency nyata, dan jalur ini masih menambah delay. PCM ~32 kB/s belum enkripsi; Opus belum bekerja di OPPO A60.
9. Tidak ada dependency di luar daftar yang disetujui: `play-services-nearby:19.5.1` dan `junit:junit:4.13.2` saja. `org.json`, `ByteBuffer`, dan Android framework sudah menjadi bagian platform.

---

## 7. Daftar file yang dibuat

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
        │   ├── OsdaEnvelope.kt       (VOICE = 4 ditambahkan)
        │   ├── NearbyTransport.kt    (TIDAK diubah; transport yang sudah terbukti)
        │   ├── MainActivity.kt       (UI + izin + tombol PTT + penulis laporan crash)
        │   ├── OsdaJitterBuffer.kt   (murni Kotlin; urutan, dedup, PLC sederhana)
        │   └── OsdaAudioEngine.kt    (AudioRecord/MediaCodec/AudioTrack, POC-05/06)
        └── src/test/java/id/osda/lab/osdalab/
            ├── OsdaEnvelopeTest.kt   (7 test lama, tetap lulus)
            └── OsdaAudioTest.kt      (7 test jitter buffer, JVM murni)
```

Lihat `../../docs/POC_PLAN.md` untuk kriteria lulus dan `../../docs/STATUS.md` untuk status program.
