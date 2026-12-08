#!/usr/bin/env bash
# Downloads the three jars the project needs into lib/.
#   objectdb.jar              ObjectDB 2.9.6 runtime (JPA provider + object database)
#   javax.persistence-api.jar JPA annotations and interfaces
#   javax.transaction-api.jar JTA interfaces used by the provider
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p lib

fetch() {
  local url="$1" out="$2"
  if [ -s "$out" ]; then
    echo "already there: $out"
    return
  fi
  echo "downloading $out"
  curl -fsSL -o "$out" "$url"
}

fetch "https://m2.objectdb.com/com/objectdb/objectdb/2.9.6/objectdb-2.9.6.jar" "lib/objectdb.jar"
fetch "https://repo1.maven.org/maven2/javax/persistence/javax.persistence-api/2.2/javax.persistence-api-2.2.jar" "lib/javax.persistence-api-2.2.jar"
fetch "https://repo1.maven.org/maven2/javax/transaction/javax.transaction-api/1.3/javax.transaction-api-1.3.jar" "lib/javax.transaction-api-1.3.jar"

echo "done. lib/ now holds:"
ls -1 lib/*.jar
