#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$PWD"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BT="${LUMA_BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
JAR="${LUMA_ANDROID_JAR:-$SDK/platforms/android-35/android.jar}"
DEPS="${LUMA_MEDIA3_DEPS:-$ROOT/build/media3-deps}"
[[ -f "$JAR" && -x "$BT/aapt2" ]] || { echo 'Android SDK 35/build tools are required.';exit 1; }
[[ -f "$DEPS/media3-exoplayer.aar" ]] || { echo 'Set LUMA_MEDIA3_DEPS to Media3 1.5.1 AARs and transitive jars, or use Gradle.';exit 1; }
rm -rf build/{generated,classes,compiled,dex,media3-libs}
mkdir -p build/{generated,classes,compiled,dex,media3-libs} artifacts signing
resources=();packages=();jars=()
for dependency in "$DEPS"/*.jar;do [[ "${dependency##*/}" == media3-* || "${dependency##*/}" == listenablefuture-* ]] || jars+=("$dependency");done
for dependency in "$DEPS"/*.aar;do
 name="${dependency##*/}";directory="$ROOT/build/media3-libs/${name%.aar}";mkdir -p "$directory";unzip -q "$dependency" -d "$directory";jars+=("$directory/classes.jar")
 if [[ -d "$directory/res" && -s "$directory/R.txt" ]];then
  "$BT/aapt2" compile --dir "$directory/res" -o "$directory/resources.zip";resources+=(-R "$directory/resources.zip")
  package="$(sed -n 's/.*package="\([^"]*\)".*/\1/p' "$directory/AndroidManifest.xml" | head -1)";[[ -z "$package" ]] || packages+=("$package")
 fi
done
"$BT/aapt2" compile --dir app/src/main/res -o build/compiled
python3 scripts/merge-manifests.py app/src/main/AndroidManifest.xml build/media3-libs build/AndroidManifest.xml
extra="$(IFS=:;echo "${packages[*]}")"
mkdir -p build/personal-assets
for dir in build/media3-libs/*/assets;do [[ ! -d "$dir" ]] || cp -a "$dir/." build/personal-assets/;done
rm -f build/personal-assets/personal.properties
if [[ -n "${LUMA_TMDB_KEY_FILE:-}" ]];then
 python3 - "$LUMA_TMDB_KEY_FILE" "$ROOT/build/personal-assets/personal.properties" <<'PYKEY'
import sys,pathlib
key=pathlib.Path(sys.argv[1]).read_text().strip()
if not (len(key)==32 and all(c in '0123456789abcdef' for c in key)):raise SystemExit('Invalid TMDB key format')
pathlib.Path(sys.argv[2]).write_text('tmdb.key='+key+'\n')
PYKEY
fi
"$BT/aapt2" link -A app/src/main/assets -A build/personal-assets -o build/resources.apk -I "$JAR" --manifest build/AndroidManifest.xml --java build/generated --min-sdk-version 23 --target-sdk-version 35 --version-code 4 --version-name 1.1.0 --custom-package com.angel.caribbeantv --auto-add-overlay --extra-packages "$extra" "${resources[@]}" build/compiled/*.flat
classpath="$JAR:$(IFS=:;echo "${jars[*]}")"
find app/src/main/java build/generated -name '*.java' > build/sources.txt
if [[ -n "${LUMA_ECJ_JAR:-}" ]];then java -jar "$LUMA_ECJ_JAR" -nowarn -encoding UTF-8 -8 -classpath "$classpath" -d build/classes @build/sources.txt;else javac -encoding UTF-8 --release 8 -classpath "$classpath" -d build/classes @build/sources.txt;fi
(cd build/classes && zip -qr ../classes.jar .)
./scripts/d8.sh --min-api 23 --lib "$JAR" --output build/dex build/classes.jar "${jars[@]}"
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes*.dex)
zip -q build/unsigned.apk docs/NOTICE.txt docs/JSOUP-LICENSE.txt docs/ZXING-LICENSE.txt
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
if [[ ! -f signing/development.jks ]];then keytool -genkeypair -keystore signing/development.jks -storepass caribbean-dev -keypass caribbean-dev -alias caribbean -keyalg RSA -keysize 3072 -validity 3650 -dname 'CN=Caribbean TV Development,O=Independent,C=BR' -noprompt;fi
"$BT/apksigner" sign --ks signing/development.jks --ks-key-alias caribbean --ks-pass pass:caribbean-dev --key-pass pass:caribbean-dev --out artifacts/CaribbeanTV-1.1.0-TV-Mobile.apk build/aligned.apk
"$BT/apksigner" verify --verbose artifacts/CaribbeanTV-1.1.0-TV-Mobile.apk
