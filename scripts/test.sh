#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/test-classes build/test-deps
json="${LUMA_JSON_JAR:-$PWD/build/test-deps/json.jar}"
if [[ ! -f "$json" ]];then curl -fsSL --max-time 30 https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$json";fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
jar="${LUMA_ANDROID_JAR:-$sdk/platforms/android-35/android.jar}"
jsoup="${LUMA_JSOUP_JAR:-$PWD/build/tv-deps/jsoup-1.18.3.jar}"
if [[ ! -f "$jsoup" ]];then mkdir -p "$(dirname "$jsoup")";curl -fsSL --max-time 30 https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar -o "$jsoup";fi
cp="$json:build/classes:$jar:$jsoup"
if [[ -n "${LUMA_ECJ_JAR:-}" ]];then java -jar "$LUMA_ECJ_JAR" -nowarn -8 -encoding UTF-8 -classpath "$cp" -d build/test-classes tests/MobileTests.java tests/TvTests.java tests/UpdateTests.java tests/PlaybackFixTests.java tests/CatalogStreamingTests.java tests/ResumeTests.java tests/LiveOsdTests.java tests/CastSourceTests.java tests/CategoryFocusTests.java tests/NetworkRecoveryTests.java;else javac --release 8 -encoding UTF-8 -classpath "$cp" -d build/test-classes tests/MobileTests.java tests/TvTests.java tests/UpdateTests.java tests/PlaybackFixTests.java tests/CatalogStreamingTests.java tests/ResumeTests.java tests/LiveOsdTests.java tests/CastSourceTests.java tests/CategoryFocusTests.java tests/NetworkRecoveryTests.java;fi
java --add-modules jdk.httpserver -cp "build/test-classes:$cp" com.angel.caribbeantv.MobileTests

java -cp "build/test-classes:$cp" com.angel.caribbeantv.TvTests

java -cp "build/test-classes:$cp" com.angel.caribbeantv.UpdateTests

java --add-modules jdk.httpserver -cp "build/test-classes:$cp" com.angel.caribbeantv.PlaybackFixTests

java -Xmx48m -cp "build/test-classes:$cp" com.angel.caribbeantv.CatalogStreamingTests

java -Xmx48m -cp "build/test-classes:$cp" com.angel.caribbeantv.ResumeTests

java -cp "build/test-classes:$cp" com.angel.caribbeantv.LiveOsdTests

java -cp "build/test-classes:$cp" com.angel.caribbeantv.CastSourceTests

java -cp "build/test-classes:$cp" com.angel.caribbeantv.CategoryFocusTests

java --add-modules jdk.httpserver -cp "build/test-classes:$cp" com.angel.caribbeantv.NetworkRecoveryTests
