#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

SDK="/usr/lib/android-sdk"
AAPT_JAR="$SDK/platforms/android-23/android.jar"
JAVAC_JAR="/root/android-sdk/platforms/android-35/android.jar"
AAPT2="${AAPT2:-/usr/bin/aapt2}"
R8="${R8:-/root/android-sdk/cmdline-tools/latest/lib/r8.jar}"
ZIPALIGN="${ZIPALIGN:-/usr/bin/zipalign}"
APKSIGNER="${APKSIGNER:-/usr/bin/apksigner}"

rm -rf build
mkdir -p build/classes build/gen build/apkroot/lib/arm64-v8a

"$AAPT2" compile --dir res -o build/res.zip
"$AAPT2" link -o build/base.apk -I "$AAPT_JAR" -A assets \
  --manifest AndroidManifest.xml build/res.zip --java build/gen

javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options \
  -cp "$JAVAC_JAR" -d build/classes \
  $(find src build/gen -name '*.java')

cat > build/r8.cfg <<'CFG'
-keep class com.dsh.shizukuauto.MainActivity { *; }
-keep class com.dsh.shizukuauto.BootService { *; }
-keep class com.dsh.shizukuauto.BootReceiver { *; }
-keep class com.dsh.shizukuauto.SilentInstallService { *; }
-keep class com.dsh.shizukuauto.UpdateInstallReceiver { *; }
-keep class com.dsh.shizukuauto.IInstallService { *; }
-keep class com.dsh.shizukuauto.IInstallService$Stub { *; }
-keep class com.dsh.shizukuauto.IInstallCallback { *; }
-keep class com.dsh.shizukuauto.IInstallCallback$Stub { *; }
CFG
java -cp "$R8" com.android.tools.r8.R8 --min-api 23 \
  --lib "$JAVAC_JAR" --output build --pg-conf build/r8.cfg \
  $(find build/classes build/gen -name "*.class")

cp build/base.apk build/app-unsigned.apk
(cd build && zip -q app-unsigned.apk classes.dex)
cp jniLibs/arm64-v8a/*.so build/apkroot/lib/arm64-v8a/
(cd build/apkroot && zip -q -0 -r ../app-unsigned.apk lib)

"$ZIPALIGN" -f -p 4 build/app-unsigned.apk build/app-aligned.apk

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Shizuku Auto,O=DSH,C=CN" >/dev/null 2>&1
fi

"$APKSIGNER" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out ShizukuAuto.apk build/app-aligned.apk
"$APKSIGNER" verify --verbose ShizukuAuto.apk
ls -lh ShizukuAuto.apk
