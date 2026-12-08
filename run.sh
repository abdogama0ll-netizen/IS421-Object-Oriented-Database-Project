#!/usr/bin/env bash
# Runs the project:  ./run.sh        (GUI)
#                    ./run.sh demo   (console walkthrough + checks)
set -euo pipefail
cd "$(dirname "$0")"

if [ ! -d build/classes ]; then
  ./build.sh
fi

CP="build/classes:lib/*"

case "${1:-gui}" in
  gui)
    exec java -cp "$CP" edu.is421.library.Main gui
    ;;
  demo)
    exec java -Dlibrary.db=build/demo.odb -Dlibrary.db.reset=true -cp "$CP" edu.is421.library.Main demo
    ;;
  *)
    echo "usage: ./run.sh [gui|demo]" >&2
    exit 2
    ;;
esac
