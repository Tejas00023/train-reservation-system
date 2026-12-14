@echo off
setlocal enabledelayedexpansion

if not exist out mkdir out

if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
    set "p=%%f"
    set "p=!p:\=/!"
    echo "!p!">> sources.txt
)

if not exist sources.txt (
    echo No Java source files found under src\.
    exit /b 1
)

echo Compiling Java 21 sources...
javac --release 21 -encoding UTF-8 -cp "lib\*" -d out @sources.txt
set ERR=%ERRORLEVEL%
del sources.txt

if %ERR% neq 0 (
    echo Compilation failed.
    exit /b %ERR%
)

echo Compilation succeeded. Output is in out\.
endlocal
