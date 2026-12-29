@echo off
rem Runs the experiments of the paper. Double-click this file. Results in the folder "results".
cd /d "%~dp0"
echo Decisions and anomalies (less than one minute)...
call mvn -q compile exec:java "-Dexec.mainClass=com.example.ngac.experiments.Experiments"
echo Scalability (about one minute)...
call mvn -q exec:java "-Dexec.mainClass=com.example.ngac.experiments.Benchmark"
pause
