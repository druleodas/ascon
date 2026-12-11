#!/usr/bin/env bash

export PROJECT_HOME="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH="$JAVA_HOME/bin:$PATH"

echo "========================================"
echo " Ascon ZNMS Automation Framework"
echo " Development Environment"
echo "========================================"
echo "Project Home : $PROJECT_HOME"
echo "Java Home    : $JAVA_HOME"
echo "Java Version : $(java -version 2>&1 | head -n 1)"
echo "Java Compiler: $(javac -version 2>&1)"
echo "Maven Version: $(mvn -version 2>&1 | head -n 1)"
echo "========================================"

# Load environment-specific credentials
AUTOMATION_ENV="${AUTOMATION_ENV:-local}"

CREDENTIAL_FILE="$PROJECT_HOME/environments/${AUTOMATION_ENV}.env"

if [ -f "$CREDENTIAL_FILE" ]; then
    source "$CREDENTIAL_FILE"
    echo "[CONFIG] Environment credentials loaded"
else
    echo "[WARNING] Environment credentials file not found"
fi
