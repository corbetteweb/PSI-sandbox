#!/bin/sh
# ------------------------------------------------------------------------
# Lightweight Maven Wrapper.
#
# Reads distributionUrl from .mvn/wrapper/maven-wrapper.properties,
# downloads and caches that exact Maven distribution under
# ~/.m2/wrapper/dists/, then delegates all arguments to it. This keeps
# every contributor and CI run on the same pinned Maven version without
# requiring Maven to be pre-installed.
#
# To regenerate the official ASF wrapper (with its jar-based bootstrap)
# instead, run: mvn -N io.takari:maven:wrapper -Dmaven=3.9.9
# ------------------------------------------------------------------------
set -e

WRAPPER_DIR="$(cd "$(dirname "$0")" && pwd)"
PROPERTIES_FILE="$WRAPPER_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$PROPERTIES_FILE" ]; then
  echo "ERROR: Cannot find $PROPERTIES_FILE" >&2
  exit 1
fi

DISTRIBUTION_URL=$(grep '^distributionUrl=' "$PROPERTIES_FILE" | cut -d'=' -f2- | tr -d '\r')
if [ -z "$DISTRIBUTION_URL" ]; then
  echo "ERROR: distributionUrl not set in $PROPERTIES_FILE" >&2
  exit 1
fi

DISTRIBUTION_NAME=$(basename "$DISTRIBUTION_URL" .zip)
CACHE_DIR="$HOME/.m2/wrapper/dists/$DISTRIBUTION_NAME"
MAVEN_HOME="$CACHE_DIR/unpacked"

if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  echo "Maven Wrapper: downloading $DISTRIBUTION_URL"
  mkdir -p "$CACHE_DIR"
  ARCHIVE="$CACHE_DIR/$DISTRIBUTION_NAME.zip"

  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "$ARCHIVE" "$DISTRIBUTION_URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$ARCHIVE" "$DISTRIBUTION_URL"
  else
    echo "ERROR: need curl or wget to download the Maven distribution" >&2
    exit 1
  fi

  rm -rf "$MAVEN_HOME" "$MAVEN_HOME.tmp"
  mkdir -p "$MAVEN_HOME.tmp"
  unzip -q "$ARCHIVE" -d "$MAVEN_HOME.tmp"
  mv "$MAVEN_HOME.tmp"/*/ "$MAVEN_HOME"
  rm -rf "$MAVEN_HOME.tmp" "$ARCHIVE"
fi

exec "$MAVEN_HOME/bin/mvn" "$@"
