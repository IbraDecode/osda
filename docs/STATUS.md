# STATUS — Papan Status OSDA (Jujur)

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Live — diperbarui sesuai kenyataan |
| Terakhir diperbarui | 2026-11-27 |

> **Aturan papan ini:** status menunjukkan apa yang benar-benar ada, bukan apa yang direncanakan. Tidak ada hasil tes, benchmark, atau klaim kompatibilitas yang ditulis tanpa bukti yang dapat direproduksi. Baca [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md) sebelum mengubah status.

---

## 1. Papan status area

| Area | Status | Artefak / bukti | Catatan |
| --- | --- | --- | --- |
| Product vision | **Defined** | [PRD.md](PRD.md) | Visi dan tagline final; batasan keselamatan tercatat |
| PRD | **Drafted** | [PRD.md](PRD.md) | Menunggu tinjauan owner, Architect, Security |
| Architecture | **Proposed** | [ADR](adr/README.md), [ARCHITECTURE.md](ARCHITECTURE.md) | Belum ada validasi implementasi |
| ADR | **15 decisions** | [ADR README](adr/README.md) | 001–015; sebagian Accepted, POC, Research, Proposed, Future, Deferred |
| Hardware analysis | **Researched** | [RESEARCH_DOSSIER.md](RESEARCH_DOSSIER.md) | Analisis literatur OPPO A60/iOS; pengujian perangkat belum |
| Repo structure | **Defined** | `README.md` struktur direktori | Folder ada; repo GitHub sudah dibuat dan di-push |
| AI team | **Defined** | [AI_TEAM.md](AI_TEAM.md) | 10 agen + Project Owner; aturan kolaborasi disepakati |
| POC plan | **Defined** | [POC_PLAN.md](POC_PLAN.md), [POC-01-REPORT.md](POC-01-REPORT.md) | POC-01..10; POC-01 **sebagian** — build APK lulus, perangkat belum |
| Source strategy | **Implemented (partial)** | [ADR-0013](adr/0013-source-strategy.md), `README.md` | `IbraDecode/osda` publik (open core) dan `IbraDecode/osda-app` privat sudah dibuat |
| Actual implementation | **POC code ready** | [OSDA LAB](../apps/osda_lab/README.md) | Kode discovery/koneksi/transfer (POC-02/03/04) ada; 7 unit test JVM lulus; APK lab 2,8 MB |
| Hardware validation | **POC-02/03/04 BERHASIL, termasuk TANPA INTERNET** | [OSDA LAB](../apps/osda_lab/README.md) | Uji pertama dengan internet menyala: peer ditemukan, connected, pesan diterima lewat Wi-Fi. **Uji ulang Mode Pesawat (Wi-Fi + Bluetooth aktif, data mati, Wi-Fi tidak ke router): peer ketemu, connected, pesan `halo offline` diterima.** Ini bukti nyata pertama klaim "Stay Connected. Without Internet." |
| iPhone | **Belum tersedia** | — | Validasi lintas platform masih tertunda |

Ringkasan: dokumentasi, keputusan, toolchain, dan kode POC sudah ada. **Komunikasi pesan dua perangkat tanpa internet sudah terbukti di perangkat nyata.** Belum ada bukti untuk audio/PTT, grup, relay mesh, background operation, atau angka performa terukur.

---

## 2. Environment aktual (hasil pemeriksaan, bukan asumsi)

| Item | Kondisi nyata |
| --- | --- |
| Sistem operasi | **AlmaLinux 9.7**, x86_64 — gunakan `dnf`, bukan `apt` |
| Git | 2.47.3 |
| GitHub CLI | 2.103.3, login sebagai **IbraDecode** |
| Identitas Git | Ibra Ramdan `<ibradecode@gmail.com>` |
| Flutter / Dart | **3.50.1 / 3.14.0** di `/opt/flutter` (telemetri dimatikan) |
| Java / JDK | **OpenJDK 17.0.21.1 LTS** |
| Android SDK / `adb` / `sdkmanager` | **Terpasang** di `/opt/android-sdk`: platform-tools 37.0.3, platform android-36, build-tools 36.1.0 |
| VS Code / Android Studio | Belum terdeteksi (bukan prasyarat build via CLI) |
| OPPO A60 (Android 14 / ColorOS 14) | Belum tersambung via ADB |
| iPhone | Belum tersedia |
| macOS + Xcode | Tidak ada; build/signing iOS native belum memungkinkan |
| Repository GitHub | `IbraDecode/osda` (**publik**) dan `IbraDecode/osda-app` (**privat**), branch `main` terhubung via `origin` |
| Backlog GitHub | 14 issue OSDA-001..014 dengan label prioritas P0–P3 sudah dibuat |
| Validasi dokumen lokal | `bash tools/scripts/check-docs.sh` lolos — **bukan** bukti build atau tes perangkat |
| GitHub Actions | `docs-check.yml` **berhasil**; `android-lab.yml` **berhasil** pada commit `0526fe1` (unit test 7/7, build APK, artefak). Kegagalan awal di commit `27764cc` akibat `MaxMetaspaceSize=256m` yang ikut ke CI sudah diperbaiki. |
| POC-01 | **Sebagian** — toolchain & build APK lulus; `adb devices` masih kosong |
| POC-02/03/04 | **BERHASIL di perangkat, termasuk offline** — peer ditemukan, koneksi terbentuk, pesan diterima lewat Wi-Fi dalam Mode Pesawat; laporan owner 2026-11-28 |
| POC-05/06 | **Kode siap, belum diuji audio** — pipeline Opus + jitter buffer + PTT; 14 unit test JVM lulus, APK `osda-lab-audio-1` dibangun |
| QA independen | Lokal: `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` → `BUILD SUCCESSFUL`, 7/7 test. CI: `android-lab.yml` sukses di commit `0526fe1`. |
| Memori mesin | 2,0 GB RAM, swap tidak diizinkan; build memakai heap Gradle 512 MB |
| Prosedur instalasi | [`setup-env-almalinux.sh`](../tools/scripts/setup-env-almalinux.sh) |

---

## 3. Prioritas dan risiko terbuka

**Prioritas saat ini:** menguji APK `osda-lab-audio-1` di dua HP — apakah tombol **TEKAN UNTUK BICARA** menghasilkan suara yang terdengar di perangkat lain, termasuk dalam Mode Pesawat. Setelah itu lanjut ke POC-07 keamanan. Klaim offline baru berlaku untuk pesan teks; belum untuk audio, grup, relay, atau background. Angka latency/throughput/baterai belum diukur.

| Risiko belum selesai | Dampak | Pemilik |
| --- | --- | --- |
| Kompatibilitas Nearby Connections lintas perangkat | Discovery bisa gagal pada hardware tertentu | Android / Networking Agent |
| PTT/relay saat aplikasi di background | Fitur suara bisa berhenti saat layar mati | Audio / Networking Agent |
| Kelayakan multi-hop mesh | Cakupan OSDA Mesh bisa dipangkas | Architect / Networking Agent |
| Ketersediaan merek OSDA secara hukum | Nama bisa perlu disesuaikan (cek PDKI, kelas merek, domain, nama perusahaan) | Research Agent / Owner |

---

## 4. Release checklist — **2 dari 11 selesai**

| # | Item checklist | Bukti yang dibutuhkan | Status |
| --- | --- | --- | --- |
| 1 | Toolchain terverifikasi (Flutter, Java, `adb`, `sdkmanager`) di AlmaLinux 9.7 | [POC-01-REPORT.md](POC-01-REPORT.md): `flutter doctor -v` Android ✓, JDK 17, SDK 36, adb 37.0.3 | ☑ 1/1 |
| 2 | Repo GitHub aktif, remote terhubung, **dan** CI dasar terverifikasi | `IbraDecode/osda` + remote `origin` + workflow `Validasi Dokumentasi` dan `OSDA LAB — Unit Test & Build APK` sukses pada commit `0526fe1` | ☑ 1/1 |
| 3 | POC-01 lulus: OPPO A60 muncul di `adb devices` dan menerima APK | Output `adb devices` + `adb install` | ☐ 0/1 |
| 4 | Discovery & koneksi dua Android terverifikasi (POC-02/03) | Laporan + screenshot owner: peer ditemukan, connected, pesan diterima lewat Wi-Fi | ☑ 1/1 |
| 5 | Pairing QR + fingerprint + identitas perangkat terverifikasi (POC-07) | Log pairing positif & negatif, tinjauan Security | ☐ 0/1 |
| 6 | PTT foreground & benchmark audio terdokumentasi (POC-05/06) | Log audio dengan angka hasil ukur, bukan perkiraan | ☐ 0/1 |
| 7 | E2EE, kunci perangkat, dan rotasi/pencabutan ditinjau Security | Review tertulis Security Agent | ☐ 0/1 |
| 8 | Versi protokol & negosiasi kapabilitas diuji antarperangkat | Log kompatibilitas & penolakan versi | ☐ 0/1 |
| 9 | Uji stabilitas, pemulihan koneksi, dan baterai selesai (POC-10) | Laporan dengan data terukur | ☐ 0/1 |
| 10 | Lisensi dependency (SBOM) diperiksa **dan** kejelasan hukum merek OSDA | SBOM + hasil pengecekan PDKI/kelas merek/domain/nama perusahaan | ☐ 0/1 |
| 11 | Dokumentasi rilis final lengkap dan disetujui Owner | PRD/ROADMAP/STATUS final + approval tertulis | ☐ 0/1 |

**Total: 3/11 completed.** Tiga selesai: (1) toolchain terverifikasi, (2) repo + remote + CI dasar, (4) discovery & koneksi dua Android. Branch protection `main` aktif. Item 3 (POC-01 lewat ADB) masih belum. Item 5–11 belum selesai. Klaim "offline"/tanpa internet **belum** diverifikasi — perlu uji ulang dengan internet dimatikan.

---

## 5. Aturan pembaruan

1. Documentation Agent memperbarui file ini setelah menerima laporan deliverable 8 butir yang disetujui.
2. Status boleh berubah hanya jika ada artefak/bukti yang dapat direproduksi.
3. Jika sebuah POC gagal, tulis status `Terblokir` atau `Sebagian` beserta alasan — jangan kembali ke "Not started" untuk menyembunyikan kegagalan.
4. Klaim "offline", "lintas platform", "background", dan "mesh" baru boleh ditulis setelah diuji, bukan sejak direncanakan.

Dokumen terkait: [PRD.md](PRD.md), [ROADMAP.md](ROADMAP.md), [SECURITY.md](SECURITY.md), [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md), [AI_TEAM.md](AI_TEAM.md), [POC_PLAN.md](POC_PLAN.md), [RESEARCH_DOSSIER.md](RESEARCH_DOSSIER.md).
