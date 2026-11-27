# MASTER ENGINEERING DIRECTIVE — OSDA (Versi Tertulis)

| Field | Nilai |
| --- | --- |
| Dokumen | Versi tertulis dari MASTER ENGINEERING DIRECTIVE |
| Versi | 1.0 |
| Brand | **OSDA** (final, tidak diganti) |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Tagline | **OFFLINE COMMUNICATION TECHNOLOGY** |
| Status | Berlaku untuk seluruh kontributor, manusia maupun agen AI |
| Terakhir diperbarui | 2026-11-27 |

> **Direktif utama: jangan pernah mengklaim bahwa OSDA sudah offline, lintas platform, bekerja di background, atau memiliki mesh yang berfungsi sebelum semua klaim itu dibuktikan oleh tes yang dapat direproduksi.** Tulis "target eksperimen, bukan jaminan" pada setiap rencana yang belum diuji.

---

## 1. Identitas proyek

| Elemen | Ketetapan |
| --- | --- |
| Nama brand | OSDA — bukan singkatan wajib, tidak diubah tanpa keputusan owner |
| Produk utama | OSDA Radio (komunikasi suara push-to-talk offline) |
| Komponen brand | OSDA Radio, OSDA Mesh, OSDA Chat, OSDA Locate, OSDA Core, OSDA SDK, OSDA Protocol |
| Navigasi aplikasi | Radio, Chat, Locate, Network, Settings |
| Arsitektur awal | Satu aplikasi dengan komponen internal modular; bukan tujuh aplikasi terpisah |
| Strategi sumber | Hybrid: core/protocol open-source, aplikasi resmi private |
| Order eksekusi | Android-first, POC terlebih dahulu, iOS menyusul saat memungkinkan |

---

## 2. Environment nyata (hasil pemeriksaan langsung)

| Item | Kondisi sebenarnya |
| --- | --- |
| Sistem operasi | **AlmaLinux 9.7** — bukan Ubuntu/Debian; gunakan **`dnf`**, bukan `apt` |
| Arsitektur | x86_64 |
| Git | 2.47.3 |
| GitHub CLI | 2.103.3, login sebagai **IbraDecode** |
| Identitas Git | **Ibra Ramdan <ibradecode@gmail.com>** |
| Flutter / Dart | **Belum terpasang / terdeteksi** |
| Java / JDK | **Belum terpasang / terdeteksi** |
| Android SDK, `adb`, `sdkmanager` | **Belum terpasang / terdeteksi** |
| VS Code / Android Studio | **Belum terpasang / terdeteksi** |
| Perangkat uji | OPPO A60, Android 14, ColorOS 14 — **belum tersambung via ADB** |
| iPhone | **Belum tersedia** |
| macOS + Xcode | **Tidak ada** — build/signing iOS native belum memungkinkan |
| Repository GitHub | Sedang dibuat oleh Engineering Lead |

Dilarang menulis dokumentasi yang mengasumsikan Ubuntu, toolchain terpasang, atau perangkat sudah terhubung.

---

## 3. Core objectives (9 butir)

1. Menghadirkan komunikasi offline yang bekerja **tanpa internet dan tanpa akun wajib**.
2. Menjadikan **OSDA Radio** (PTT suara) sebagai produk utama dan nilai pertama yang dirasakan pengguna.
3. Memulai dari **Android-first** dengan OPPO A60 sebagai perangkat validasi nyata.
4. Membangun arsitektur **modular**: protokol, engine, transport, audio, dan UI terpisah dengan kontrak eksplisit.
5. Menjadikan **keamanan E2EE dan kunci perangkat** sebagai default, bukan opsi tambahan.
6. Menuntut **bukti reproducible** untuk setiap klaim performa, kompatibilitas, dan kelulusan.
7. Menjalankan **POC kecil terukur** sebelum membangun aplikasi lengkap.
8. Mencapai **lintas platform secara bertahap**: Android dulu, iOS dan desktop menyusul setelah prasyarat terpenuhi.
9. Menjaga **konsistensi brand OSDA** dan strategi open core (spesifikasi/core publik, aplikasi resmi private).

---

## 4. Technology baseline

| Area | Pilihan | Status keputusan (ADR) |
| --- | --- | --- |
| UI | Flutter / Dart | Accepted — ADR-0001 |
| Android native | Kotlin | Accepted — ADR-0002 |
| iOS native | Swift, Network Framework | Future — ADR-0006 |
| Abstraksi transport | Adapter transport dapat diganti | Accepted — ADR-0003 |
| Transport POC | Nearby Connections | POC — ADR-0004 |
| Native networking | Wi-Fi Direct / Wi-Fi Aware | Research — ADR-0005 |
| Apple networking | Network Framework | Future — ADR-0006 |
| Audio codec | Opus (RFC 6716) | Accepted — ADR-0007 |
| Pipeline audio | capture → encode → transport → decode → playback | Accepted — ADR-0008 |
| Serialisasi | Protocol Buffers | Proposed — ADR-0009 |
| Kriptografi | Library teraudit, E2EE, tanpa algoritma sendiri | Accepted — ADR-0010 |
| Penyimpanan | SQLite | Accepted — ADR-0011 |
| Mesh / routing | Engine terpisah dari transport | Research — ADR-0012 |
| Sumber | Open core: core/protocol publik, aplikasi resmi private | Accepted — ADR-0013 |
| Backend | Tidak wajib untuk fungsi offline | Accepted — ADR-0014 |
| Shared core Rust | Ditunda | Deferred — ADR-0015 |

Dilarang menambah teknologi baru tanpa ADR baru dan persetujuan owner.

---

## 5. Sepuluh prinsip rekayasa

1. **Bukti sebelum klaim.** Tidak ada "lulus", "berfungsi", atau "kompatibel" tanpa log dan perintah yang dapat direproduksi.
2. **Offline-first.** Fungsi inti tidak memerlukan internet, server, atau akun.
3. **Transport dapat diganti.** Protokol tidak terikat pada satu vendor jaringan.
4. **Pisahkan real-time dan reliable.** Audio dan data memakai jalur dan jaminan yang berbeda.
5. **Modular dengan kontrak eksplisit.** Setiap modul memiliki batas tanggung jawab dan antarmuka yang didokumentasikan.
6. **Security by default.** Least privilege, E2EE, kunci di perangkat, dan dilarang mencatat data sensitif.
7. **Versioning sejak awal.** Setiap pesan membawa versi; kapabilitas dinegosiasi; ketidakcocokan ditangani jelas.
8. **Degradasi anggun.** Jika mesh atau transport lanjutan gagal, fungsi dasar tetap Available dengan informasi status yang jelas.
9. **POC kecil dan terukur.** Setiap eksperimen punya kriteria lulus, perintah, dan catatan hasil — termasuk kegagalan.
10. **Dokumentasi Bahasa Indonesia dan satu owner per modul.** Perubahan arsitektur lewat ADR; perubahan kode lewat PR tinjauan.

---

## 6. Fase eksekusi (ringkas)

| Fase | Fokus | Lihat |
| --- | --- | --- |
| 0 | Research & architecture baseline | [RESEARCH_DOSSIER.md](RESEARCH_DOSSIER.md), [ADR](adr/README.md) |
| 1 | Environment, repo, CI — **prioritas saat ini** | [POC_PLAN.md](POC_PLAN.md) POC-01 |
| 2 | Android POC (LAB) | POC-02..04 |
| 3 | Discovery, pairing, data, identity | POC-07 |
| 4 | Audio & PTT benchmark | POC-05..06 |
| 5 | Integrasi Flutter + lima tab navigasi | [PRD.md](PRD.md) |
| 6 | Grup & messaging | POC-08, [ROADMAP.md](ROADMAP.md) |
| 7 | Prototip mesh | POC-09 — opsional, bukan syarat produk |
| 8 | iOS saat macOS + Xcode + iPhone tersedia | ADR-0006 |

---

## 7. Aturan tiap peran (agent & manusia)

| Peran | Tanggung jawab utama | Aturan khusus |
| --- | --- | --- |
| Project Owner | Prioritas, persetujuan keputusan besar, penerimaan rilis | Menyetujui perubahan ADR Accepted, scope PRD, dan rilis |
| Developer | Implementasi modul yang menjadi owner-nya | Kerjakan hanya modul sendiri; serahkan lewat PR |
| Research Agent | Riset literatur, hardware, alternatif, kelayakan merek | Tandai sumber resmi; bedakan fakta, dugaan, dan yang belum diuji |
| Architect Agent | Konsistensi arsitektur lintas modul dan ADR | Menolak desain yang melanggar ADR; mengusulkan ADR baru bila perlu |
| Android Agent | Adapter Kotlin, Nearby, capability detection | Tidak mengklaim kompatibilitas sebelum uji dua perangkat |
| Flutter Agent | UI dan platform channel | UI tidak boleh berisi logika protokol/kripto; kontrak channel eksplisit |
| Audio Agent | Pipeline Opus, PTT, pengukuran | Latensi/packet loss hanya berasal dari benchmark nyata |
| Networking Agent | Transport, koneksi, routing, relay | Hormati abstraksi transport; catat kegagalan koneksi |
| Security Agent | Threat model, review perubahan sensitif, kebijakan kunci | Wajib review sebelum kode kripto/pairing/log di-merge |
| QA Agent | Uji reproducible, kriteria POC, pelaporan hasil | Dilarang mengarang hasil tes; catat environment dan perintah |
| Documentation Agent | PRD, roadmap, direktif, status, dossier, panduan | Bahasa Indonesia; sinkron dengan STATUS dan ADR; jangan menulis `docs/adr/` atau `docs/ARCHITECTURE.md` |
| Release Agent | Build, CI, packaging, lisensi, checklist rilis | Rilis hanya bila checklist 11 butir lengkap dengan bukti |

---

## 8. Persyaratan keamanan

1. Identitas perangkat tanpa nomor telepon/akun; kunci dibuat lokal.
2. Pairing QR + verifikasi fingerprint; tidak ada auto-trust.
3. Kunci privat di Android Keystore / iOS Keychain (future).
4. E2EE untuk semua payload; kunci grup didistribusikan lewat kanal aman.
5. Relay hanya meneruskan ciphertext; metadata dibatasi.
6. Validasi pesan masuk, batas ukuran, dan replay protection.
7. Rotasi dan pencabutan kunci + rekey grup saat anggota berubah.
8. Dilarang log kunci, isi pesan, audio, atau lokasi.
9. Lisensi dependency dan SBOM diperiksa sebelum distribusi.
10. Detail lengkap: [SECURITY.md](SECURITY.md).

---

## 9. Kebijakan sumber

| Lapisan | Status | Lisensi usulan |
| --- | --- | --- |
| Spesifikasi protokol & dokumentasi riset | Publik | Apache-2.0 (kode) / CC BY 4.0 (dokumen) |
| Core SDK & abstraksi transport | Publik (open core) | Apache-2.0 |
| Aplikasi OSDA Radio resmi | Private | Proprietary |
| Tooling internal | Private | Proprietary |
| Repositori `osda` | Open core | Sesuai file lisensi tiap direktori |

Pemisahan ini mengikuti ADR-0013. Jangan memindahkan kode aplikasi resmi ke repo publik.

---

## 10. Prioritas saat ini

**Prioritas tunggal: OSDA LAB — POC-01 (validasi environment), bukan aplikasi lengkap.**

Urutan wajib sebelum menulis fitur:

1. Pasang/validasi toolchain di AlmaLinux 9.7 memakai `dnf`.
2. Jalankan `flutter doctor -v`, `flutter --version`, `adb version`, `java -version`, `adb devices`, `flutter devices`.
3. Hubungkan OPPO A60 via USB debugging dan pastikan muncul di `adb devices`.
4. Pastikan perangkat dapat menerima APK.
5. Catat hasil secara jujur; jika gagal, laporkan blocker — jangan melanjutkan ke POC-02.

Detail perintah ada di [POC_PLAN.md](POC_PLAN.md).

---

## 11. Format deliverable (8 butir, wajib)

Setiap agen yang menyerahkan pekerjaan wajib memakai format ini:

1. **Identitas tugas** — ID backlog (mis. OSDA-001), judul, peran/owner.
2. **Tanggal & environment** — tanggal, distro/versi, perangkat yang dipakai.
3. **Perubahan / artefak** — daftar path file yang dibuat atau diubah.
4. **Reproduksi** — perintah persis yang dijalankan (gunakan `dnf` untuk AlmaLinux).
5. **Hasil aktual** — output apa adanya; tulis "belum dijalankan" bila belum diuji. Dilarang mengarang angka.
6. **Bukti** — log, screenshot, atau tautan artefak beserta sumbernya.
7. **Risiko & blocker** — termasuk keputusan yang diminta dari owner atau Architect.
8. **Status & langkah berikutnya** — `Selesai` / `Sebagian` / `Terblokir` / `Belum dimulai`, plus tindakan lanjutan.

---

## 12. Direktif akhir

> OSDA adalah platform komunikasi offline lintas perangkat dengan protokol, engine, dan aplikasi sendiri. Kita membangunnya dengan disiplin bukti, bukan dengan optimisme.
>
> **Jangan klaim offline sebelum diuji tanpa internet. Jangan klaim lintas platform sebelum iOS benar-benar dibangun dan diuji. Jangan klaim background sebelum PTT diuji saat aplikasi tidak di foreground. Jangan klaim mesh sebelum relay multi-hop terbukti dengan pengujian reproducible.**
>
> Jika suatu klaim belum dibuktikan, tulis dengan jujur: **target eksperimen, bukan jaminan.** Kepercayaan pengguna lebih penting daripada headline yang terdengar selesai.

---

## 13. Referensi

- [PRD.md](PRD.md) — kebutuhan produk dan batasan keselamatan
- [ROADMAP.md](ROADMAP.md) — fase dan backlog
- [POC_PLAN.md](POC_PLAN.md) — kriteria pembuktian
- [SECURITY.md](SECURITY.md) — threat model
- [AI_TEAM.md](AI_TEAM.md) — kolaborasi tim
- [STATUS.md](STATUS.md) — papan status jujur
- [RESEARCH_DOSSIER.md](RESEARCH_DOSSIER.md) — ringkasan riset
- [ADR](adr/README.md) — 15 keputusan arsitektur

**Disetujui oleh:** Project Owner — *menunggu* (dokumen ini berlaku sebagai panduan kerja sementara sejak 2026-11-27).
