#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ECJ:?path to ecj jar}"
: "${JSON_JAR:?path to org.json 20240303 jar}"
mkdir -p ../scratch
OUT=$(mktemp -d "$PWD/../scratch/test-XXXXXX")
java -jar "$ECJ" -1.8 -encoding UTF-8 -proc:none -classpath "$JSON_JAR" -d "$OUT" app/src/main/java/local/yuqi/quota/{Reading,Loop,Device,Levels,Copy,Releases}.java tests/Checks.java
java -cp "$JSON_JAR:$OUT" local.yuqi.quota.Checks
