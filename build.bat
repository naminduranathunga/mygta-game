@echo off
setlocal

where mvn >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo Error: Maven ^(mvn^) is not installed or not in PATH.
    exit /b 1
)

echo Building gta2d...
call mvn clean package
if %ERRORLEVEL% neq 0 (
    echo Build failed.
    exit /b %ERRORLEVEL%
)

echo Build succeeded: target\gta2d-1.0-SNAPSHOT.jar
endlocal
