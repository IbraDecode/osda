# Berkontribusi ke OSDA

Terima kasih sudah berkontribusi. OSDA dibangun sebagai platform komunikasi yang dapat dipelihara jangka panjang, bukan eksperimen sekali pakai. Karena itu alur kerja dan disiplin dokumentasi penting.

## Sebelum mulai

1. Baca [README.md](README.md), [ENGINEERING_DIRECTIVE.md](docs/ENGINEERING_DIRECTIVE.md), dan [ARCHITECTURE.md](docs/ARCHITECTURE.md).
2. Baca ADR yang relevan di [docs/adr/](docs/adr/) — terutama jika perubahan menyentuh transport, audio, protokol, atau keamanan.
3. Cek [STATUS.md](docs/STATUS.md) untuk mengetahui apa yang benar-benar sudah dikerjakan.
4. Pastikan pekerjaanmu ada di backlog ([ROADMAP.md](docs/ROADMAP.md)) atau buat issue terlebih dahulu.

## Alur kerja

1. Buat issue dengan konteks, tujuan, dan kriteria penerimaan.
2. Buat branch dari `main` dengan nama: `osda-<nomor>/<slug-singkat>`.
  Contoh: `osda-004/device-discovery`.
3. Kerjakan **hanya modul yang menjadi tanggung jawabmu**. Lihat [AI_TEAM.md](docs/AI_TEAM.md).
4. Sertakan tes untuk setiap perubahan. Jangan mengklaim tes lulus tanpa menjalankannya.
5. Perbarui dokumentasi yang terdampak.
6. Buka pull request. Isi template PR dengan jujur, termasuk keterbatasan yang diketahui.
7. Architect Agent meninjau konsistensi arsitektur. Security Agent meninjau perubahan sensitif.
8. Project owner menyetujui merge.

## Aturan teknis

- Bahasa Indonesia dipakai untuk dokumentasi proyek.
- Jangan menambah dependency tanpa pemeriksaan lisensi dan keamanan.
- Jangan menambah teknologi baru tanpa ADR baru.
- Jangan mengubah keputusan `Accepted` dalam ADR tanpa proposal dan persetujuan.
- Jangan log private key, fingerprint sensitif, atau isi pesan.
- Jangan membuat algoritma kriptografi sendiri.
- Jangan menganggap Nearby Connections, Wi-Fi Aware, atau strategi Cluster sudah menyelesaikan routing mesh.
- Jangan menjanjikan operasi background / always-on sebelum diuji di perangkat nyata.

## Format laporan tugas

Setiap tugas rekayasa wajib melaporkan:

1. Tujuan.
2. Riset teknis.
3. Rencana implementasi.
4. File yang diubah.
5. Hasil tes (atau nyatakan belum dijalankan).
6. Keterbatasan yang diketahui.
7. Pembaruan dokumentasi.
8. Tugas berikutnya yang disarankan.

## Perangkat uji

Perangkat validasi saat ini adalah OPPO A60 (CPH2631) dengan Android 14 / ColorOS 14. Mesin pengembangan memakai **AlmaLinux 9.7**, sehingga perintah instalasi memakai `dnf`, bukan `apt`. iPhone dan macOS/Xcode belum tersedia.

---

OSDA — Stay Connected. Without Internet.
