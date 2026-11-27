# SECURITY — Threat Model dan Kebijakan Keamanan OSDA

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Rencana keamanan — **belum diimplementasikan dan belum diaudit** |
| Terakhir diperbarui | 2026-11-27 |

> **Catatan kejujuran:** Seluruh mekanisme di bawah adalah **target desain / target eksperimen, bukan jaminan**. Hingga dokumen ini ditulis, tidak ada implementasi kriptografi yang diuji, tidak ada kunci yang dibuat, dan tidak ada tinjauan keamanan perangkat yang selesai. Jangan menafsirkan tabel ini sebagai bukti bahwa sistem sudah aman.

---

## 1. Prinsip keamanan

1. **Tanpa akun, tanpa nomor telepon:** identitas berasal dari kunci perangkat yang dibuat lokal, bukan dari data pribadi.
2. **E2EE by default:** payload dienkripsi dari pengirim ke penerima; tidak ada server yang membaca plaintext.
3. **Key material tidak pernah keluar dari perangkat:** kunci privat disimpan di Keystore (Android) / Keychain (iOS, future).
4. **Trust harus diverifikasi:** pairing tidak otomatis; fingerprint dibandingkan oleh pengguna.
5. **Relay hanya melihat ciphertext:** node perantara meneruskan data tanpa dapat membaca isi.
6. **Data sensitif tidak masuk log:** kunci, isi pesan, audio, dan lokasi dilarang dicatat.
7. **Gagal dengan aman:** jika verifikasi gagal, koneksi ditolak — bukan diabaikan.

---

## 2. Model identitas dan kepercayaan

| Topik | Kebijakan target | Status |
| --- | --- | --- |
| Identitas perangkat tanpa nomor/akun | Pasangan kunci dibuat on-device saat pertama kali dijalankan. ID perangkat berupa nilai acak lokal, bukan IMEI, nomor, atau akun. | Rencana (ADR-0010) |
| Pairing QR + fingerprint | QR memuat kunci publik, versi protokol, kapabilitas, dan nonce sesi. Setelah pairing, pengguna membandingkan fingerprint singkat (kode/QR) secara langsung (out-of-band). Tidak ada auto-trust. | Target POC-07, belum diuji |
| Trust store | Hanya perangkat terverifikasi yang disimpan dalam penyimpanan tepercaya lokal; pencabutan menghapus entri dan memicu rotasi kunci grup. | Rencana |
| Keystore / Keychain | Kunci privat dibuat dan disimpan di Android Keystore; untuk iOS (future) di Keychain. Kunci tidak diekspor, tidak dikirim, tidak dicetak ke log. | Rencana; iOS terblokir environment |
| E2EE | Kunci sesi diturunkan dari pertukaran kunci publik dengan KDF; payload memakai AEAD dengan nonce unik per pesan. Detail algoritma mengikuti library teraudit, bukan kriptografi buatan sendiri. | Rencana (ADR-0010) |
| Kunci grup | Kunci grup dibuat oleh pembuat grup dan dibagikan lewat kanal pairwise yang sudah terenkripsi. Setiap perubahan anggota memicu rekey. | Target POC-08 |
| Relay hanya baca ciphertext | OSDA Mesh meneruskan envelope opaque beserta metadata routing minimal; tidak melakukan dekripsi payload. Metadata yang diperlukan dibatasi. | Target POC-09, belum dibuktikan |
| Validasi pesan masuk | Schema divalidasi, ukuran dibatasi, tipe dan versi diperiksa, kapabilitas dinegosiasi; pesan malformed/capabilities mismatch ditolak dengan jelas. | Rencana (ADR-0009 Proposed) |
| Replay protection | Nomor urut monoton + cap waktu + jendela geser + cache nonce; entri lama dibuang agar memori tetap terbatas. | Rencana, belum diuji |
| Key rotation / revocation | Rotasi kunci sesi berkala dan saat perubahan anggota; pencabutan perangkat menghapus trust dan memaksa rekey grup. Prosedur insiden masih perlu ditulis. | Rencana |
| Larangan log sensitif | Logging hanya event non-sensitif (jenis event, status, ukuran payload). Dilarang mencatat kunci, seed, fingerprint penuh, isi pesan, audio, atau koordinat lokasi. | Target kebijakan, belum diaudit |
| Lisensi dependency | Setiap dependency dicatat dalam SBOM dan lisensinya diperiksa sebelum distribusi; pemeriksaan otomatis di CI menjadi target. | Rencana |

---

## 3. Klasifikasi data

| Kelas | Contoh | Penanganan yang diizinkan | Dilarang |
| --- | --- | --- | --- |
| Publik | Nama brand, visi, dokumentasi | Disimpan/disebarkan bebas | — |
| Teknis non-sensitif | Status koneksi, ukuran payload, versi protokol | Boleh dicatat untuk diagnostik | Mengaitkannya dengan identitas pengguna nyata |
| Perangkat & identitas | Kunci publik, fingerprint, ID acak lokal | Disimpan lokal, ditampilkan seperlunya untuk verifikasi | Dikirim ke server; dijadikan identitas akun |
| Rahasia | Kunci privat, kunci sesi, kunci grup | Hanya di Keystore/Keychain dan memori proses | Log, backup plaintext, ekspor, screenshot |
| Konten | Pesan, audio, file, lokasi | Dienkripsi end-to-end, disimpan lokal dengan proteksi | Log plaintext, pengiriman ke pihak ketiga |

---

## 4. Threat model ringkas

| Ancaman | Vektor | Dampak | Mitigasi target | Status |
| --- | --- | --- | --- | --- |
| Spoofing perangkat | Penyerang menyamar sebagai peer | Penyusupan ke grup | Verifikasi fingerprint saat pairing + trust store lokal | Rencana |
| Eavesdropping | Menyadap traffic nirkabel | Kebocoran isi percakapan | E2EE dengan library teraudit | Rencana |
| Tampering | Memodifikasi envelope saat transit | Pesan palsu/berubah | AEAD + validasi schema + batas ukuran | Rencana |
| Replay | Mengirim ulang pesan lama | Perintah/audio duplikat | Counter, cap waktu, jendela geser, cache nonce | Rencana |
| Key compromise | Kunci privat bocor | Pembacaan semua sesi terkait | Rotasi, revocation, rekey grup, penghapusan trust | Prosedur belum diuji |
| DoS / flooding | Banyak koneksi atau payload besar | Gangguan layanan | Rate limit, batas ukuran, backoff, prioritas audio | Target eksperimen |
| Metadata leakage | Relay membaca siapa bicara dengan siapa | Pelacakan pola komunikasi | Metadata routing seminimal mungkin | Target POC-09 |
| Log bocor | Kunci/isi terekam di log atau crash report | Kebocoran permanen | Larangan log + redaction + tinjauan QA/Security | Belum diaudit |

---

## 5. Risiko dan mitigasi

Semua status pada tabel ini adalah **rencana / target eksperimen, bukan hasil tervalidasi**.

| Risiko | Dampak | Mitigasi yang direncanakan | Status |
| --- | --- | --- | --- |
| Perbedaan hardware antarperangkat (termasuk OPPO A60 vs perangkat lain) | Discovery/transfer gagal pada kombinasi tertentu; perilaku keamanan bisa berbeda | Capability detection, matriks kompatibilitas, uji silang minimal dua perangkat, catatan hasil nyata | Belum diuji (POC-02) |
| Batasan iOS (background, izin, API jaringan) | Fitur radio/relay tidak berjalan seperti Android | Network Framework (future), pengujian di iPhone nyata, dokumentasi batasan; tidak mengklaim parity sebelum uji | Terblokir: iPhone & macOS tidak tersedia |
| Wi-Fi tidak tersedia / tidak dapat diaktifkan | Transport berbasis Wi-Fi gagal | Abstraksi transport, fallback yang diizinkan (Nearby/Bluetooth sesuai hasil POC), pesan kegagalan yang jelas | Rencana (ADR-0003/0004/0005) |
| Latensi audio tinggi | PTT terasa terlambat | Pipeline real-time terpisah dari jalur reliable, frame Opus 20 ms sebagai titik awal, benchmark terukur — **bukan angka jaminan** | Target POC-05/06 |
| Packet loss | Audio putus / pesan rusak | FEC/Jitter buffer sesuai hasil eksperimen, retry untuk data non-real-time, indikator kualitas | Target eksperimen |
| Baterai cepat habis | Penggunaan lapangan terganggu | Scan duty-cycle, idle sleep, pengukuran nyata; tidak mengarang angka pemakaian | Target POC-10 |
| Perangkat terputus | Pesan gagal/koneksi hilang | Timeout, backoff, status koneksiUI, antrean lokal dengan pemberitahuan, rekey saat bergabung ulang | Target NFR-05 |
| Key compromise | Kebocoran isi dan identitas | Rotasi, revocation, hapus trust, rekey grup, prosedur insiden yang perlu disusun | Rencana, belum diuji |
| Versi protokol berbeda | Pesan ditolak atau salah arti | Versioning envelope, negosiasi kapabilitas saat pairing, pesan ketidakcocokan yang jelas, ADR terkait | Target OSDA Protocol v1 |

---

## 6. Checklist tinjauan keamanan (belum dijalankan)

| # | Pemeriksaan | Status |
| --- | --- | --- |
| 1 | Kunci privat hanya di Keystore/Keychain, tidak terekspor | Belum diverifikasi |
| 2 | QR pairing memuat nonce dan fingerprint terverifikasi | Belum diverifikasi |
| 3 | Seluruh payload terenkripsi; relay hanya ciphertext | Belum diverifikasi |
| 4 | Validasi schema, ukuran, versi, dan kapabilitas pesan masuk | Belum diverifikasi |
| 5 | Replay protection aktif dengan batas memori | Belum diverifikasi |
| 6 | Rotasi & pencabutan kunci diuji pada grup | Belum diverifikasi |
| 7 | Tidak ada kunci/isi pesan/lokasi di log dan crash report | Belum diaudit |
| 8 | SBOM dan lisensi dependency diperiksa | Belum diaudit |
| 9 | Review Security dilakukan untuk setiap perubahan sensitif | Proses disepakati, belum ada PR sensitif |
| 10 | Riwayat insiden dan prosedur respons ditulis | Belum tersedia |

---

## 7. Referensi internal dan eksternal

- Kebijakan kriptografi: [ADR-0010](adr/README.md) — library teraudit, E2EE, tanpa algoritma buatan sendiri.
- Serialisasi kandidat: [ADR-0009](adr/README.md) — Protocol Buffers masih **Proposed**.
- Penyimpanan lokal: [ADR-0011](adr/README.md) — SQLite.
- Rencana pembuktian: [POC_PLAN.md](POC_PLAN.md), khususnya POC-07.
- Android Keystore: https://developer.android.com/privacy-and-security/keystore
- Apple Keychain Services: https://developer.apple.com/documentation/security/keychain_services
- Protocol Buffers: https://protobuf.dev/
- Persetujuan perubahan keamanan wajib melalui Project Owner dan Security Agent sebelum rilis.
