# OSDA LAB — Android Native (POC-02/03/04)

**Engineering Prototype — BUKAN produk konsumen.**

OSDA = platform komunikasi offline. Produk utama: **OSDA Radio**. Visi: *Stay Connected. Without Internet.*

Laboratorium ini memvalidasi teknologi **sebelum** diintegrasikan ke OSDA Radio.

| POC | Fokus | Status kode | Status perangkat |
| --- | --- | --- | --- |
| 01 | Environment dan toolchain | Selesai (lihat `../../docs/POC-01-REPORT.md`) | Build APK smoke lulus; HP belum tersambung |
| 02 | Device discovery | Diimplementasikan (advertising + discovery Nearby) | **BELUM DIUJI DI PERANGKAT** |
| 03 | Koneksi P2P | Diimplementasikan (request → accept → status) | **BELUM DIUJI DI PERANGKAT** |
| 04 | Transfer data | Diimplementasikan (envelope OSP sementara) | **BELUM DIUJI DI PERANGKAT** |
| 05–10 | Audio, PTT, keamanan, grup, relay, stabilitas | Belum ada di laboratorium ini | Belum dimulai |

> **Kejujuran hasil:** OPPO A60 **belum tersambung via ADB** dan perangkat Android kedua belum tersedia. Tidak ada klaim "discovery berhasil", "koneksi berhasil", atau angka latency/throughput di dokumen ini. Semua metrik harus diukur, bukan dikira-kira.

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

Artinya: tidak ada perangkat Android yang terhubung. APK **belum pernah dipasang/dijalankan** di OPPO A60 maupun perangkat kedua.

### Pasang ke perangkat (BELUM dilakukan)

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

## 4. Keterbatasan yang wajib diingat

1. **Belum diuji di perangkat.** Tidak ada bukti discovery/koneksi/transfer antar HP. Kode POC-02/03/04 sudah ada, tetapi statusnya tetap *belum tervalidasi* sampai diukur di dua perangkat.
2. **Belum enkripsi.** Sesuai ADR-0010, kriptografi tidak dibuat sendiri; POC ini tidak menyediakan kerahasiaan/autentikasi. Jangan dipakai untuk data sensitif.
3. **Bukan protobuf final.** Format OSP v1 di sini adalah kodek biner sementara; ADR-0009 masih *proposed*.
4. **Cluster bukan mesh.** `Strategy.P2P_CLUSTER` membantu discovery banyak-ke-banyak, **bukan** routing otomatis, bukan relay multi-hop, dan bukan jaminan jangkauan. POC hanya 1:1.
5. **Foreground only.** Tidak ada foreground service; perilaku saat aplikasi di-background tidak diuji dan tidak diklaim.
6. **Play Services dependency.** Nearby Connections bergantung pada Google Play Services.
7. **Izin INTERNET di manifest.** Diperlukan oleh Google Play Services, **bukan** untuk komunikasi OSDA. Ini **bukan klaim** bahwa aplikasi sudah bebas internet; klaim tersebut harus menunggu pengukuran nyata dengan internet dimatikan.
8. **Jalur real-time belum ada.** Adapter memakai pengiriman reliable (`sendPayload`); audio/PTT (POC-05/06) belum diimplementasikan.
9. Tidak ada dependency di luar daftar yang disetujui: `play-services-nearby:19.5.1` dan `junit:junit:4.13.2` saja. `org.json`, `ByteBuffer`, dan Android framework sudah menjadi bagian platform.

---

## 5. Daftar file yang dibuat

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
        │   └── MainActivity.kt
        └── src/test/java/id/osda/lab/osdalab/OsdaEnvelopeTest.kt
```

Lihat `../../docs/POC_PLAN.md` untuk kriteria lulus dan `../../docs/STATUS.md` untuk status program.
