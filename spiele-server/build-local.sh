#!/bin/bash
# Manueller APK-Build ohne Gradle (aapt2/javac/d8/zipalign/apksigner).
# WICHTIG: --min-sdk-version/--target-sdk-version nicht weglassen,
# sonst fehlt uses-sdk und Android 14+ verweigert die Installation.
set -e
export JAVA_HOME=${JAVA_HOME:-$HOME/workspace/.tools/jdk-17.0.21.1+2}
export PATH=$JAVA_HOME/bin:$PATH
BT=$HOME/workspace/.tools/android-sdk/build-tools/34.0.0
AJ=$HOME/workspace/.tools/android-sdk/platforms/android-34/android.jar
HERE=$(cd "$(dirname "$0")" && pwd)
SRC=$HERE/app/src/main
W=/tmp/spiele-build; rm -rf $W; mkdir -p $W/classes $W/dex
sed 's|<manifest |<manifest package="de.semmel.spieleserver" |' $SRC/AndroidManifest.xml > $W/AndroidManifest.xml
$BT/aapt2 compile --dir $SRC/res -o $W/res.zip
$BT/aapt2 link -o $W/unsigned.apk -I $AJ --manifest $W/AndroidManifest.xml \
  -A $SRC/assets --min-sdk-version 26 --target-sdk-version 34 --version-code 17 --version-name 2.6 $W/res.zip
ZX=$HOME/workspace/.tools/zxing-core-3.5.3.jar
if [ ! -f $ZX ]; then
  curl -sL -o $ZX https://repo1.maven.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar
fi
find $SRC/java -name '*.java' > $W/sources.txt
javac -encoding UTF-8 -source 17 -target 17 -classpath $AJ:$ZX -d $W/classes @$W/sources.txt
$BT/d8 --lib $AJ --min-api 26 --output $W/dex $(find $W/classes -name '*.class') $ZX
(cd $W && zip -q unsigned.apk -j dex/classes.dex)
$BT/zipalign -f -p 4 $W/unsigned.apk $W/aligned.apk
KS=$HOME/workspace/spiele-server-signing.keystore
if [ ! -f $KS ]; then
  keytool -genkeypair -keystore $KS -storepass spiele-server -keypass spiele-server \
    -alias spiele -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Spiele-Server, O=Semmel, C=DE"
fi
OUT=${1:-$HOME/workspace/your_files/spiele-server-v2.6.apk}
$BT/apksigner sign --ks $KS --ks-pass pass:spiele-server --key-pass pass:spiele-server \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out $OUT $W/aligned.apk
$BT/apksigner verify --verbose $OUT
$BT/aapt2 dump badging $OUT | head -5
ls -la $OUT
