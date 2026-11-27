# ADR-0007: Opus sebagai Codec Audio Awal

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA Radio mengutamakan suara sebagai fungsi inti. Karena koneksi bersifat offline dan kondisi jaringan dapat berubah, codec perlu dewasa, terbuka, dan mampu bekerja pada bitrate serta ukuran frame yang fleksibel. Belum ada pengukuran kualitas atau konsumsi daya pada OPPO A60, sehingga parameter di bawah adalah **titik awal eksperimen**, bukan hasil optimasi.

Prinsip yang dipegang:

- gunakan standar terbuka yang sudah ada, bukan format propietari;
- jangan mengklaim kualitas atau latensi sebelum diukur;
- codec adalah bagian dari pipeline audio ([ADR-0008](0008-audio-pipeline.md)), bukan pengganti transport atau routing.

## Keputusan

Kami memilih **Opus (RFC 6716)** sebagai codec audio untuk OSDA Radio.

- Konfigurasi awal untuk eksperimen: **mono**, **16–24 kHz**, **frame 20 ms**.
- Parameter tersebut dapat diubah berdasarkan hasil pengujian nyata, tetapi perubahan yang bersifat struktural harus dicatat.
- Opus dipakai untuk jalur real-time; jalur reliable untuk pesan non-suara diatur terpisah ([ADR-0008](0008-audio-pipeline.md)).
- Implementasi memakai library Opus yang sudah ada dan terawat; kami tidak menulis codec sendiri.
- Pengujian kualitas dan konsumsi daya menjadi bagian dari rencana POC, bukan klaim pada ADR ini.

## Alternatif yang Dipertimbangkan

1. **Speex** — lebih tua dan lebih sedikit didukung; Opus lebih relevan untuk komunikasi suara modern.
2. **AAC/HE-AAC** — baik untuk streaming musik, tetapi tidak dioptimalkan untuk latensi komunikasi dua arah.
3. **PCM tanpa kompresi** — paling sederhana, tetapi boros bandwidth untuk radio offline; dapat dipakai sebagai baseline uji, bukan format utama.
4. **Codec propietari** — bertentangan dengan prinsip keterbukaan protokol ([ADR-0013](0013-source-strategy.md)).

## Konsekuensi

- Positif: standar terbuka, tersedia di banyak platform, dan sesuai untuk komunikasi suara real-time.
- Positif: parameter awal memberi titik berangkat yang jelas untuk eksperimen.
- Negatif: hasil kualitas dan latensi belum terukur di perangkat; angka apa pun harus berasal dari pengujian.
- Negatif: penggunaan library native menambah kebutuhan integrasi dengan modul audio Android ([ADR-0001](0001-cross-platform.md)).
- Netral: pilihan codec tidak menentukan transport; Nearby Connections tetap hanya POC ([ADR-0004](0004-nearby-connections.md)).

## Catatan Implementasi

- Siapkan modul audio native dengan Opus; Flutter hanya mengontrol status dan UI, bukan memproses sampel audio.
- Uji dengan frame 20 ms terlebih dahulu; catat pengaturan sample rate dan bitrate secara eksplisit di log.
- Jangan menuliskan angka MOS, latensi, atau bitrate hasil tanpa data pengukuran yang sebenarnya.
- Jika hasil eksperimen mendorong perubahan besar (misalnya pindah codec), buat ADR baru sesuai aturan [README](README.md).

## Referensi

- RFC 6716 — Defined Audio Codec for the Internet: https://www.rfc-editor.org/rfc/rfc6716
- Situs resmi Opus: https://opus-codec.org/
- Terkait: [ADR-0008](0008-audio-pipeline.md), [ADR-0013](0013-source-strategy.md)
