# ADR-0008: Pemisahan Pipeline Audio

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA Radio harus mengirim suara melalui transport yang dapat berubah-ubah ([ADR-0003](0003-transport-abstraction.md)). Jika capture, encoding, pengiriman, decoding, dan playback digabung dalam satu komponen, setiap perubahan transport atau codec akan merusak seluruh rantai. Selain itu, suara langsung (real-time) dan pesan teks yang harus sampai utuh (reliable) memiliki kebutuhan yang berbeda: pengulangan paket yang terlambat tidak berguna untuk percakapan, tetapi sangat penting untuk teks.

Belum ada pengujian pada perangkat nyata; keputusan ini bersifat struktural dan tidak menyatakan hasil performa.

## Keputusan

Kami memisahkan pipeline audio menjadi tahapan yang jelas:

**capture → encoding → transport → decoding → playback**

- Setiap tahap memiliki kontrak input/output sendiri dan dapat diuji terpisah, termasuk dengan data sintetis.
- Modul native Android menangani capture dan playback serta pemanggilan codec ([ADR-0001](0001-cross-platform.md), [ADR-0007](0007-audio-codec.md)).
- Transport hanya menerima payload yang sudah dikodekan dan tidak mengetahui format audio.
- Kami membedakan dua jalur pengiriman:
  - **Real-time** untuk suara: paket terlambat lebih baik dibuang daripada menunda playback.
  - **Reliable** untuk teks/data: pengiriman harus sampai dan terurut, dengan mekanisme ulang sesuai kemampuan transport.
- Pemilihan jalur menjadi informasi kapabilitas transport ([ADR-0003](0003-transport-abstraction.md)) dan masukan routing ([ADR-0012](0012-mesh-routing.md)).
- UI Flutter tidak ikut memproses sampel audio; ia hanya mengontrol sesi dan status.

## Alternatif yang Dipertimbangkan

1. **Pipeline terpadu dengan satu callback besar** — lebih cepat ditulis, tetapi sulit diuji dan tidak modular.
2. **Semua data dikirim reliable** — menjamin teks sampai, tetapi dapat menunda suara secara tidak dapat diterima; ditolak untuk jalur real-time.
3. **Semua data dikirim real-time tanpa jaminan** — sederhana, tetapi tidak sesuai untuk pesan teks yang harus utuh.
4. **Memproses audio di Dart** — mengurangi kode native, tetapi menambah beban dan kompleksitas jembatan; ditolak untuk POC.

## Konsekuensi

- Positif: perubahan codec atau transport tidak merusak tahapan lain.
- Positif: perlakuan berbeda antara suara dan teks menjadi eksplisit dan dapat diuji.
- Negatif: lebih banyak kontrak antar-modul yang harus dijaga dan didokumentasikan.
- Negatif: perlu penanganan jitter dan urutan paket pada sisi penerima; implementasinya masih menjadi pekerjaan POC.
- Netral: tidak ada klaim bahwa kualitas audio sudah baik atau latensi sudah memenuhi syarat.

## Catatan Implementasi

- Gunakan data uji sintetis untuk menguji encoding/decoding sebelum perangkat fisik tersedia.
- Catat mode pengiriman (real-time/reliable) pada setiap percobaan transport.
- Hindari asumsi bahwa Nearby Connections mendukung semua mode yang dibutuhkan; verifikasi melalui adapter ([ADR-0004](0004-nearby-connections.md)).
- Jangan menjanjikan kualitas audio, latensi, atau keberhasilan pengujian tanpa hasil terukur.

## Referensi

- RFC 6716 (Opus): https://www.rfc-editor.org/rfc/rfc6716
- Dokumentasi Android Audio (AudioRecord/AudioTrack): https://developer.android.com/reference/android/media/AudioRecord
- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0007](0007-audio-codec.md), [ADR-0012](0012-mesh-routing.md)
