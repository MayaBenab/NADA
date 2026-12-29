#!/bin/sh
# Starts NADA on macOS or Linux: sh run.sh
cd "$(dirname "$0")" || exit 1
echo "Starting NADA, please wait..."
mvn -q compile exec:java -Dexec.mainClass=com.example.ngac.NADA || echo "NADA could not start. Check that the commands \"java -version\" and \"mvn -v\" work."
