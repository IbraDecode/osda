# ADR-0010: Kebijakan Kriptografi

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA mengirimkan percakapan dan pesan melalui jalur nirkabel langsung antar perangkat. Karena tidak ada backend wajib ([ADR-0014](0014-backend-policy.md)), kepercayaan tidak bisa bergantung pada server pusat. Kriptografi harus melindungi kerahasiaan dan integritas pesan, tetapi tim tidak memiliki keahlian atau mandat untuk merancang algoritma atau protokol kriptografi baru.

MLS (Messaging Layer Security, RFC 9420) menarik sebagai standar untuk grup terenkripsi, tetapi belum diimplementasikan oleh tim dan belum ada bukti kesesuaiannya dengan keterbatasan transport POC.

## Keputusan

Kami menetapkan kebijakan berikut:

- **Tidak membuat algoritma kriptografi atau skema kunci sendiri.** Gunakan library kriptografi yang sudah ada, teraudit, dan terawat.
- OSDA menargetkan **end-to-end encryption (E2EE)** untuk pesan dan suara: kunci tidak boleh berada di server, karena server bukan bagian dari fungsi offline.
- Semua desain harus bergantung pada primitif standar yang tersedia di library terpilih (misalnya AEAD untuk enkripsi payload dan mekanisme pertukaran kunci yang sudah ditelaah).
- **MLS (RFC 9420) dievaluasi sebagai referensi untuk komunikasi grup**, tetapi **belum diimplementasikan sendiri** dan belum menjadi keputusan final.
- Pemilihan library konkret, manajemen kunci perangkat, dan perilaku saat kunci tidak tersedia harus dicatat lebih lanjut sebelum implementasi; perubahan yang bersifat struktural memerlukan ADR baru.
- Kode kriptografi tidak boleh ditaruh di lapisan UI Flutter ([ADR-0001](0001-cross-platform.md)).

## Alternatif yang Dipertimbangkan

1. **Mengirim data tanpa enkripsi** — ditolak karena percakapan pribadi tidak dapat dilindungi.
2. **Enkripsi di transport saja (misalnya TLS)** — tidak memenuhi E2EE karena jalur OSDA bersifat peer-to-peer dan tidak ada server sertifikat yang wajib.
3. **Mengimplementasikan MLS sendiri dari spesifikasi** — berisiko tinggi dan belum bernilai untuk POC; ditunda.
4. **Algoritma buatan sendiri** — ditolak secara tegas tanpa kecuali.

## Konsekuensi

- Positif: mengurangi risiko kesalahan desain kriptografi yang sulit ditemukan.
- Positif: E2EE sejalan dengan visi offline dan kebijakan backend opsional.
- Negatif: integrasi library native menambah kebutuhan audit versi dan pembaruan dependensi.
- Negatif: manajemen kunci pada perangkat tanpa akun pengguna masih perlu dirancang dan diuji.
- Netral: ADR ini tidak menyatakan implementasi sudah aman atau sudah diaudit; pernyataan seperti itu memerlukan bukti.

## Catatan Implementasi

- Catat nama library, versi, dan sumber audit sebelum dipakai; jangan mengandalkan versi tanpa catatan.
- Pisahkan kode kriptografi dari adapter transport agar dapat diganti mengikuti perkembangan standar.
- Jangan menuliskan "E2EE aktif" pada materi produk sebelum implementasi dan pengujian nyata tersedia.
- Evaluasi MLS dilakukan sebagai research; perubahan status memerlukan ADR baru.

## Referensi

- RFC 9420 — The Messaging Layer Security (MLS) Protocol: https://www.rfc-editor.org/rfc/rfc9420
- OWASP Cryptographic Storage Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html
- Terkait: [ADR-0011](0011-local-storage.md), [ADR-0014](0014-backend-policy.md)
