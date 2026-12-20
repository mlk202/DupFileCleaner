#!/bin/bash
# ==================================================================
#  DupFileCleaner - Mac paketi olusturma (bir Mac uzerinde calistirin)
#  Sonuc: dist-mac/DupFileCleaner-Mac.dmg        (Apple islemcili Mac: M1, M2...)
#     ya: dist-mac/DupFileCleaner-Mac-Intel.dmg  (Intel islemcili Mac)
#  Paket, calistirildigi Mac'in islemci turu icin olusur. GitHub Actions ikisini de
#  otomatik uretip release'e ekler; elle calistirmak sadece deneme icindir.
#  Gereken: JDK 17 veya daha yenisi (jpackage JDK ile birlikte gelir)
#  Calistirmak icin proje klasorunde:  ./scripts/package-mac.sh
# ==================================================================
set -e
cd "$(dirname "$0")/.."

# Surum numarasi tek yerden okunur: desktop/build.gradle
VERSION="$(sed -n "s/^version = '\(.*\)'/\1/p" desktop/build.gradle)"
if [ -z "$VERSION" ]; then
  echo "HATA: desktop/build.gradle icinde surum bulunamadi."
  exit 1
fi

# JDK: once JAVA_HOME (GitHub Actions bunu ayarlar), yoksa Mac'in kendi aracindan
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/jpackage" ]; then
  JDK_HOME="$JAVA_HOME"
elif ! JDK_HOME="$(/usr/libexec/java_home -v 17+ 2>/dev/null)"; then
  echo "HATA: Java 17 veya daha yeni bir JDK bulunamadi."
  echo "  https://adoptium.net adresinden 'Temurin 21' (macOS .pkg) indirip kurun, sonra tekrar deneyin."
  exit 1
fi
JPACKAGE="$JDK_HOME/bin/jpackage"

if [ "$(uname -m)" = "arm64" ]; then
  OUT_NAME="DupFileCleaner-Mac.dmg"
else
  OUT_NAME="DupFileCleaner-Mac-Intel.dmg"
fi
echo "Surum: $VERSION   Islemci: $(uname -m)   JDK: $JDK_HOME"

echo "[1/3] Uygulama derleniyor..."
chmod +x gradlew
./gradlew :desktop:collectJars --no-daemon

echo "[2/3] Mac uygulamasi olusturuluyor (1-2 dakika surebilir)..."
rm -rf dist-mac
# Disk goruntusu olusturma bazen "kaynak mesgul" hatasi verir; bir kez daha denenir
for attempt in 1 2 3; do
  if "$JPACKAGE" --type dmg \
      --name DupFileCleaner \
      --app-version "$VERSION" \
      --vendor "DupFileCleaner" \
      --input desktop/build/jpackage-input \
      --main-jar "desktop-$VERSION.jar" \
      --main-class com.dupfilecleaner.desktop.Launcher \
      --icon desktop/src/main/resources/com/dupfilecleaner/desktop/icons/app.icns \
      --java-options "-Dfile.encoding=UTF-8" \
      --dest dist-mac; then
    break
  fi
  if [ "$attempt" = 3 ]; then exit 1; fi
  echo "Tekrar deneniyor..."
  sleep 5
done

echo "[3/3] Dosya adi duzenleniyor..."
mv "dist-mac/DupFileCleaner-$VERSION.dmg" "dist-mac/$OUT_NAME"

echo
echo "TAMAM!"
echo "  Dosya: dist-mac/$OUT_NAME"
echo "  Kurmak icin dosyayi acip DupFileCleaner'i Applications klasorune surukleyin."
