#!/usr/bin/env bash
# OSDA-001 — Sisa pemeriksaan POC-01 yang memerlukan perangkat fisik.
# Jalankan setelah OPPO A60 disambungkan lewat USB dengan USB Debugging aktif.
#
# Skrip ini TIDAK mengklaim lulus sebelum adb devices menunjukkan status device.

set -uo pipefail

APK="${1:-/tmp/opencode/osda_smoke/build/app/outputs/flutter-apk/app-debug.apk}"
GAGAL=0

echo "== 1. Daftar perangkat =="
adb devices
STATUS=$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')

if [[ -z "$STATUS" ]]; then
  echo ""
  echo "BELUM ADA PERANGKAT. Tidak ada langkah berikutnya yang dijalankan."
  echo "Periksa: kabel USB, mode File Transfer/MTP, USB Debugging, dan prompt RSA di layar HP."
  echo "Status 'unauthorized' = izin belum diberikan; 'offline' = koneksi bermasalah."
  exit 2
fi

echo ""
echo "Perangkat terpilih: $STATUS"

echo "== 2. Identitas perangkat (dicatat apa adanya) =="
echo -n "Model       : "; adb -s "$STATUS" shell getprop ro.product.model
echo -n "Merek       : "; adb -s "$STATUS" shell getprop ro.product.brand
echo -n "Android     : "; adb -s "$STATUS" shell getprop ro.build.version.release
echo -n "SDK         : "; adb -s "$STATUS" shell getprop ro.build.version.sdk

echo "== 3. Cek dukungan Wi-Fi Aware lewat API =="
# Ini hanya membaca fitur sistem. Hasil negatif TIDAK berarti perangkat gagal
# memakai OSDA — adapter lain tetap tersedia (lihat ADR-0005).
adb -s "$STATUS" shell pm list features | grep -i 'wifi.*aware' \
  || echo "Fitur Wi-Fi Aware tidak dilaporkan oleh sistem."

echo "== 4. APK =="
if [[ ! -f "$APK" ]]; then
  echo "APK tidak ditemukan: $APK"
  echo "Bangun dulu: flutter build apk --debug --no-tree-shake-icons --no-pub"
  exit 3
fi
ls -lh "$APK"
sha256sum "$APK"

echo "== 5. Pemasangan =="
if adb -s "$STATUS" install -r "$APK"; then
  echo "PASANG: Berhasil"
else
  echo "PASANG: Gagal"
  GAGAL=1
fi

echo "== 6. Verifikasi paket terpasang =="
adb -s "$STATUS" shell pm list packages | grep 'id.osda.lab.osda_smoke' \
  || { echo "Paket tidak ditemukan setelah pemasangan."; GAGAL=1; }

if [[ "$GAGAL" -eq 0 ]]; then
  echo ""
  echo "POC-01 kriteria perangkat: LULUS. Catat output ini ke docs/POC-01-REPORT.md."
else
  echo ""
  echo "POC-01 kriteria perangkat: BELUM LULUS. Catat kegagalan apa adanya."
fi

exit "$GAGAL"
