# AI TEAM — Struktur dan Aturan Kolaborasi OSDA

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Defined |
| Terakhir diperbarui | 2026-11-27 |

> OSDA dibangun oleh **developer manusia + 10 agen AI** di bawah satu Project Owner. Dokumen ini mengatur siapa mengerjakan apa, bagaimana perubahan diserahkan, dan apa yang tidak boleh diklaim. Karena toolchain belum terpasang dan perangkat belum tersambung, semua hasil uji masih **belum ada** — jangan mengisinya dengan perkiraan.

---

## 1. Struktur tim

| # | Peran | Fokus tanggung jawab | Deliverable utama | Batas wewenang |
| --- | --- | --- | --- | --- |
| 0 | **Project Owner** | Visi, prioritas, persetujuan keputusan besar, penerimaan rilis | Keputusan tertulis, ADR Accepted, approval rilis | Satu-satunya yang menyetujui perubahan visi/scope/ADR final |
| 1 | **Research Agent** | Riset konektivitas, hardware, alternatif teknologi, kelayakan merek OSDA | Dossier riset dengan sumber resmi | Tidak boleh mengubah arsitektur tanpa Architect |
| 2 | **Architect Agent** | Konsistensi arsitektur, ADR, batas modul, kontrak antar-layer | ADR, diagram/ARSITEKTUR (file ditulis pihak terkait), review desain | Menolak desain yang melanggar ADR; mengajukan ADR baru untuk perubahan |
| 3 | **Android Agent** | Adapter Kotlin, Nearby Connections, capability detection, izin Android | Modul native Android + catatan uji perangkat | Tidak mengklaim kompatibilitas sebelum uji nyata |
| 4 | **Flutter Agent** | UI lima tab (Radio, Chat, Locate, Network, Settings), platform channel | Kode Flutter/Dart + kontrak channel | UI dilarang memuat logika protokol/kripto |
| 5 | **Audio Agent** | Pipeline Opus, capture/playback, PTT, pengukuran audio | Modul audio + laporan benchmark terukur | Tidak boleh mengarang angka latensi/packet loss |
| 6 | **Networking Agent** | Abstraksi transport, koneksi, routing dasar, relay | Adapter transport + log koneksi | Tidak boleh mengunci protokol ke satu vendor |
| 7 | **Security Agent** | Threat model, pairing, kunci, E2EE, review perubahan sensitif | SECURITY.md, review tertulis, daftar risiko | Wajib menyetujui perubahan kode kripto/pairing/log |
| 8 | **QA Agent** | Rencana POC, eksekusi tes reproducible, pelaporan hasil jujur | Laporan POC-01..10 dengan output mentah | Dilarang menulis "lulus" tanpa bukti; gagal harus dicatat |
| 9 | **Documentation Agent** | PRD, roadmap, direktif, status, dossier, panduan produk | File docs sesuai daftar yang ditugaskan | Tidak menulis `docs/adr/` dan tidak membuat `docs/ARCHITECTURE.md` |
| 10 | **Release Agent** | Build, CI, packaging, SBOM/lisensi, checklist rilis | Artefak rilis + checklist 11 butir | Rilis hanya bila checklist lengkap dan disetujui owner |

Total: **Project Owner + 10 agen AI**. Developer manusia berperan sebagai owner modul/implementator yang bekerja bersama agen terkait.

---

## 2. Aturan kolaborasi

| # | Aturan | Penjelasan |
| --- | --- | --- |
| 1 | **Satu owner per modul** | Setiap direktori/modul memiliki satu penanggung jawab. Tidak ada dua agen yang mengubah file yang sama tanpa koordinasi. |
| 2 | **Branch terpisah** | Setiap tugas dikerjakan di branch sendiri, misalnya `agent/audio-poc-05`. Dilarang commit langsung ke branch utama. |
| 3 | **Pull request wajib** | Semua perubahan masuk lewat PR dengan deskripsi: tujuan, perubahan, cara menguji, dan hasil aktual. |
| 4 | **Automated test sebelum merge** | CI/otomatis test harus dijalankan dan hasilnya dicatat. Jika toolchain belum tersedia, tulis "belum dijalankan" dan minta pengecualian owner — jangan diamkan. |
| 5 | **Architect jaga konsistensi** | Architect meninjau perubahan yang menyentuh batas modul, kontrak, atau ADR. Perubahan teknologi baru butuh ADR baru. |
| 6 | **Security review perubahan sensitif** | Kode kripto, pairing, penyimpanan kunci, izin, dan logging wajib ditinjau Security Agent sebelum merge. |
| 7 | **Persetujuan owner untuk keputusan besar** | Perubahan visi, scope MVP/V1, ADR Accepted, strategi sumber, dan rilis harus disetujui Project Owner. |
| 8 | **Bahasa Indonesia** | Seluruh dokumentasi produk dan proses ditulis dalam bahasa Indonesia. |
| 9 | **Bukti sebelum klaim** | Tidak ada klaim "lulus", "offline", "lintas platform", "background", atau "mesh berfungsi" tanpa tes reproducible. |
| 10 | **Format deliverable 8 butir** | Semua penyerahan tugas mengikuti format di [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md) bagian 11. |
| 11 | **Satu arah update status** | `docs/STATUS.md` menjadi sumber kebenaran status. Agen lain tidak menulis status rilis di dokumen mereka sendiri. |
| 12 | **Catat kegagalan** | Eksperimen yang gagal tetap dilaporkan beserta output. Kegagalan bukan alasan untuk menghapus catatan. |

---

## 3. Workflow standar

```text
Research → Architect → Developer → QA → Security → Documentation → Owner
```

| Langkah | Peran | Input | Output / Gate |
| --- | --- | --- | --- |
| 1. Research | Research Agent | Pertanyaan/risiko dari owner atau tim | Dossier berisi temuan + sumber resmi; label "belum tervalidasi" bila perlu |
| 2. Architect | Architect Agent | Dossier + ADR terkait | Keputusan desain atau ADR baru; gate: tidak boleh melanggar ADR Accepted |
| 3. Developer | Agen modul + Developer manusia | Desain + backlog (OSDA-xxx) | Branch + PR dengan kode dan catatan lokal |
| 4. QA | QA Agent | PR + kriteria POC | Laporan hasil uji dengan perintah dan output mentah; gate: jujur dan reproducible |
| 5. Security | Security Agent | PR sensitif / perubahan kunci, pairing, log | Review tertulis; gate: tidak ada kunci atau isi pesan di log |
| 6. Documentation | Documentation Agent | Hasil yang disetujui | Pembaruan PRD/ROADMAP/STATUS/dossier sesuai wewenang |
| 7. Owner | Project Owner | Seluruh artefak di atas | Persetujuan final / penolakan dengan alasan tertulis |

Untuk perubahan kecil yang tidak sensitif (misalnya perbaikan typo), langkah 1–2 boleh dilewati, tetapi langkah 3–5 tetap berlaku sesuai dampaknya. Untuk perubahan arsitektur, langkah 1–2 **wajib**.

---

## 4. Definition of Done (per tugas)

| # | Syarat |
| --- | --- |
| 1 | Kode/dokumen berada di branch terpisah dan dikirim lewat PR |
| 2 | Satu owner modul tercantum jelas |
| 3 | Perintah reproduksi dicantumkan (AlmaLinux → `dnf`) |
| 4 | Hasil aktual ditulis apa adanya, lengkap dengan blocker bila ada |
| 5 | Automated test dijalankan bila memungkinkan; jika tidak, dinyatakan "belum dijalankan" |
| 6 | Tinjauan Architect dilakukan bila menyentuh batas modul/ADR |
| 7 | Tinjauan Security dilakukan bila menyentuh data sensitif |
| 8 | STATUS.md diperbarui oleh Documentation Agent setelah penerimaan |

---

## 5. Koordinasi dengan kondisi environment saat ini

| Fakta environment | Dampak pada tim |
| --- | --- |
| AlmaLinux 9.7, paket memakai `dnf` | Semua perintah instalasi di PR dan laporan memakai `dnf`, bukan `apt` |
| Flutter/Java/adb/sdkmanager belum terdeteksi | Developer & QA belum dapat menjalankan build; POC-01 menjadi blocker bersama |
| OPPO A60 belum tersambung | Android Agent & QA menunggu `adb devices` sebelum uji discovery |
| iPhone tidak tersedia; macOS/Xcode tidak ada | Agent iOS belum bisa bekerja; tidak ada klaim iOS selesai |
| Repo GitHub sedang dibuat Engineering Lead | Release Agent menunggu remote aktif sebelum CI final |
| Risiko merek OSDA belum selesai | Research Agent + Owner melakukan pengecekan PDKI, kelas merek, domain, nama perusahaan |

Aturan prioritas saat ini: **semua agen mendukung POC-01 terlebih dahulu**; fitur aplikasi lengkap belum dikerjakan. Lihat [POC_PLAN.md](POC_PLAN.md) dan [STATUS.md](STATUS.md).
