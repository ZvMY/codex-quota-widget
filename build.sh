#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${PLATFORM:?path to API 35 android.jar}"
: "${BT:?path to Android build-tools 35.0.0}"
: "${ECJ:?path to ecj 3.38.0 jar}"
: "${SIGNKEY:?path to signing keystore}"
: "${SIGNPASS:?keystore password}"
mkdir -p ../scratch ../shared
OUT=$(mktemp -d "$PWD/../scratch/build-XXXXXX")
mkdir -p "$OUT"/{classes,gen,dex}
echo "$OUT"
SRC=app/src/main
sed 's/<manifest /<manifest package="local.yuqi.quota" android:versionCode="17" android:versionName="1.8.4" /' "$SRC/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/resources.zip"
"$BT/aapt2" link -I "$PLATFORM" --manifest "$OUT/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 --java "$OUT/gen" -o "$OUT/base.apk" "$OUT/resources.zip"
java -jar "$ECJ" -proc:none -1.8 -encoding UTF-8 -bootclasspath "$PLATFORM:$BT/core-lambda-stubs.jar" -d "$OUT/classes" "$OUT/gen" "$SRC/java"
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$PLATFORM" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q "$OUT/base.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
java -jar "$BT/lib/apksigner.jar" sign --ks "$SIGNKEY" --ks-pass env:SIGNPASS --out "$OUT/Quota.apk" "$OUT/aligned.apk"
java -jar "$BT/lib/apksigner.jar" verify --verbose --print-certs "$OUT/Quota.apk"
"$BT/aapt2" dump badging "$OUT/Quota.apk" | sed -n "1,18p"
cp "$OUT/Quota.apk" ../shared/Quota-1.8.4.apk
