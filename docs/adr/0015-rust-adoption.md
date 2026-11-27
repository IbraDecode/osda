# ADR-0015: Adopsi Rust Ditunda

- **Status**: Deferred
- **Tanggal**: 2026-11-27

## Konteks

Rust sering dipertimbangkan untuk komponen bersama (shared core) yang perlu berjalan di beberapa platform dengan kontrol memori dan performa yang baik. Namun OSDA saat ini masih dalam fase POC Android-first: Flutter untuk UI, Kotlin untuk modul native, dan rencana Swift untuk iOS ([ADR-0001](0001-cross-platform.md), [ADR-0002](0002-android-first.md), [ADR-0006](0006-ios-networking.md)). Belum ada bukti bahwa duplikasi logika antar platform menjadi masalah nyata, dan toolchain Rust belum dipasang di mesin ini.

Menambahkan bahasa dan toolchain baru tanpa kebutuhan yang terbukti akan memperlambat POC dan melanggar aturan "tidak menambah teknologi baru tanpa ADR".

## Keputusan

Kami memutuskan untuk **menunda adopsi Rust**.

- Rust **tidak** dimasukkan ke dalam stack POC saat ini.
- Komponen bersama ditulis dalam bentuk spesifikasi dan kontrak yang jelas ([ADR-0003](0003-transport-abstraction.md), [ADR-0009](0009-serialization.md)), dengan implementasi per platform sesuai kebutuhan.
- Evaluasi ulang Rust hanya dilakukan jika **kebutuhan shared core terbukti**, misalnya ketika logika protokol/kriptografi/routing harus diimplementasikan ulang secara identik di Android dan iOS dan biaya konsistensinya menjadi nyata.
- Syarat evaluasi ulang: adanya contoh konkret duplikasi yang bermasalah, perbandingan dengan alternatif (tetap Kotlin/Swift, atau Kotlin Multiplatform), dan bukti dari pengujian — bukan asumsi.
- Perubahan status dari Deferred menjadi sesuatu yang lain wajib melalui ADR baru.

## Alternatif yang Dipertimbangkan

1. **Rust sebagai shared core sejak awal** — menarik secara konseptual, tetapi menambah toolchain, jembatan FFI, dan kompleksitas build tanpa kebutuhan terbukti.
2. **Kotlin Multiplatform untuk kode bersama** — lebih dekat ke stack Android saat ini; perlu evaluasi terpisah jika shared core memang diperlukan.
3. **Duplikasi terkontrol dengan spesifikasi bersama** — dipilih untuk saat ini karena paling sederhana dan sesuai fase POC.
4. **C/C++ sebagai shared core** — kontrol tinggi, tetapi risiko keamanan memori; tidak dipilih.

## Konsekuensi

- Positif: fokus tetap pada POC transport, audio, dan protokol tanpa beban toolchain tambahan.
- Positif: keputusan tertunda dengan syarat yang jelas, bukan ditolak selamanya.
- Negatif: jika iOS akhirnya dibangun, ada risiko duplikasi logika; ini harus dipantau dan dicatat.
- Negatif: tidak ada klaim bahwa Rust lebih buruk atau lebih baik; belum ada perbandingan yang diukur.
- Netral: ADR ini tidak mengizinkan penambahan dependensi Rust secara diam-diam di proyek mana pun.

## Catatan Implementasi

- Jangan memasang atau menambahkan toolchain Rust ke proyek tanpa ADR baru.
- Simpan kontrak protokol dan format pesan agar implementasi ulang di platform lain tetap responsif terhadap perubahan.
- Pantau tanda-tanda duplikasi yang bermasalah selama pengembangan iOS ([ADR-0006](0006-ios-networking.md)).
- Jika evaluasi ulang dilakukan, sertakan perbandingan alternatif dan bukti, bukan perkiraan.

## Referensi

- Situs resmi Rust: https://www.rust-lang.org/
- Terkait: [ADR-0001](0001-cross-platform.md), [ADR-0002](0002-android-first.md), [ADR-0003](0003-transport-abstraction.md), [ADR-0006](0006-ios-networking.md)
