@echo off
setlocal

if not exist out (
    echo Error: out\ folder not found. Run compile.bat first.
    exit /b 1
)

dir /b lib\*.jar >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo Warning: No .jar file found in lib\. Place mysql-connector-j-*.jar in lib\ first.
)

java -cp "out;lib\*" com.trainreservation.Main
endlocal
