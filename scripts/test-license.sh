#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/license-tests
find tests/license-harness -name '*.java' > build/license-sources.txt
printf '%s\n' app/src/main/java/com/angel/caribbeantv/LicenseStore.java app/src/main/java/com/angel/caribbean/license/LicenseCode.java app/src/main/java/com/angel/caribbean/license/ShortLicense.java >> build/license-sources.txt
java -jar "${LUMA_ECJ_JAR:?Set LUMA_ECJ_JAR}" -nowarn -8 -encoding UTF-8 -d build/license-tests @build/license-sources.txt
java -cp build/license-tests com.angel.caribbeantv.OfflineLicenseTests
