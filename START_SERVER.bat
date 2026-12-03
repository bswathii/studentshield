@echo off
title StudentShield Server
echo.
echo  ========================================
echo   StudentShield - Starting Server...
echo  ========================================
echo.

:: Kill any old Java process on port 8080
for /f "tokens=5" %%a in ('netstat -aon ^| findstr ":8080 "') do (
    taskkill /PID %%a /F >nul 2>&1
)
timeout /t 2 /nobreak >nul

:: Start the server
set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot
"%JAVA_HOME%\bin\java.exe" -jar "c:\Users\bswat\Downloads\studentshield\target\studentshield-1.0.0-SNAPSHOT.jar"
