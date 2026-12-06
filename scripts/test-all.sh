#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [[ -z "${JAVA_HOME:-}" ]]; then
    if [[ -d /usr/lib/jvm/java-21-openjdk ]]; then
        export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
    else
        echo "JAVA_HOME is not set and /usr/lib/jvm/java-21-openjdk does not exist" >&2
        exit 1
    fi
fi

echo "JAVA_HOME=$JAVA_HOME"

./gradlew test
./gradlew runGameTestServer
