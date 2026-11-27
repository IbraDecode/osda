#!/usr/bin/env bash
# OSDA-001 — Menyiapkan toolchain Android/Flutter di AlmaLinux 9.7.
# Skrip ini adalah catatan prosedur yang sudah dijalankan, bukan jaminan
# bahwa semua perintah akan identik di mesin lain. Verifikasi versi sempre
# dengan perintah di bagian BAWAH.
#
# Jangan jalankan ini mesin Ubuntu/Debian — paket memakai dnf.

set -euo pipefail

FLUTTER_VERSION="3.50.1"
FLUTTER_HASH="ae9b586f34a8443573f82ef57c3bf914a908cbf7"
CMDLINE_TOOLS_BUILD="11076708"
ANDROID_PLATFORM="android-36"
BUILD_TOOLS="36.1.0"

echo "== 1. Paket dasar (dnf) =="
# 'curl' sengaja tidak dimasukkan: AlmaLinux memakai curl-minimal dan
# paket curl penuh konflik. Binary curl sudah tersedia.
sudo dnf install -y \
  git wget unzip zip xz tar \
  clang cmake make gcc-c++ pkg-config gtk3-devel libstdc++-devel \
  java-17-openjdk-devel ninja-build which file

echo "== 2. Flutter SDK =="
sudo mkdir -p /opt/flutter
curl -fsSL \
  "https://storage.googleapis.com/flutter_infra_release/releases/stable/linux/flutter_linux_${FLUTTER_VERSION}-stable.tar.xz" \
  -o /tmp/flutter_linux_${FLUTTER_VERSION}-stable.tar.xz
sudo tar -xf /tmp/flutter_linux_${FLUTTER_VERSION}-stable.tar.xz \
  -C /opt/flutter --strip-components=1
/opt/flutter/bin/flutter --disable-analytics
/opt/flutter/bin/flutter config --android-sdk /opt/android-sdk

echo "== 3. Android SDK command-line tools =="
sudo mkdir -p /opt/android-sdk/cmdline-tools
curl -fsSL \
  "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip" \
  -o /tmp/commandlinetools.zip
sudo unzip -q /tmp/commandlinetools.zip -d /tmp/cmdline-tools-extract
sudo mv /tmp/cmdline-tools-extract/cmdline-tools \
  /opt/android-sdk/cmdline-tools/latest

echo "== 4. Lisensi & paket SDK =="
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
yes | /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null
/opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --install \
  "platform-tools" \
  "platforms;${ANDROID_PLATFORM}" \
  "build-tools;${BUILD_TOOLS}"

echo "== 5. Environment permanen =="
sudo tee /etc/profile.d/osda-env.sh > /dev/null <<'EOF'
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export PATH="/opt/flutter/bin:/opt/android-sdk/platform-tools:/opt/android-sdk/cmdline-tools/latest/bin:$PATH"
EOF
sudo chmod +x /etc/profile.d/osda-env.sh

echo "== 6. Catatan =="
echo "Paket 'android-tools' dari dnf sengaja DITIADAKAN agar tidak ada dua binary adb."
echo "Gunakan adb dari /opt/android-sdk/platform-tools."
echo ""
echo "Verifikasi:"
echo "  source /etc/profile.d/osda-env.sh"
echo "  flutter doctor -v"
echo "  adb version"
echo "  adb devices"
echo "  flutter devices"
echo ""
echo "Status perangkat fisik harus dicekan manual. Skrip ini TIDAK membuktikan"
echo "bahwa OPPO A60 tersambung atau bahwa aplikasi berjalan di perangkat."
