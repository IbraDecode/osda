# Kebijakan Keamanan OSDA

## Prinsip

- Komunikasi offline tetap bisa disadap atau dipalsukan. Keamanan dibangun sejak fondasi.
- Kita **tidak** membuat algoritma kriptografi sendiri. Gunakan library teraudit.
- Perangkat relay hanya boleh meneruskan data terenkripsi. Relay tidak boleh membaca pesan pribadi atau isi suara.
- Data sensitif tidak boleh masuk ke log.

## Identitas dan pairing

Setiap instalasi memiliki Device ID dan pasangan kunci kriptografis. Kunci privat disimpan di Android Keystore / Apple Keychain. Tidak diperlukan nomor telepon atau akun online.

Pairing memakai QR + verifikasi fingerprint oleh pengguna. Perangkat hanya masuk daftar tepercaya setelah pengguna menyetujui.

Detail threat model ada di [docs/SECURITY.md](docs/SECURITY.md).

## Melaporkan kerentanan

Jangan membuka issue publik untuk kerentanan. Kirim laporan ke `ibradecode@gmail.com` dengan:

1. Deskripsi masalah dan dampaknya.
2. Langkah reproduksi.
3. Versi kode / commit yang terdampak.
4. Bukti konseptual (jangan sertakan data sensitif nyata).

Kami akan mengonfirmasi penerimaan, menyelidiki, dan menyepakati waktu perbaikan sebelum publikasi.

## Cakupan

Spesifikasi protokol, core SDK, dan dokumentasi publik berada di repository ini. Aplikasi resmi bersifat private. Laporan untuk komponen private tetap diterima lewat alamat di atas.

---

OSDA — Stay Connected. Without Internet.
