#!/usr/bin/env bash
# Compiles every Java file under src/main/java into build/classes.
# Needs a JDK 11 or newer. Runs get-deps.sh first if the jars are missing.
set -euo pipefail
cd "$(dirname "$0")"

if [ ! -f lib/objectdb.jar ] || [ ! -f lib/javax.persistence-api-2.2.jar ]; then
  ./get-deps.sh
fi

rm -rf build/classes
mkdir -p build/classes
find src/main/java -name '*.java' > build/sources.txt
javac --release 11 -encoding UTF-8 -cp "lib/*" -d build/classes @build/sources.txt
cp -r src/main/resources/. build/classes/
echo "Build OK: build/classes"
