# ADR-0009: Protocol Buffers sebagai Kandidat Serialisasi

- **Status**: Proposed
- **Tanggal**: 2026-11-27

## Konteks

Pesan OSDA harus dibaca oleh implementasi di platform berbeda (Android sekarang, iOS kelak) dan tetap dapat berkembang tanpa memaksa semua perangkat memperbarui aplikasi secara bersamaan. Format serialisasi juga memengaruhi ukuran payload pada transport offline dan kompleksitas parser. Status **Proposed** digunakan karena overhead dan evolusi schema belum diuji.

Batasan yang berlaku:

- protokol tidak boleh bergantung pada vendor transport ([ADR-0003](0003-transport-abstraction.md));
- format harus dapat dikirim lewat jalur real-time maupun reliable ([ADR-0008](0008-audio-pipeline.md));
- belum ada benchmark nyata di mesin ini; segala angka overhead harus diukur, bukan dikarang.

## Keputusan

Kami mengajukan **Protocol Buffers (protobuf)** sebagai format serialisasi pesan OSDA.

- Definisi pesan disimpan dalam file `.proto` yang menjadi kontrak bersama antar implementasi.
- Sebelum status dinaikkan menjadi Accepted, kami harus menguji:
  - overhead ukuran pesan dibanding format alternatif;
  - kompatibilitas mundur dan maju saat field ditambahkan atau dihapus;
  - biaya serialisasi/deserialisasi pada perangkat target;
  - perilaku saat payload melebihi batas transport yang tersedia.
- Payload audio yang sudah dikodekan ([ADR-0007](0007-audio-codec.md)) dibungkus sebagai bytes; codec tidak diubah oleh format pesan.
- Perubahan schema yang merusak kompatibilitas wajib melalui ADR atau catatan perubahan protokol yang jelas.

## Alternatif yang Dipertimbangkan

1. **JSON** — mudah dibaca dan di-debug, tetapi lebih verbose dan evolusi tipe kurang ketat.
2. **CBOR / MessagePack** — ringkas, tetapi ekosistem dan dukungan lintas bahasa perlu dievaluasi tersendiri.
3. **Format biner buatan sendiri** — memberi kontrol penuh, tetapi bertentangan dengan prinsip tidak membuat standar sendiri tanpa kebutuhan yang terbukti.
4. **FlatBuffers** — akses tanpa deserialisasi penuh menarik, tetapi menambah kompleksitas; perlu ADR jika dipilih.

## Konsekuensi

- Positif: kontrak schema yang jelas dan dukungan lintas bahasa yang luas.
- Positif: evolusi field dapat diatur jika aturan kompatibilitas diikuti.
- Negatif: memerlukan toolchain protobuf dan disiplin versi schema.
- Negatif: status Proposed berarti implementasi produksi tidak boleh menganggap format ini final.
- Netral: pilihan format tidak mengubah strategi kriptografi ([ADR-0010](0010-cryptography.md)) atau penyimpanan ([ADR-0011](0011-local-storage.md)).

## Catatan Implementasi

- Siapkan file `.proto` minimal untuk pesan teks, suara, dan kontrol sebelum pengujian.
- Catat hasil uji overhead dan evolusi schema sebagai data; jangan menulis angka tanpa pengukuran.
- Uji dengan adapter transport tiruan terlebih dahulu ([ADR-0003](0003-transport-abstraction.md)).
- Karena statusnya Proposed, perubahan ke Accepted harus melalui ADR baru dengan bukti pengujian.

## Referensi

- Protocol Buffers documentation: https://protobuf.dev/
- Protobuf language guide (proto3): https://protobuf.dev/programming-guides/proto3/
- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0007](0007-audio-codec.md), [ADR-0008](0008-audio-pipeline.md)
