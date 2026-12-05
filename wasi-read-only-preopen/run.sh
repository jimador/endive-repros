#!/usr/bin/env bash
# Runs the repro against endive 1.3.0, or against a local 999-SNAPSHOT build of main
# when the first argument is "main".
set -euo pipefail
cd "$(dirname "$0")"
version=1.3.0
if [ "${1:-}" = "main" ]; then
  version=999-SNAPSHOT
fi
mvn -q -Dendive.version="$version" compile exec:java
