#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

# Find a JDK that is installed but not necessarily on PATH (common on macOS).
find_jdk() {
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
        echo "$JAVA_HOME"
        return 0
    fi

    if [ -x /usr/libexec/java_home ]; then
        local candidate
        candidate="$(/usr/libexec/java_home 2>/dev/null || true)"
        if [ -n "$candidate" ] && [ -x "$candidate/bin/javac" ]; then
            echo "$candidate"
            return 0
        fi
    fi

    for candidate in \
        "/Applications/IntelliJ IDEA.app/Contents/jbr/Contents/Home" \
        "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
        "$HOME/.sdkman/candidates/java/current" \
        "$HOME"/Library/Java/JavaVirtualMachines/*/Contents/Home
    do
        if [ -x "$candidate/bin/javac" ]; then
            echo "$candidate"
            return 0
        fi
    done

    return 1
}

JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"

if ! "$JAVAC" -version >/dev/null 2>&1; then
    if JDK="$(find_jdk)"; then
        JAVAC="$JDK/bin/javac"
        JAVA="$JDK/bin/java"
    fi
fi

if ! "$JAVAC" -version >/dev/null 2>&1; then
    echo "javac not found. Install a JDK or set JAVAC/JAVA to your JDK binaries." >&2
    exit 1
fi

mkdir -p out
"$JAVAC" -d out src/*.java
exec "$JAVA" -cp out SpaceInvaders
