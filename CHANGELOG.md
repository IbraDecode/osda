# Changelog

Semua perubahan signifikan dicatat di sini. Format mengikuti prinsip *Keep a Changelog*.

## [Unreleased]

### Ditambahkan

- Fondasi repository OSDA: README, arsitektur sistem, PRD, roadmap, direktif rekayasa, dan threat model.
- 15 Architecture Decision Record (ADR-001 sampai ADR-015).
- Spesifikasi awal OSDA Protocol v1, transport, audio, keamanan, dan kompatibilitas.
- Dokumen riset hardware OPPO A60, konektivitas, alternatif topologi, kelayakan, dan rencana benchmark.
- Rencana POC-01 sampai POC-10 untuk OSDA LAB.
- Struktur tim rekayasa AI dan alur kolaborasi.
- Workflow CI dasar untuk validasi dokumentasi dan struktur repository.
- Template issue, pull request, dan pelaporan keamanan.

### Ditambahkan (POC-02/03/04 — kode, belum diuji perangkat)

- Aplikasi native Android `apps/osda_lab` dengan Gradle Kotlin DSL murni (AGP 9.3.1, Kotlin 2.4.20, Nearby Connections 19.5.1).
- `OsdaTransport` sebagai antarmuka vendor-agnostic dan `NearbyTransport` sebagai adapter.
- `OsdaEnvelope` — kodek OSP v1 sementara, murni Kotlin/JVM, dengan validasi dan deduplikasi.
- `MainActivity` laboratorium untuk advertising, discovery, koneksi, dan pengiriman pesan uji.
- 7 unit test JVM untuk kodek; verifikasi independen: `BUILD SUCCESSFUL`, 7/7 lulus, APK debug 2,8 MB.
- Workflow `.github/workflows/android-lab.yml` untuk unit test dan build APK di CI (tanpa uji perangkat).

### Dieksekusi (POC-01, sebagian)

- Paket dasar AlmaLinux 9.7 dipasang lewat `dnf`; `curl-minimal` dipertahankan dan paket `android-tools` dihapus untuk menghindari dua binary ADB.
- Flutter 3.50.1 / Dart 3.14.0 dipasang di `/opt/flutter`, telemetri dimatikan.
- Android SDK command-line tools, platform-tools 37.0.3, platform android-36, dan build-tools 36.1.0 dipasang di `/opt/android-sdk`.
- Environment permanen ditulis di `/etc/profile.d/osda-env.sh`.
- Prosedur reproducible dicatat di `tools/scripts/setup-env-almalinux.sh`.
- APK debug smoke test berhasil dibangun (exit 0, 151 MB) dengan penyesuaian memori untuk mesin 2 GB.
- Laporan hasil dicatat di `docs/POC-01-REPORT.md`.

### Ditambahkan (diagnosa force close)

- Penanganan exception global di `MainActivity` yang menulis `crash.txt` dan logcat dengan tag `OSDA_CRASH`.
- Layar laporan crash di aplikasi dengan tombol "Salin laporan" dan "Hapus dan lanjut".
- Pemeriksaan awal Google Play Services dan penanganan kegagalan inisialisasi `NearbyTransport` tanpa menutup Activity.
- APK diagnostik berhasil dibangun: 2.955.974 byte, SHA-256 `a431bca30b257cb44fb348ca6ad08ae6895ac1a36dbe40ac70cf4035016724a7`. Penyebab crash **belum diketahui** sampai laporan diterima.

### Diperbaiki

- **Akar force close OSDA LAB:** `namespace`/`applicationId` disamakan dengan paket kode (`id.osda.lab.osdalab`). Sebelumnya manifest menunjuk `id.osda.lab.osda_lab.MainActivity`, sehingga Activity tidak pernah ditemukan dan aplikasi langsung tertutup sebelum UI. Owner mengonfirmasi `osda-lab-fix-1` berhasil dibuka di OPPO A60 (CPH2631).
- **Izin Wi-Fi untuk Nearby:** ditambah `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, dan `ACCESS_COARSE_LOCATION` (maxSdk 30) setelah uji `fix-1` menunjukkan `8032 MISSING_PERMISSION_ACCESS_WIFI_STATE` saat advertising/discovery.
- **Izin perangkat di sekitar:** ditambah `NEARBY_WIFI_DEVICES` (minSdk 33, `neverForLocation`) dan permintaan runtime sesuai API setelah uji `fix-2` menunjukkan `8029 MISSING_PERMISSION_NEARBY_WIFI_DEVICES` di Android 14. Sumber: panduan resmi Google Nearby Connections.
- Branch protection `main` diaktifkan dengan status check `validasi-dokumentasi` dan `unit-test-dan-build`.
- Konfigurasi memori Gradle dipisahkan: batas `MaxMetaspaceSize` hanya di file pengguna lokal (`~/.gradle/gradle.properties`), tidak di repository, karena menyebabkan `OutOfMemoryError: Metaspace` pada CI runner. Workflow `android-lab.yml` sukses pada commit `0526fe1`.

### Divalidasi di perangkat

- OPPO A60 (CPH2631, Android 14): aplikasi terbuka, semua izin Nearby diberikan, dan `startDiscovery` berhasil dengan `Strategy.P2P_CLUSTER`.
- Kapabilitas lokal terbaca: protokol v1, Wi-Fi P2P tersedia, Wi-Fi Aware tidak tersedia, BLE tersedia, audio belum ada, background relay terbatas.
- **2026-11-28:** uji dua Android oleh owner — **peer ditemukan, koneksi terbentuk, pesan uji diterima lewat Wi-Fi**. POC-02/03/04 dinyatakan berhasil di perangkat.
- **2026-11-28 (uji ulang):** Mode Pesawat, data seluler mati, Wi-Fi tidak terhubung router, Bluetooth/Wi-Fi aktif → **peer ketemu, connected, pesan `halo offline` diterima**. Ini bukti nyata pertama klaim komunikasi tanpa internet untuk pesan teks dasar.
- Belum ada pengukuran latency/throughput/baterai, dan belum ada bukti offline untuk audio/PTT, grup, relay, atau background.

### Ditambahkan (POC-05/06 — kode, belum diuji audio)

- `OsdaAudioEngine`: pipeline Opus via MediaCodec, AudioRecord 16 kHz mono 20 ms, jitter buffer, dan AudioTrack low-latency.
- `OsdaJitterBuffer` murni Kotlin dengan dedup, urutan, dan counter late/drop/gap.
- Tombol PTT "TEKAN UNTUK BICARA" dengan floor control lokal dan izin `RECORD_AUDIO`.
- 7 unit test jitter buffer; total 14 unit test JVM lulus. APK `osda-lab-audio-1` berhasil dibangun.

### Divalidasi di perangkat — audio/PTT

- Jalur fallback PCM 16-bit 16 kHz mono (640 byte/frame) berhasil mengirim suara PTT dari satu HP ke HP lain; owner mengonfirmasi suara terdengar.
- MediaCodec Opus di OPPO A60 gagal (`csd0=0 byte`, `Pending dequeue output buffer request cancelled`) — tetap sebagai riset, tidak diklaim bekerja.
- Catatan kualitas dari owner: delay terasa dan volume kecil; tuning gain/buffer sedang dikerjakan.

### Belum dilakukan

- Implementasi kode aplikasi OSDA.
- Koneksi dan pengujian OPPO A60 melalui ADB (`adb devices` masih kosong).
- Pengujian dua perangkat, PTT, audio, dan mesh.
- Validasi merek dagang OSDA secara hukum.

---

Catatan: entri di atas menggambarkan isi repository pada saat inisialisasi, bukan hasil rilis produksi.
