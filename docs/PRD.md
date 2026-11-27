# PRD — Product Requirements Document OSDA

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** (nama final, tidak diganti, tidak dipaksa menjadi singkatan) |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Tagline | **OFFLINE COMMUNICATION TECHNOLOGY** |
| Status dokumen | **Drafted** |
| Terakhir diperbarui | 2026-11-27 |
| Pemilik dokumen | Tim Rekayasa OSDA — persetujuan owner masih menunggu |

> **Catatan kejujuran:** Seluruh target performa, kriteria kelulusan, dan estimasi dalam dokumen ini adalah **target eksperimen, bukan jaminan**. Hingga tanggal di atas, tidak ada toolchain yang terverifikasi, tidak ada APK yang dibangun, tidak ada pengujian perangkat yang dijalankan, dan tidak ada angka benchmark yang diukur. Status aktual ada di [STATUS.md](STATUS.md).

---

## 1. Ringkasan produk

OSDA adalah **platform komunikasi offline lintas perangkat** dengan protokol, engine, transport, dan aplikasi sendiri. OSDA **bukan** aplikasi walkie-talkie sederhana dan bukan sekadar pembungkus fitur radio bawaan sistem operasi.

Nilai inti:

- Berkomunikasi **tanpa koneksi internet** dan **tanpa akun wajib**.
- Perangkat berdekatan saling menemukan, saling terhubung, dan bertukar suara, pesan, serta data secara langsung.
- Protokol dan engine dapat dikembangkan, diuji, dan diverifikasi secara independen dari aplikasi.
- Fitur tetap berjalan walau fitur lanjutan (seperti mesh multi-hop) belum tersedia.

Pada tahap awal, seluruh kemampuan dikemas dalam **satu aplikasi** dengan komponen internal yang modular. Kita tidak membuat tujuh aplikasi terpisah.

---

## 2. Posisi produk dan batasan tanggung jawab

| Aspek | Posisi OSDA |
| --- | --- |
| Fungsi utama | Komunikasi lokal jarak dekat saat internet tidak tersedia atau tidak dapat diandalkan |
| Ketergantungan jaringan | Tidak bergantung pada operator, Wi-Fi internet, server pusat, atau akun online |
| Model kepercayaan | Perangkat dipercaya berdasarkan kunci kriptografi dan verifikasi langsung, bukan nomor telepon |
| **Batasan penting** | **OSDA bukan pengganti layanan darurat bersertifikasi** (pemadam, polisi, ambulans, radio darat resmi, satelit, atau layanan keselamatan lainnya). OSDA tidak menjamin jangkauan, prioritas pita frekuensi, ketersediaan, atau kepatuhan regulasi keselamatan. |
| Penggunaan yang dilarang | Menjadikan OSDA satu-satunya sarana komunikasi untuk kondisi mengancam nyawa, navigasi-kritis, atau operasi yang mensyaratkan sertifikasi resmi |

Copy peringatan ini wajib muncul di dokumentasi produk dan di tempat yang sesuai di antarmuka sebelum fitur komunikasi digunakan.

---

## 3. Target pengguna

| Segmen | Kebutuhan | Penggunaan tipikal OSDA | Catatan |
| --- | --- | --- | --- |
| Outdoor / ekspedisi | Tetap berhubungan tanpa sinyal | PTT suara dan pesan teks dalam rombongan | Jangkauan bergantung hardware; belum diukur |
| Event / festival | Koordinasi panitia di area padat | Grup suara dan chat lokal tanpa internet | Kapasitas grup belum diuji |
| Komunitas / klub | Komunikasi anggota di lokasi yang sama | Radio dan lokasi bersama | Persetujuan bersama untuk berbagi lokasi diperlukan |
| Edukasi | Media belajar jaringan dan komunikasi offline | Laboratorium (OSDA LAB), eksperimen POC | Cocok untuk validasi terbuka dan reproducible |
| Tim operasional | Koordinasi lapangan tambahan saat internet down | Radio, pesan, dan diagnostik jaringan | Bukan pengganti sistem komunikasi resmi bersertifikasi |

Non-target: pengguna yang membutuhkan jangkauan nasional/global, layanan darurat bersertifikasi, atau jaminan ketersediaan 24/7.

---

## 4. Arsitektur brand dan navigasi aplikasi

| Komponen | Peran pada tahap awal |
| --- | --- |
| **OSDA Radio** | Produk utama — suara push-to-talk offline |
| **OSDA Mesh** | Routing dan relay terdesentralisasi (research, opsional) |
| **OSDA Chat** | Pesan teks dan pertukaran file offline |
| **OSDA Locate** | Berbagi lokasi lokal antarperangkat yang saling percaya |
| **OSDA Core** | Engine komunikasi bersama (protokol, sesi, identitas) |
| **OSDA SDK** | Toolkit untuk pengembang (publik, open core) |
| **OSDA Protocol** | Spesifikasi envelope, discovery, routing, dan interoperabilitas |
| **OSDA Network** | Manajemen perangkat, koneksi, dan diagnostik |

Navigasi aplikasi terdiri dari lima tab: **Radio, Chat, Locate, Network, Settings**. Komponen di atas adalah modul internal di balik tab-tab tersebut, bukan aplikasi terpisah.

---

## 5. Matriks ruang lingkup

Status pada kolom MV*V* adalah **target eksperimen, bukan jaminan**. "Tidak" berarti sengaja di luar lingkup tahap tersebut.

| Fitur | MVP — OSDA LAB / POC Android | V1 — OSDA Radio resmi | Future | Catatan dan ketergantungan |
| --- | --- | --- | --- | --- |
| Device discovery | Ya, dua Android via Nearby Connections | Ya, dengan abstraksi transport | Ya, lintas platform | Kompatibilitas lintas perangkat masih risiko terbuka (POC-02) |
| Pairing | Ya, QR + fingerprint dasar | Ya, trust store + verifikasi penuh | Ya, lintas platform | Tanpa nomor telepon/akun (POC-07) |
| PTT 1:1 | Ya, foreground | Ya, foreground dengan kualitas audio terukur | Background / perangkat terkunci | PTT background belum dibuktikan (POC-06) |
| Group voice | Tidak | Ya, terbatas (grup kecil) | Skala lebih besar + relay | Kapasitas grup target eksperimen (POC-08) |
| Offline chat | Ya, teks dasar untuk POC | Ya, percakapan tersimpan lokal | Sinkron multi-perangkat | Penyimpanan SQLite (ADR-0011) |
| File transfer | Tidak | Ya, dengan batas ukuran target eksperimen | Transfer besar / resume | Bergantung stabilitas transport (POC-04) |
| Location | Tidak | Ya, berbagi lokasi lokal | Riwayat bersama | Opt-in, izin eksplisit, enkripsi |
| Multi-hop relay | Tidak | Tidak diwajibkan | Eksperimen OSDA Mesh | OSDA tetap berfungsi tanpa mesh (POC-09) |
| Desktop | Tidak | Tidak | Ya, setelah Android-first selesai | Belum ada keputusan ADR transport desktop |
| iOS | Tidak | Tidak | Ya, saat macOS + Xcode + iPhone tersedia | Diblokir environment; lihat ADR-0006 |

Ketergantungan utama: POC-01 (environment) → POC-02/03 (discovery & koneksi) → POC-04 (data) → POC-07 (identitas & keamanan) → POC-05/06 (audio & PTT) → POC-08/09/10 (grup, relay, stabilitas).

---

## 6. Requirement fungsional ringkas

| ID | Requirement | Prioritas | Status |
| --- | --- | --- | --- |
| FR-01 | Menemukan perangkat OSDA lain di sekitar tanpa internet | P0 | Target POC-02, belum diuji |
| FR-02 | Membuat koneksi langsung antar dua perangkat | P0 | Target POC-03, belum diuji |
| FR-03 | Pertukaran pesan/data biner tanpa server | P0 | Target POC-04, belum diuji |
| FR-04 | Membuat identitas perangkat lokal tanpa akun | P0 | Target POC-07, belum diuji |
| FR-05 | Pairing melalui QR dan verifikasi fingerprint | P0 | Target POC-07, belum diuji |
| FR-06 | PTT suara satu arah yang dikendalikan tombol (push-to-talk) | P1 | Target POC-06, belum diuji |
| FR-07 | Encode/decode audio dengan Opus | P1 | Target POC-05, belum diuji |
| FR-08 | Percakapan teks tersimpan lokal | P1 | Target V1, belum diimplementasikan |
| FR-09 | Grup suara dan grup chat | P2 | Target POC-08, belum diuji |
| FR-10 | Berbagi lokasi dengan izin eksplisit | P2 | Target V1, belum diimplementasikan |
| FR-11 | Relay multi-hop melalui perangkat perantara | P2 | Target POC-09, belum dibuktikan layak |
| FR-12 | Diagnostik jaringan pada tab Network | P2 | Target V1, belum diimplementasikan |
| FR-13 | Dukungan aplikasi iOS | P3 | Terblokir oleh environment (butuh macOS, Xcode, iPhone) |

---

## 7. Requirement non-fungsional

| ID | Requirement | Penjelasan | Prioritas | Status |
| --- | --- | --- | --- | --- |
| NFR-01 | Offline-first | Semua fungsi inti bekerja tanpa internet; tidak ada panggilan jaringan wajib ke server | P0 | Target arsitektur, belum diverifikasi |
| NFR-02 | Tanpa akun wajib | Tidak ada registrasi, login, nomor telepon, atau email untuk memakai fungsi inti | P0 | Target arsitektur |
| NFR-03 | Data lokal terlindungi | Kunci privat di Keystore/Keychain; penyimpanan lokal dienkripsi sesuai kebijakan [SECURITY.md](SECURITY.md) | P0 | Rencana, belum diimplementasikan |
| NFR-04 | Versioning | Setiap pesan membawa versi protokol; negosiasi kapabilitas saat pairing; penolakan versi tidak kompatibel yang jelas | P0 | Target spesifikasi OSDA Protocol v1 |
| NFR-05 | Penanganan kegagalan koneksi | Timeout, retry dengan backoff, status koneksi yang terbaca pengguna, dan pesan gagal tidak hilang tanpa pemberitahuan | P0 | Target eksperimen |
| NFR-06 | Tidak log data sensitif | Dilarang mencatat kunci, isi pesan, audio mentah, atau lokasi ke log; hanya event etalase non-sensitif | P0 | Target kebijakan, belum diaudit |
| NFR-07 | End-to-end encryption | Semua payload dienkripsi dari pengirim ke penerima; perantara hanya melihat ciphertext | P0 | Rencana, belum diuji (POC-07) |
| NFR-08 | Efisiensi baterai | Penghematan daya pada discovery dan idle; angka pemakaian hanya boleh berasal dari pengukuran nyata | P1 | Target eksperimen, bukan jaminan |
| NFR-09 | Degradasi anggun | Jika discovery, relay, atau mesh gagal, aplikasi tetap memberi informasi yang jelas dan fungsi yang tersedia tetap dipakai | P1 | Target desain |
| NFR-10 | Observability tanpa konten | Metrik teknis (status koneksi, ukuran payload) boleh dicatat; identitas dan isi tidak boleh | P1 | Target desain |
| NFR-11 | Konsistensi brand | Seluruh UI dan dokumentasi memakai OSDA / OSDA Radio, visi, dan tagline yang ditetapkan | P0 | Berlaku sekarang |

---

## 8. Asumsi, ketergantungan, dan risiko terbuka

Asumsi environment (data nyata 2026-11-27): AlmaLinux 9.7 x86_64, git 2.47.3, GitHub CLI 2.103.3 sebagai `IbraDecode`. Flutter, Java, `adb`, dan `sdkmanager` **belum terdeteksi**. OPPO A60 (Android 14 / ColorOS 14) **belum tersambung**. iPhone **belum tersedia**. macOS + Xcode **tidak ada**, sehingga iOS tidak dapat dibangun atau ditandatangani di mesin ini.

| Risiko terbuka | Dampak pada PRD | Status |
| --- | --- | --- |
| Kompatibilitas Nearby Connections lintas perangkat | Discovery dan koneksi bisa gagal pada hardware tertentu | Belum diuji (POC-02) |
| PTT/relay saat aplikasi di background | Fungsi suara bisa terhenti saat layar mati | Belum diuji (POC-06) |
| Kelayakan multi-hop mesh | Cakupan OSDA Mesh mungkin harus dipangkas | Belum dibuktikan (POC-09) |
| Ketersediaan merek OSDA secara hukum | Nama produk bisa perlu penyesuaian | Perlu cek PDKI, kelas merek, domain, nama perusahaan |

Detail rencana pembuktian ada di [POC_PLAN.md](POC_PLAN.md); keputusan teknis ada di [ADR](adr/README.md); ringkasan riset ada di [RESEARCH_DOSSIER.md](RESEARCH_DOSSIER.md).

---

## 9. Penelusuran keputusan

| Topik PRD | ADR terkait |
| --- | --- |
| UI satu basis kode | ADR-0001 (Flutter) |
| Android-first | ADR-0002 |
| Transport dapat diganti | ADR-0003, ADR-0004, ADR-0005 |
| Audio dan PTT | ADR-0007, ADR-0008 |
| Serialisasi | ADR-0009 (Proposed) |
| Keamanan dan penyimpanan | ADR-0010, ADR-0011 |
| Mesh opsional | ADR-0012 |
| Sumber hybrid dan backend | ADR-0013, ADR-0014 |
| iOS dan Rust | ADR-0006, ADR-0015 |

---

## 10. Persetujuan

| Peran | Nama | Status |
| --- | --- | --- |
| Penulis | Documentation Agent | Selesai (draft) |
| Tinjauan produk | Project Owner | Menunggu |
| Tinjauan arsitektur | Architect Agent | Menunggu |
| Tinjauan keamanan | Security Agent | Menunggu |

> PRD ini adalah dokumen hidup. Perubahan Ruang Lingkup, NFR kritis, atau batasan keselamatan wajib melalui tinjauan owner sebelum diterapkan ke implementasi.
