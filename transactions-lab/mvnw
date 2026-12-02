#!/bin/sh
# ----------------------------------------------------------------------------
# Maven Wrapper (only-script flavour).
# Downloads the Maven distribution named in .mvn/wrapper/maven-wrapper.properties
# into ~/.m2/wrapper/dists on first use and then runs it.
# ----------------------------------------------------------------------------
set -e

# locate the project base directory (the one that contains .mvn)
BASE_DIR=$(cd "$(dirname "$0")" && pwd)
PROPS="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$PROPS" ]; then
  echo "Cannot find $PROPS" >&2
  exit 1
fi

DIST_URL=$(sed -n 's/^distributionUrl=//p' "$PROPS" | tr -d '\r')
DIST_ZIP=$(basename "$DIST_URL")
DIST_NAME=${DIST_ZIP%-bin.zip}
MAVEN_USER_HOME=${MAVEN_USER_HOME:-"$HOME/.m2"}
DIST_DIR="$MAVEN_USER_HOME/wrapper/dists/$DIST_NAME"
MAVEN_HOME="$DIST_DIR/$DIST_NAME"

if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  echo "Downloading $DIST_URL" >&2
  mkdir -p "$DIST_DIR"
  TMP_ZIP="$DIST_DIR/$DIST_ZIP.part"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "$TMP_ZIP" "$DIST_URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$TMP_ZIP" "$DIST_URL"
  else
    echo "Neither curl nor wget is available to download Maven" >&2
    exit 1
  fi
  if command -v unzip >/dev/null 2>&1; then
    unzip -q -o "$TMP_ZIP" -d "$DIST_DIR"
  else
    (cd "$DIST_DIR" && jar xf "$TMP_ZIP")
  fi
  rm -f "$TMP_ZIP"
  chmod +x "$MAVEN_HOME/bin/mvn"
fi

export MAVEN_PROJECTBASEDIR="$BASE_DIR"
exec "$MAVEN_HOME/bin/mvn" "$@"
