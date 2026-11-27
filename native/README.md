# Adapter native

Direktori ini disiapkan untuk kode native yang berhubungan langsung dengan hardware dan sistem operasi.

| Platform | Modul | Status |
| --- | --- | --- |
| Android (`android/`) | osda_connectivity, osda_audio, osda_lifecycle, osda_security | Akan diimplementasikan dalam Kotlin |
| iOS (`ios/`) | OSDAConnectivity, OSDAAudio, OSDALifecycle, OSDASecurity | Future, butuh macOS + Xcode |

Aturan: adapter **dilarang** memuat business logic. Semua keputusan ada di OSDA Core. Adapter hanya menangani kemampuan native masing-masing OS dan batasan lifecycle-nya.

Folder kosong sengaja tidak diisi dengan file placeholder agar build tidak rumit. Struktur final mengikuti [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md).
