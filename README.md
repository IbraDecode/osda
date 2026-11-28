# OSDA

**Offline Communication Platform**
**Stay Connected. Without Internet.**

OSDA adalah platform komunikasi lokal yang memungkinkan perangkat berdekatan saling berkomunikasi **tanpa koneksi internet**, tanpa akun online, dan tanpa bergantung pada satu vendor jaringan. Produk utamanya adalah **OSDA Radio** (komunikasi suara push-to-talk). Protokol, engine, dan aplikasinya dirancang sebagai satu ekosistem — bukan sekadar demonstrasi walkie-talkie.

> **Status saat ini: Phase 0 — Research & Architecture Baseline.**
> Implementasi aktual **belum dimulai**. Belum ada pengujian perangkat yang dijalankan, belum ada angka performa yang diukur, dan belum ada klaim kompatibilitas lintas platform yang tervalidasi. Lihat [docs/STATUS.md](docs/STATUS.md) untuk papan status yang jujur.

**Repository resmi**

| Repository | Visibilitas | Isi |
| --- | --- | --- |
| [`IbraDecode/osda`](https://github.com/IbraDecode/osda) | Publik | Open core, spesifikasi, riset, dokumentasi, OSDA LAB |
| [`IbraDecode/osda-app`](https://github.com/IbraDecode/osda-app) | Privat | Aplikasi resmi & komponen proprietary (masih kosong) |

Backlog kerja tercatat sebagai 14 GitHub Issue `OSDA-001` sampai `OSDA-014` di repository `osda`.

---

## Identitas OSDA

OSDA adalah nama brand final. OSDA tidak dipaksa menjadi singkatan.

| Komponen | Peran |
| --- | --- |
| **OSDA Radio** | Produk utama — komunikasi suara offline |
| **OSDA Chat** | Pesan dan file offline |
| **OSDA Locate** | Berbagi lokasi lokal |
| **OSDA Network** | Perangkat, koneksi, dan diagnostik jaringan |
| **OSDA Core** | Engine komunikasi bersama |
| **OSDA Mesh** | Routing dan relay terdesentralisasi |
| **OSDA Protocol** | Spesifikasi pesan, routing, discovery, dan interoperabilitas |
| **OSDA SDK** | Toolkit untuk pengembang |

Pada tahap awal, seluruh fitur tetap berada dalam **satu aplikasi**, dengan komponen internal yang modular. Kita tidak membuat tujuh aplikasi terpisah.

---

## Keputusan arsitektur ringkas

| Area | Keputusan | Status |
| --- | --- | --- |
| Brand | OSDA | Final |
| Produk utama | OSDA Radio | Final |
| Platform | Android + iOS (bertahap) | Android-first |
| UI | Flutter | Accepted |
| Native Android | Kotlin | Accepted |
| Native iOS | Swift | Future |
| Shared core | Rust | Deferred |
| Transport awal | Nearby Connections | POC |
| Native networking | Wi-Fi Direct / Wi-Fi Aware | Research |
| Apple networking | Network Framework | Future |
| Audio codec | Opus | Accepted |
| Serialisasi | Protocol Buffers | Proposed |
| Penyimpanan | SQLite | Accepted |
| Keamanan | End-to-end encryption | Accepted |
| Protokol | OSDA Protocol v1 | Draft |
| Mesh | OSDA Mesh Engine kustom | Research |
| Backend | Tidak wajib untuk fungsi offline | Accepted |
| Akun | Opsional, bukan persyaratan | Accepted |

Keputusan lengkap dan alasannya ada di [docs/adr/](docs/adr/). Ringkasan riset ada di [docs/RESEARCH_DOSSIER.md](docs/RESEARCH_DOSSIER.md).

**Satu prinsip yang tidak bisa ditawar:** OSDA harus tetap berfungsi sebagai aplikasi komunikasi offline **walaupun fitur mesh belum tersedia**. Keberhasilan produk tidak boleh bergantung pada keberhasilan mesh.

---

## Environment pengembangan aktual

Data ini hasil pemeriksaan langsung di mesin kerja, bukan asumsi dari contoh dokumentasi:

| Item | Kondisi nyata |
| --- | --- |
| Sistem operasi | **AlmaLinux 9.7** (bukan Ubuntu/Debian) |
| Arsitektur | x86_64 |
| Git | 2.47.3 |
| GitHub CLI | 2.103.3, terautentikasi sebagai `IbraDecode` |
| Identitas Git | Ibra Ramdan `<ibradecode@gmail.com>` |
| Flutter / Dart | Belum terdeteksi |
| Java / JDK | Belum terdeteksi |
| Android SDK / adb / sdkmanager | Belum terdeteksi |
| Perangkat uji utama | OPPO A60 (CPH2631), Android 14 / ColorOS 14 |
| Status ADB OPPO A60 | Belum tersambung / belum diverifikasi |
| iPhone | Belum tersedia |
| macOS + Xcode | Tidak ada — build & signing iOS belum memungkinkan |

Karena distro-nya AlmaLinux, semua perintah instalasi memakai **`dnf`**, bukan `apt`. Detailnya ada di [docs/POC_PLAN.md](docs/POC_PLAN.md) dan [research/hardware/oppo-a60.md](research/hardware/oppo-a60.md).

---

## Prioritas saat ini

Kita **tidak** memulai dari aplikasi lengkap. Milestone pertama adalah **OSDA LAB — POC-01** dan seterusnya:

1. Environment Linux terbukti bisa membangun APK.
2. OPPO A60 terdeteksi melalui `adb devices`.
3. Dua perangkat Android saling menemukan.
4. Koneksi P2P berhasil.
5. Pertukaran data berhasil tanpa internet.
6. Identitas peer terverifikasi.
7. Transmisi audio tervalidasi.
8. PTT berhasil saat aplikasi di foreground.

Lihat [docs/POC_PLAN.md](docs/POC_PLAN.md) untuk kriteria lulus setiap POC, [docs/POC-01-REPORT.md](docs/POC-01-REPORT.md) untuk hasil eksekusi pertama, dan [apps/osda_lab/README.md](apps/osda_lab/README.md) untuk posisi aplikasi laboratorium.

**Hasil POC-01 sejauh ini:** toolchain Flutter 3.50.1 + JDK 17 + Android SDK 36 terpasang di AlmaLinux 9.7 dan APK debug smoke test berhasil dibangun. OPPO A60 belum tersambung via ADB, jadi pemasangan dan pengujian perangkat **belum** dilakukan.

**Kode POC-02/03/04 sudah tersedia** di [`apps/osda_lab`](apps/osda_lab/README.md): adapter Nearby Connections di balik antarmuka transport OSDA, kodek OSP v1 sementara, UI laboratorium, dan 7 unit test JVM yang lulus.

**Bukti perangkat pertama (2026-11-28):** pada dua HP Android, peer ditemukan, koneksi terbentuk, dan pesan teks diterima lewat Wi-Fi. Uji ulang dalam **Mode Pesawat** (data mati, Wi-Fi tidak ke router, Bluetooth/Wi-Fi aktif) juga berhasil — pesan `halo offline` diterima.

**PTT juga berhasil:** suara dari satu HP terdengar di HP lain lewat jalur fallback PCM 16-bit. Owner melaporkan delay dan volume kecil, jadi kualitas sedang dituning. Opus via `MediaCodec` belum bekerja di OPPO A60 dan tidak diklaim. Grup, relay mesh, background operation, dan angka performa **belum** dibuktikan.

---

## Struktur repository

```text
osda/
├── apps/            # osda_mobile (produk, private) + osda_lab (POC, public)
├── packages/        # paket Dart bersama
├── native/          # adapter Kotlin & Swift
├── specifications/  # OSDA Protocol, transport, audio, security, compatibility
├── research/        # hardware, konektivitas, benchmark, alternatif, kelayakan
├── tests/           # unit, integrasi, interoperabilitas, audio, jaringan, keamanan
├── tools/           # skrip, generator, benchmark
├── docs/            # PRD, arsitektur, roadmap, threat model, ADR, direktif
└── .github/         # workflow CI, template issue & PR
```

Folder `crates/` sengaja **belum dibuat**. Rust ditunda sampai kebutuhan shared core terbukti (ADR-015). Kita tidak membuat paket kosong yang hanya mempersulit build.

---

## Strategi sumber terbuka

| Lapisan | Status | Lisensi usulan |
| --- | --- | --- |
| Spesifikasi protokol | Publik | Apache-2.0 |
| Core SDK & abstraksi transport | Publik | Apache-2.0 |
| Riset & dokumentasi | Publik | CC BY 4.0 |
| Aplikasi OSDA Radio resmi | Private | Proprietary |
| Tooling internal | Private | Proprietary |

Repository ini (`osda`) adalah **open core**. Kode aplikasi resmi yang bersifat proprietary disimpan terpisah di `osda-app` (private). Lihat [ADR-0013](docs/adr/0013-source-strategy.md).

---

## Dokumen utama

| Dokumen | Isi |
| --- | --- |
| [PRD](docs/PRD.md) | Product Requirements Document |
| [Arsitektur sistem](docs/ARCHITECTURE.md) | Layer, modul, dan batas tanggung jawab |
| [Roadmap](docs/ROADMAP.md) | Phase 0–8 dan backlog |
| [Spesifikasi protokol v1](specifications/protocol/v1-envelope.md) | Envelope dan aturan kompatibilitas |
| [Spesifikasi transport](specifications/transport/README.md) | Abstraksi & negosiasi kapabilitas |
| [Spesifikasi audio](specifications/audio/README.md) | Pipeline Opus & PTT |
| [Threat model](docs/SECURITY.md) | Keamanan & mitigasi risiko |
| [Direktif rekayasa](docs/ENGINEERING_DIRECTIVE.md) | Aturan kerja agent & manusia |
| [Tim AI](docs/AI_TEAM.md) | Pembagian peran agent |
| [Status](docs/STATUS.md) | Papan status jujur |
| [Kontribusi](CONTRIBUTING.md) | Alur kerja, branch, PR |

---

## Aturan penting untuk siapa pun yang berkontribusi (termasuk AI agent)

1. Baca direktif rekayasa dan ADR yang relevan sebelum menulis kode.
2. Kerjakan hanya modul yang menjadi tanggung jawabmu.
3. Jangan mengklaim tes lulus tanpa benar-benar menjalankannya.
4. Jangan mengarang angka benchmark.
5. Jangan menambah teknologi baru tanpa ADR baru.
6. Jangan log kunci privat, identitas sensitif, atau isi pesan.
7. Kirim perubahan lewat branch dan pull request yang bisa ditinjau.

---

## Lisensi

Spesifikasi, core SDK, dan dokumentasi publik menggunakan **Apache-2.0** untuk kode dan **CC BY 4.0** untuk dokumentasi. Lisensi tiap dependency harus diperiksa secara terpisah sebelum didistribusikan. Lihat [LICENSE](LICENSE) dan [SECURITY.md](SECURITY.md).

---

**OSDA — Stay Connected. Without Internet.**
