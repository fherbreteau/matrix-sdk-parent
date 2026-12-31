#!/usr/bin/env bash
# Copies the latest Javadoc of each published module into
# <site-dir>/apidocs/latest/<module>/.
# The latest Maven Central release is used. A module that has no release yet
# falls back to its latest snapshot in GitHub Packages, which needs the
# GITHUB_TOKEN (read:packages) and GITHUB_REPOSITORY environment variables.
# A module that has neither is skipped: the script still succeeds. Any other
# download error fails the script, so that a release is never silently replaced
# by a snapshot.
#
# Usage: fetch-latest-javadoc.sh <site-dir>
set -euo pipefail

SITE_DIR=${1:?usage: fetch-latest-javadoc.sh <site-dir>}
GROUP_PATH=io/github/fherbreteau
CENTRAL=https://repo1.maven.org/maven2/$GROUP_PATH
PACKAGES=https://maven.pkg.github.com/${GITHUB_REPOSITORY:-}/$GROUP_PATH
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

# download <url> <file> [curl options]: returns 1 when the file does not exist
# and exits on any other error.
download() {
  local url=$1 file=$2 status
  shift 2
  status=$(curl --proto "=https" --proto-redir "=https" -sSL --retry 3 \
    -o "$file" -w '%{http_code}' "$@" "$url") || status="curl error"
  case $status in
    200) return 0 ;;
    404) return 1 ;;
    *)
      echo "::error::Cannot download $url ($status)" >&2
      exit 1
      ;;
  esac
}

# Prints the text of the first element of an XML file matching the given path.
xml_text() {
  local file=$1 path=$2
  python3 -I -c 'import sys, xml.etree.ElementTree as tree
print(tree.parse(sys.argv[1]).findtext(sys.argv[2], ""))' "$file" "$path"
}

# download_release <module> <jar>: returns 1 when the module has no release.
download_release() {
  local module=$1 jar=$2 version
  download "$CENTRAL/$module/maven-metadata.xml" "$WORK_DIR/metadata.xml" || return 1
  version=$(xml_text "$WORK_DIR/metadata.xml" versioning/release)
  [[ -n "$version" ]] || return 1
  echo "$module: latest release $version"
  download "$CENTRAL/$module/$version/$module-$version-javadoc.jar" "$jar" && return 0
  echo "::error::$module $version has no Javadoc jar" >&2
  exit 1
}

# download_snapshot <module> <jar>: returns 1 when the module has no snapshot.
download_snapshot() {
  local module=$1 jar=$2 version value
  if [[ -z "${GITHUB_TOKEN:-}" || -z "${GITHUB_REPOSITORY:-}" ]]; then
    echo "$module: no GitHub token or repository, snapshots are not looked up"
    return 1
  fi
  # curl does not forward these credentials to the host GitHub redirects to
  local auth=(-u "token:$GITHUB_TOKEN")
  download "$PACKAGES/$module/maven-metadata.xml" "$WORK_DIR/metadata.xml" "${auth[@]}" || return 1
  version=$(python3 -I -c 'import re, sys, xml.etree.ElementTree as tree
versions = [e.text for e in tree.parse(sys.argv[1]).iterfind("versioning/versions/version")]
snapshots = [v for v in versions if v.endswith("-SNAPSHOT")]
print(max(snapshots, key=lambda v: [int(n) for n in re.findall(r"\d+", v)], default=""))' \
    "$WORK_DIR/metadata.xml")
  [[ -n "$version" ]] || return 1
  download "$PACKAGES/$module/$version/maven-metadata.xml" "$WORK_DIR/snapshot.xml" "${auth[@]}" || return 1
  # The files of a snapshot are named after its timestamp and build number
  # GitHub Packages also lists the files of earlier builds, oldest first
  value=$(python3 -I -c 'import sys, xml.etree.ElementTree as tree
jars = tree.parse(sys.argv[1]).iterfind(
    "versioning/snapshotVersions/snapshotVersion[classifier=\"javadoc\"][extension=\"jar\"]")
latest = max(jars, key=lambda jar: jar.findtext("updated", ""), default=None)
print("" if latest is None else latest.findtext("value", ""))' "$WORK_DIR/snapshot.xml")
  [[ -n "$value" ]] || return 1
  echo "$module: latest snapshot $value"
  download "$PACKAGES/$module/$version/$module-$value-javadoc.jar" "$jar" "${auth[@]}"
}

for MODULE in "${MODULES[@]}"; do
  JAR="$WORK_DIR/$MODULE-javadoc.jar"
  if ! download_release "$MODULE" "$JAR" && ! download_snapshot "$MODULE" "$JAR"; then
    echo "$MODULE: no release or snapshot, Javadoc not deployed"
    continue
  fi
  mkdir -p "$SITE_DIR/apidocs/latest/$MODULE"
  unzip -q -o "$JAR" -d "$SITE_DIR/apidocs/latest/$MODULE"
done
