# ADR-0013: Strategi Sumber Hybrid

- **Status**: Accepted
- **Tanggal**: 2026-11-27

## Konteks

OSDA dibangun oleh tim yang terdiri dari developer dan agen AI. Protokol dan inti sistem perlu dapat ditelaah, direproduksi, dan dipakai ulang, sementara aplikasi resmi dan alat internal memiliki kebutuhan komersial serta kendala operasional tertentu. Tim juga perlu memberi batas yang jelas tentang apa yang boleh dibuka dan apa yang tidak.

Lisensi yang dipilih untuk bagian open-source harus bersifat permissive dan dikenal luas. **Apache-2.0 adalah usulan**, bukan sesuatu yang sudah diterapkan pada repositori mana pun pada ADR ini.

## Keputusan

Kami memilih **strategi sumber hybrid**:

- **Open-source**: spesifikasi protokol, core SDK, dan komponen referensi yang tidak mengandung rahasia operasional. Lisensi yang **diusulkan** adalah **Apache-2.0**.
- **Private**: aplikasi resmi OSDA Radio, alat internal, konfigurasi deployment, dan materi yang terkait dengan operasi tim.
- Batas antara keduanya mengikuti kontrak yang sudah ditetapkan: protokol tidak bergantung vendor ([ADR-0003](0003-transport-abstraction.md)), dan transport dapat diganti.
- Kode yang berasal dari agen AI tetap melalui tinjauan manusia sebelum masuk ke bagian mana pun.
- Menjadikan repositori private menjadi open-source (atau sebaliknya) memerlukan ADR baru dan persetujuan owner.

## Alternatif yang Dipertimbangkan

1. **Semua open-source** — transparan, tetapi mengungkap aplikasi resmi dan alat internal tanpa kebutuhan yang jelas.
2. **Semua private** — melindungi produk, tetapi menghambat adopsi protokol dan kolaborasi.
3. **Open-source hanya dokumentasi** — terlalu sempit untuk membangun ekosistem SDK.
4. **Lisensi copyleft (misalnya GPL) untuk core** — dapat membatasi penggunaan komersial; Apache-2.0 lebih sesuai sebagai usulan permissive.

## Konsekuensi

- Positif: protokol dapat ditelaah dan dipakai ulang tanpa membuka aplikasi resmi.
- Positif: batas yang jelas membantu agen AI dan developer menempatkan kode di tempat yang tepat.
- Negatif: diperlukan disiplin memisahkan kode core dari kode aplikasi agar tidak ada kebocoran dependensi private ke SDK.
- Negatif: status lisensi Apache-2.0 masih usulan; belum ada proses legal atau penerapan lisensi yang dinyatakan selesai.
- Netral: strategi ini tidak mengubah kebijakan backend ([ADR-0014](0014-backend-policy.md)) maupun keputusan teknis lainnya.

## Catatan Implementasi

- Tentukan struktur repositori yang memisahkan `protocol/core` dari `apps` dan `internal` sebelum publikasi apa pun.
- Jangan mengklaim repositori sudah berlisensi Apache-2.0 sebelum file lisensi dan persetujuan owner tersedia.
- Tinjau kontribusi agen AI sebelum menggabungkan, terutama untuk kode yang menyentuh kriptografi ([ADR-0010](0010-cryptography.md)).
- Perubahan strategi sumber wajib melalui ADR baru.

## Referensi

- Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
- Terkait: [ADR-0003](0003-transport-abstraction.md), [ADR-0010](0010-cryptography.md), [ADR-0014](0014-backend-policy.md)
