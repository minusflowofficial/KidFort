#!/bin/sh
# Gradle wrapper launcher for KidFort.
# NOTE: gradle-wrapper.jar is a binary and is intentionally not committed
# in this scaffold. On a machine with Gradle installed, run:
#   gradle wrapper --gradle-version 8.11.1
# or download the wrapper jar from the Gradle distribution.
# In CI (GitHub Actions), the workflow installs Gradle via the wrapper
# distribution named in gradle/wrapper/gradle-wrapper.properties.
# Do not run a full build in the Muse sandbox: Java network access is
# blocked there and no JDK/SDK is installed in this environment.
set -e
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
if [ -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" "$@"
elif command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
else
  echo "Gradle is not available in this environment. Use GitHub Actions (see docs/BUILD.md) or install Gradle 8.11.1 and run 'gradle wrapper' first." >&2
  exit 1
fi
