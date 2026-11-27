# RESEARCH DOSSIER — Ringkasan Riset OSDA

| Field | Nilai |
| --- | --- |
| Brand | **OSDA** |
| Produk utama | **OSDA Radio** |
| Visi | **Stay Connected. Without Internet.** |
| Status dokumen | Ringkasan literatur — **bukan hasil pengujian perangkat** |
| Terakhir diperbarui | 2026-11-27 |

> **Catatan kejujuran:** Dossier ini merangkum temuan literatur dan keputusan arsitektur yang sudah disepakati. Semua yang belum dijalankan di perangkat diberi label **target eksperimen, bukan jaminan**. Hingga tanggal di atas, Flutter/Java/adb belum terdeteksi, OPPO A60 belum tersambung, iPhone tidak tersedia, dan macOS/Xcode tidak ada.

---

## 1. Tiga dossier research

| Dossier | Fokus | Temuan utama | Status validasi |
| --- | --- | --- | --- |
| **Dossier A — Konektivitas** | API jaringan lintas platform | Nearby Connections tersedia di Android/iOS (melalui API/plugin Flutter) untuk discovery & koneksi P2P; Multipeer Connectivity Apple telah deprecated → arah iOS adalah **Network Framework**; iOS 26 membuka **Wi-Fi Aware** pada iPhone 12+ (perlu diverifikasi lagi terhadap dokumentasi resmi Apple); ada **batasan background** untuk discover/connect pada banyak API. | Literatur; kompatibilitas lintas perangkat dan perilaku background **belum diuji** |
| **Dossier B — Hardware & Perangkat** | Perangkat uji nyata | OPPO A60 (CPH2631), Android 14 / ColorOS 14 menjadi perangkat validasi utama. Kemampuan Wi-Fi Direct/Aware bergantung hardware → perlu capability detection. iPhone belum tersedia; macOS/Xcode tidak ada → iOS tidak dapat dibangun atau ditandatangani. | Analisis hardware; ADB belum tersambung |
| **Dossier C — Alternatif & Kelayakan** | Teknologi, lisensi, hukum | Rust ditunda (ADR-0015); Protobuf adalah kandidat serialisasi (ADR-0009, Proposed); E2EE memakai library teraudit; backend tidak wajib; **nama brand OSDA perlu pemeriksaan hukum** (PDKI, kelas merek, domain, nama perusahaan). | Riset + keputusan arsitektur; cek merek belum selesai |

---

## 2. Temuan kunci dan konsekuensinya

| Temuan | Penjelasan | Konsekuensi untuk OSDA | Label status |
| --- | --- | --- | --- |
| Nearby Connections lintas platform | Google menyediakan Nearby Connections untuk Android dan iOS; plugin Flutter tersedia | Dipakai sebagai **transport POC pertama** (ADR-0004), bukan fondasi permanen | Target eksperimen POC-02; kompatibilitas lintas perangkat masih risiko terbuka |
| Multipeer Connectivity deprecated → Network Framework | Apple menggantikan pendekatan lama dengan Network Framework | iOS (future) memakai Swift + Network Framework (ADR-0006) | Rencana; belum dapat dieksekusi tanpa macOS/Xcode/iPhone |
| iOS 26 Wi-Fi Aware (iPhone 12+) | Ditandai dalam riset sebagai kemampuan baru; **perlu diverifikasi terhadap dokumentasi resmi Apple** | Menjadi kandidat transport native iOS di masa depan, bukan komitmen saat ini | Literatur, belum diverifikasi di perangkat |
| Batasan background | Android/iOS membatasi discovery, advertising, dan koneksi saat aplikasi di background/layar mati | PTT/relay background **tidak boleh diklaim** sampai diuji (POC-06/POC-09) | Belum diuji |
| Perbedaan hardware | Wi-Fi Direct/Aware tidak tersedia seragam di semua perangkat | Capability detection dan matriks kompatibilitas wajib (ADR-0005) | Belum diuji |
| Merek OSDA perlu cek hukum | Nama/brand dapat bentrok; perlu pengecekan PDKI, kelas merek, domain, dan nama perusahaan | Owner + Research Agent wajib menyelesaikan sebelum rilis | Belum selesai |

---

## 3. Keputusan final arsitektur (ringkasan)

| Area | Keputusan | Status |
| --- | --- | --- |
| Brand | **OSDA** (nama final, bukan singkatan wajib) | Final |
| Produk utama | **OSDA Radio** | Final |
| Platform | Android + iOS bertahap | Android-first |
| UI | Flutter (satu basis kode; lima tab: Radio, Chat, Locate, Network, Settings) | Accepted — ADR-0001 |
| Native Android | Kotlin | Accepted — ADR-0002 |
| Native iOS | Swift (future) | Future — ADR-0006 |
| Shared core | Rust ditunda sampai kebutuhan terbukti | Deferred — ADR-0015 |
| Transport awal | Nearby Connections (POC) | POC — ADR-0004 |
| Native networking | Wi-Fi Direct / Wi-Fi Aware (bergantung hardware) | Research — ADR-0005 |
| Apple networking | Network Framework | Future — ADR-0006 |
| Audio | Opus (RFC 6716), pipeline capture → encode → transport → decode → playback | Accepted — ADR-0007/0008 |
| Serialization | Protocol Buffers | Proposed — ADR-0009 |
| Security | End-to-end encryption, library teraudit, kunci di perangkat | Accepted — ADR-0010 |
| Protocol | OSDA Protocol v1 (envelope, discovery, routing) | Draft |
| Mesh | OSDA Mesh Engine kustom, terpisah dari transport | Research — ADR-0012 |
| Storage | SQLite | Accepted — ADR-0011 |
| Backend | Tidak wajib untuk fungsi offline; server opsional di masa depan | Accepted — ADR-0014 |
| Account | Tidak wajib; identitas berbasis kunci perangkat | Accepted |

Alasan lengkap setiap keputusan ada di [ADR](adr/README.md). Dilarang mengubah pilihan di atas tanpa ADR baru yang disetujui owner.

---

## 4. Prinsip yang tidak bisa ditawar

> **OSDA tetap berfungsi sebagai aplikasi komunikasi offline walaupun fitur mesh belum tersedia.**

Keberhasilan produk **tidak** boleh bergantung pada keberhasilan OSDA Mesh. Radio 1:1, discovery, pairing, dan data lokal harus berdiri sendiri. Jika POC-09 menyimpulkan relay multi-hop belum layak, produk tetap dapat dilanjutkan dengan mencatat keterbatasan secara jujur.

Dilarang pula mengklaim "offline", "cross-platform", "background", atau "mesh" sebelum dibuktikan oleh tes reproducible. Lihat [ENGINEERING_DIRECTIVE.md](ENGINEERING_DIRECTIVE.md) bagian 12.

---

## 5. Referensi resmi

| Sumber | URL | Catatan |
| --- | --- | --- |
| Flutter — dokumentasi resmi | https://docs.flutter.dev/ | UI lintas platform |
| Flutter — platform channels | https://docs.flutter.dev/platform-integration/platform-channels | Kontrak Flutter ↔ native |
| Google Nearby Connections | https://developers.google.com/nearby/connections/overview | Transport POC; verifikasi dukungan lintas platform |
| Android Wi-Fi Aware | https://developer.android.com/guide/topics/connectivity/wifi-aware | Bergantung hardware |
| Android Wi-Fi Direct / P2P | https://developer.android.com/guide/topics/connectivity/wifip2p | Kandidat native networking |
| Apple Network Framework | https://developer.apple.com/documentation/network | Arah iOS future |
| Apple MultipeerConnectivity | https://developer.apple.com/documentation/multipeerconnectivity | Status deprecated perlu diverifikasi di halaman resmi |
| Opus — RFC 6716 | https://www.rfc-editor.org/rfc/rfc6716 | Codec audio |
| Protocol Buffers | https://protobuf.dev/ | Serialisasi kandidat |
| Android Keystore | https://developer.android.com/privacy-and-security/keystore | Penyimpanan kunci privat |
| Apple Keychain Services | https://developer.apple.com/documentation/security/keychain_services | iOS future |
| SQLite | https://www.sqlite.org/index.html | Penyimpanan lokal |
| Android USB debugging / Developer options | https://developer.android.com/studio/debug/dev-options | Langkah POC-01 |
| AlmaLinux Wiki | https://wiki.almalinux.org/ | Environment `dnf`, bukan `apt` |
| GitHub CLI | https://cli.github.com/ | `gh` 2.103.3, login `IbraDecode` |
| DJIPI / PDKI Indonesia (pengecekan merek) | https://pdki-indonesia.dgip.go.id/ | Cek ketersediaan merek OSDA |
| DGIP — Direktorat Jenderal Kekayaan Intelektual | https://www.dgip.go.id/ | Kelas merek dan pendaftaran |

URL di atas adalah sumber resmi yang menjadi rujukan; konten dapat berubah, oleh karena itu perlu diverifikasi ulang saat implementasi. Temuan dalam dossier ini **bukan** hasil benchmark atau uji perangkat.
