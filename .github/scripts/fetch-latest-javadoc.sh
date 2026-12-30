#!/usr/bin/env bash
# Copies the Javadoc of the latest Maven Central release of each published
# module into <site-dir>/apidocs/latest/<module>/.
# A module that has no release yet is skipped: the script still succeeds.
#
# Usage: fetch-latest-javadoc.sh <site-dir>
set -euo pipefail

SITE_DIR=${1:?usage: fetch-latest-javadoc.sh <site-dir>}
BASE=https://repo1.maven.org/maven2/io/github/fherbreteau
MODULES=(
  matrix-core
  matrix-http-apache5
  matrix-http-jdk
  matrix-http-okhttp
  matrix-json-gson
  matrix-json-jackson2
  matrix-json-jackson3
  matrix-json-jsonb
  matrix-model
)

WORK_DIR=$(mktemp -d)
trap 'rm -rf "$WORK_DIR"' EXIT

for MODULE in "${MODULES[@]}"; do
  if ! METADATA=$(curl --proto "=https" -fsSL "$BASE/$MODULE/maven-metadata.xml" 2>/dev/null); then
    echo "$MODULE: no release yet on Maven Central, Javadoc not deployed"
    continue
  fi
  VERSION=$(echo "$METADATA" | grep -o '<release>[^<]*</release>' | sed 's/<[^>]*>//g' || true)
  if [ -z "$VERSION" ]; then
    echo "$MODULE: no release yet on Maven Central, Javadoc not deployed"
    continue
  fi
  echo "$MODULE: latest release $VERSION"
  curl --proto "=https" -fsSL -o "$WORK_DIR/$MODULE-javadoc.jar" \
    "$BASE/$MODULE/$VERSION/$MODULE-$VERSION-javadoc.jar"
  mkdir -p "$SITE_DIR/apidocs/latest/$MODULE"
  unzip -q -o "$WORK_DIR/$MODULE-javadoc.jar" -d "$SITE_DIR/apidocs/latest/$MODULE"
done
