#!/usr/bin/env bash
#
# Regenerates the Gradle wrapper files (gradlew + gradle-wrapper.jar) that
# are not committed to this repository (the wrapper jar is binary).
# Downloads the official wrapper jar for the pinned Gradle version.
#
# Usage: ./scripts/setup-gradle-wrapper.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GRADLE_VERSION="8.14.3"
JAR_URL="https://raw.githubusercontent.com/gradle/gradle/v${GRADLE_VERSION}/gradle/wrapper/gradle-wrapper.jar"

cd "$ROOT"
if [ ! -f gradlew ]; then
  echo "ERROR: gradlew script missing — it should be committed to the repo." >&2
  exit 1
fi
chmod +x gradlew

if [ ! -f gradle/wrapper/gradle-wrapper.jar ]; then
  echo "Downloading gradle-wrapper.jar (${GRADLE_VERSION}) ..."
  curl -sSL -o gradle/wrapper/gradle-wrapper.jar "$JAR_URL"
  echo "Done."
else
  echo "gradle-wrapper.jar already present."
fi
