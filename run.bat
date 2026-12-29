@echo off
rem Starts NADA. Double-click this file.
cd /d "%~dp0"
echo Starting NADA, please wait...
call mvn -q compile exec:java "-Dexec.mainClass=com.example.ngac.NADA"
if errorlevel 1 (
    echo.
    echo NADA could not start. Check that the commands "java -version" and "mvn -v" work.
    pause
)
