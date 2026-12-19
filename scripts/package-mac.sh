#!/bin/bash
# ==================================================================
#  DupFileCleaner - Mac paketi olusturma (bir Mac uzerinde calistirin)
#  Sonuc: dist-mac/DupFileCleaner-Mac.dmg  (Java gomulu, siteye konacak dosya)
#  Gereken: JDK 17 veya 21 (jpackage JDK ile birlikte gelir)
#  Calistirmak icin proje klasorunde:  ./scripts/package-mac.sh
# ==================================================================
set -e
cd "$(dirname "$0")/.."

# Mac'te JDK'nin yerini sistem kendisi soyler
if ! JDK_HOME="$(/usr/libexec/java_home -v 17+ 2>/dev/null)"; then
  echo "HATA: Java 17 veya daha yeni bir JDK bulunamadi."
  echo "  https://adoptium.net adresinden 'Temurin 21' (macOS .pkg) indirip kurun, sonra tekrar deneyin."
  exit 1
fi
JPACKAGE="$JDK_HOME/bin/jpackage"
echo "Kullanilan JDK: $JDK_HOME"

echo "[1/3] Uygulama derleniyor..."
chmod +x gradlew
./gradlew :desktop:collectJars

echo "[2/3] Mac uygulamasi olusturuluyor (1-2 dakika surebilir)..."
rm -rf dist-mac
"$JPACKAGE" --type dmg \
  --name DupFileCleaner \
  --app-version 1.1.2 \
  --vendor "DupFileCleaner" \
  --input desktop/build/jpackage-input \
  --main-jar desktop-1.1.2.jar \
  --main-class com.dupfilecleaner.desktop.Launcher \
  --icon desktop/src/main/resources/com/dupfilecleaner/desktop/icons/app.icns \
  --java-options "-Dfile.encoding=UTF-8" \
  --dest dist-mac

echo "[3/3] Dosya adi duzenleniyor..."
mv dist-mac/DupFileCleaner-1.1.2.dmg dist-mac/DupFileCleaner-Mac.dmg

echo
echo "TAMAM!"
echo "  Kurmak icin:     dist-mac/DupFileCleaner-Mac.dmg dosyasini acip DupFileCleaner'i Applications klasorune surukleyin."
echo "  Siteye koymak:   dist-mac/DupFileCleaner-Mac.dmg"
echo "  Not: Bu paket sadece bu Mac'in islemci turunde calisir ($(uname -m))."
