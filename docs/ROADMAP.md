# ROADMAP — OSDA

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Defined — rencana, bukan komitmen waktu |
| Terakhir diperbarui | 2026-11-27 |

> **Catatan kejujuran:** Seluruh estimasi minggu dan kriteria kelulusan di bawah adalah **perkiraan / target eksperimen, bukan jaminan**. Estimasi bergantung pada ketersediaan toolchain, perangkat uji, dan hasil POC sebelumnya. Hingga dokumen ini ditulis, **implementasi aktual belum dimulai** dan POC-01 **belum dijalankan**.

---

## 1. Fase eksekusi 0–8

| Fase | Nama | Fokus utama | Hasil yang diharapkan | Kriteria keluar (target eksperimen) | Status aktual |
| --- | --- | --- | --- | --- | --- |
| 0 | Research & Architecture Baseline | Riset konektivitas, hardware, alternatif, kelayakan merek | Dossier riset, ADR 001–015, PRD draft | Keputusan arsitektur tercatat dan dapat ditelusuri | Riset literatur selesai; validasi perangkat belum |
| 1 | Environment, Repo & CI | Validasi toolchain, struktur repo, workflow CI | Toolchain terverifikasi, repo GitHub aktif, CI dasar | `flutter doctor -v` bersih sesuai environment; OPPO A60 muncul di `adb devices`; APK bisa dipasang | **Belum dimulai (prioritas saat ini: POC-01)** |
| 2 | Android POC (OSDA LAB) | Nearby Connections pada dua Android | POC-01..04 berjalan di laboratorium | Discovery, koneksi, dan transfer data berhasil dua arah tanpa internet | Belum dimulai |
| 3 | Discovery, Pairing, Data & Identity | Identitas perangkat, QR + fingerprint, trust store | Pairing terverifikasi, data terenkripsi | Pairing gagal jika fingerprint tidak cocok; payload terenkripsi | Belum dimulai |
| 4 | Audio & PTT Benchmark | Pipeline Opus, PTT foreground, pengukuran | Audio terdengar dua arah, metrik terdokumentasi | PTT foreground berfungsi; latensi/packet loss **diukur**, bukan dikarang | Belum dimulai |
| 5 | Flutter Integration | Navigasi Radio, Chat, Locate, Network, Settings | UI satu basis kode terhubung ke modul native | Platform channel kontrak terdokumentasi dan diuji | Belum dimulai |
| 6 | Group & Messaging | Grup suara, chat tersimpan, file transfer terbatas | Fitur V1 dasar | Grup kecil dan chat lokal berfungsi pada perangkat uji | Belum dimulai |
| 7 | Mesh Prototype | Relay multi-hop, routing engine terpisah | Prototip OSDA Mesh | Relay terbukti atau dinyatakan tidak layak dengan bukti | Research / belum dimulai |
| 8 | iOS (bersyarat) | Swift + Network Framework, sign & build | Build iOS saat lingkungan memungkinkan | macOS + Xcode + iPhone tersedia; build & uji nyata | **Terblokir environment** |

**Satu prinsip pengaman fase:** Fase 7 tidak boleh menjadi syarat keberhasilan Fase 2–6. OSDA tetap berfungsi tanpa mesh.

---

## 2. Estimasi mingguan (perkiraan)

| Minggu (perkiraan) | Fase | Aktivitas utama | Catatan |
| --- | --- | --- | --- |
| 1–2 | 0 | Riset lanjutan, finalisasi PRD/ARSITEKTUR/ADR, cek merek OSDA | Dossier sudah dirangkum; verifikasi hukum belum |
| 2–3 | 1 | Instal && validasi toolchain via `dnf`, repo GitHub, CI dasar, POC-01 | **Titik kritis:** OPPO A60 belum tersambung |
| 3–5 | 2 | POC discovery, koneksi, dan transfer data (POC-02..04) | Bergantung kompatibilitas Nearby lintas perangkat |
| 5–7 | 3 | Identitas perangkat, pairing QR, fingerprint, enkripsi (POC-07) | Security review wajib |
| 7–8 | 4 | Pipeline audio Opus, PTT foreground, benchmark (POC-05..06) | Background PTT ditunda sampai ada bukti |
| 8–9 | 5 | Integrasi Flutter, lima tab navigasi, kontrak platform channel | UI menyusul setelah transport berjalan |
| 9–11 | 6 | Grup suara, chat, file transfer, stabilitas (POC-08, POC-10) | Kapasitas grup target eksperimen |
| 11–13 | 7 | Prototip relay multi-hop (POC-09) | Bisa dipangkas bila tidak layak |
| 13+ | 8 | Eksplorasi iOS | Dimulai hanya saat macOS/Xcode/iPhone tersedia |

Estimasi di atas **bukan jaminan**. Fase dapat berjalan sebagian paralel, dan fase berikutnya tidak boleh dimulai jika kriteria keluar fase sebelumnya belum terpenuhi dengan bukti yang dapat direproduksi.

---

## 3. Backlog OSDA-001..014

Prioritas: **P0** = prasyarat/bloker saat ini, **P1** = inti produk, **P2** = perluasan, **P3** = masa depan/tersyaratkan.

| ID | Judul | Prioritas | Fase | Estimasi (perkiraan) | Ketergantungan | Status saat ini |
| --- | --- | --- | --- | --- | --- | --- |
| OSDA-001 | Validasi environment & toolchain AlmaLinux 9.7 (POC-01) | P0 | 1 | 2–3 hari | Akses root/`sudo` | Belum dijalankan |
| OSDA-002 | Inisialisasi repo GitHub, remote, branch protection, CI dasar | P0 | 1 | 1–2 hari | Repo publik & privat + remote sudah dibuat | Sebagian — branch protection & verifikasi CI belum |
| OSDA-003 | Discovery dua Android via Nearby Connections (POC-02) | P0 | 2 | 2–3 hari | OSDA-001, dua perangkat uji | Belum dimulai |
| OSDA-004 | Koneksi langsung & pairing dasar (POC-03) | P0 | 2 | 2–3 hari | OSDA-003 | Belum dimulai |
| OSDA-005 | Transfer data biner tanpa internet (POC-04) | P0 | 2 | 2–3 hari | OSDA-004 | Belum dimulai |
| OSDA-006 | Identitas perangkat, QR + fingerprint, trust store (POC-07) | P0 | 3 | 3–4 hari | OSDA-005; Security review | Belum dimulai |
| OSDA-007 | Pipeline audio Opus: capture → encode → decode → playback (POC-05) | P1 | 4 | 3–4 hari | OSDA-005 | Belum dimulai |
| OSDA-008 | PTT foreground 1:1 + benchmark terukur (POC-06) | P1 | 4 | 2–3 hari | OSDA-007 | Belum dimulai |
| OSDA-009 | Integrasi Flutter: Radio, Chat, Locate, Network, Settings | P1 | 5 | 3–4 hari | OSDA-006, OSDA-008 | Belum dimulai |
| OSDA-010 | Offline chat + file transfer lokal dengan SQLite | P1 | 6 | 3–4 hari | OSDA-009 | Belum dimulai |
| OSDA-011 | Grup suara dan grup chat terbatas (POC-08) | P2 | 6 | 3–5 hari | OSDA-010 | Belum dimulai |
| OSDA-012 | Prototip relay multi-hop / OSDA Mesh (POC-09) | P2 | 7 | 4–6 hari | OSDA-011; keputusan Architect | Belum dibuktikan layak |
| OSDA-013 | Stabilitas, baterai, pemulihan koneksi (POC-10) + audit log sensitif | P2 | 6–7 | 3–4 hari | OSDA-008..012 | Belum dimulai |
| OSDA-014 | Eksplorasi iOS: Network Framework & build sign | P3 | 8 | Menunggu lingkungan | macOS, Xcode, iPhone | Terblokir environment |

---

## 4. Gerbang dan aturan lanjutan fase

1. Sebuah fase dinyatakan selesai hanya bila kriteria kelulusannya dibuktikan dengan perintah, log, dan artefak yang dapat direproduksi.
2. Dilarang menulis "tes lulus", "kompatibel", "berjalan di background", atau "mesh berfungsi" tanpa bukti pengujian nyata.
3. Perubahan teknologi atau arsitektur wajib-through ADR baru; rinciannya ada di [ADR README](adr/README.md).
4. Setiap deliverable mengikuti format 8 butir di [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md).
5. Kegagalan POC dicatat sebagai hasil, bukan dihapus. Keputusan "tidak layak" valid jika disertai bukti.

Rincian kriteria setiap POC ada di [POC_PLAN.md](POC_PLAN.md). Papan status aktual ada di [STATUS.md](STATUS.md).
