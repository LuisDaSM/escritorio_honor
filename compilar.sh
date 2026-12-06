#!/bin/bash
# Compila Escritorio sin Gradle. Probado en Ubuntu 24.04.
# Dependencias:
#   sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -e
cd "$(dirname "$0")"

J=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
CLAVE=${CLAVE:-../clave.jks}          # fuera del repositorio a propósito
export CLAVE_PASS=${CLAVE_PASS:-escritorio}

rm -rf build; mkdir -p build/classes
javac -nowarn -encoding utf-8 -source 8 -target 8 -bootclasspath "$J" -d build/classes src/cr/luis/escritorio/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -I "$J" -F build/base.apk
(cd build && aapt add base.apk classes.dex >/dev/null)
zipalign -f 4 build/base.apk build/alineado.apk

# Si no existe una clave de firma, se crea una. Guárdala: sin ella no se pueden instalar actualizaciones.
[ -f "$CLAVE" ] || keytool -genkeypair -keystore "$CLAVE" -storepass "$CLAVE_PASS" -keypass "$CLAVE_PASS" \
    -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Escritorio
apksigner sign --ks "$CLAVE" --ks-pass env:CLAVE_PASS --out build/Escritorio.apk build/alineado.apk
echo "Listo: build/Escritorio.apk"
