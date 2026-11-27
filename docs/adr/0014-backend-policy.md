# ADR-0014: Kebijakan Backend OSDA

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

Visi OSDA adalah **"Stay Connected. Without Internet."** Fungsi inti — percakapan suara dan pesan antar perangkat nearby — harus bekerja tanpa koneksi internet dan tanpa server. Jika backend menjadi prasyarat, visi tersebut gugur. Namun ada kebutuhan yang mungkin muncul kelak, misalnya distribusi konfigurasi, telemetri sukarela, atau sinkronisasi saat perangkat kembali online.

Kebijakan ini juga menegaskan bahwa arsitektur tidak boleh diam-diam mengandaikan server untuk E2EE ([ADR-0010](0010-cryptography.md)) atau penyimpanan ([ADR-0011](0011-local-storage.md)).

## Keputusan

Kami menetapkan:

- **Tidak ada backend wajib** untuk fungsi offline OSDA. Discovery, koneksi, pengiriman pesan, dan penyimpanan lokal harus dapat berjalan tanpa server.
- Backend bersifat **opsional di masa depan** dan hanya boleh menambah kapabilitas, bukan menjadi syarat operasional.
- Jika server ditambahkan, ia tidak boleh menjadi tempat kunci E2EE berada dan tidak boleh membaca isi percakapan.
- Arsitektur aplikasi tidak boleh menunda fungsionalitas inti menunggu ketersediaan jaringan atau server.
- Setiap penambahan layanan server memerlukan ADR baru yang menjelaskan kebutuhan, alternatif offline, dan dampak terhadap visi.

## Alternatif yang Dipertimbangkan

1. **Backend-first dengan sinkronisasi cloud** — memudahkan manajemen, tetapi bertentangan dengan visi tanpa internet dan menambah ketergantungan.
2. **Server relay untuk semua pesan** — menyederhanakan routing, tetapi menghilangkan sifat peer-to-peer dan melemahkan E2EE.
3. **Backend opsional sejak awal tanpa implementasi** — risiko tersembunyi: kode mulai bergantung pada endpoint yang belum ada; ditolak.
4. **Tidak pernah ada server** — terlalu kaku untuk kebutuhan masa depan; ditolak karena visi tidak melarang server opsional.

## Konsekuensi

- Positif: fungsi inti tetap dapat dijalankan dan diuji secara lokal.
- Positif: desain E2EE menjadi konsisten karena tidak ada pihak pusat yang memegang kunci.
- Negatif: fitur yang bergantung pada data global (misalnya direktori pengguna) harus dirancang ulang atau ditunda.
- Negatif: tim harus disiplin memisahkan kode offline dari kode opsional agar ketergantungan tidak muncul diam-diam.
- Netral: keputusan ini tidak menyatakan bahwa server saat ini sudah ada atau sudah diuji.

## Catatan Implementasi

- Gunakan kontrak transport dan penyimpanan lokal sebagai satu-satunya dasar POC ([ADR-0003](0003-transport-abstraction.md), [ADR-0011](0011-local-storage.md)).
- Hindari konfigurasi yang mewajibkan URL server saat aplikasi start.
- Jika telemetri dipertimbangkan, jadikan opt-in dan catat dalam ADR tersendiri.
- Jangan mengklaim "100% offline" untuk fitur yang belum diuji; batasi klaim pada fungsi inti yang direncanakan.

## Referensi

- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0010](0010-cryptography.md), [ADR-0011](0011-local-storage.md), [ADR-0013](0013-source-strategy.md)
