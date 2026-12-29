#!/bin/sh
# Runs the experiments of the paper on macOS or Linux: sh experiments.sh. Results in the folder "results".
cd "$(dirname "$0")" || exit 1
echo "Decisions and anomalies (less than one minute)..."
mvn -q compile exec:java -Dexec.mainClass=com.example.ngac.experiments.Experiments
echo "Scalability (about one minute)..."
mvn -q exec:java -Dexec.mainClass=com.example.ngac.experiments.Benchmark
