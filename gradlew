#!/bin/sh
# Gradle wrapper script
export GRADLE_VERSION=8.7
export GRADLE_DISTRIBUTION_URL=https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip
export GRADLE_USER_HOME=${GRADLE_USER_HOME:-$HOME/.gradle}

# Download and extract Gradle if not present
if [ ! -d "$GRADLE_USER_HOME/wrapper/dists/gradle-${GRADLE_VERSION}-bin" ]; then
    echo "Downloading Gradle ${GRADLE_VERSION}..."
    mkdir -p "$GRADLE_USER_HOME/wrapper/dists"
    cd "$GRADLE_USER_HOME/wrapper/dists"
    curl -L -o gradle-${GRADLE_VERSION}-bin.zip "$GRADLE_DISTRIBUTION_URL"
    unzip -q gradle-${GRADLE_VERSION}-bin.zip
fi

# Find gradle binary
GRADLE_BIN=$(find "$GRADLE_USER_HOME/wrapper/dists/gradle-${GRADLE_VERSION}-bin" -name "gradle" -type f 2>/dev/null | head -1)
if [ -z "$GRADLE_BIN" ]; then
    echo "Error: Gradle not found"
    exit 1
fi

exec "$GRADLE_BIN" "$@"
