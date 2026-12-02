@REM ----------------------------------------------------------------------------
@REM Maven Wrapper for Windows (only-script flavour).
@REM Downloads the Maven distribution named in .mvn\wrapper\maven-wrapper.properties
@REM into %USERPROFILE%\.m2\wrapper\dists on first use and then runs it.
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "BASE_DIR=%~dp0"
if "%BASE_DIR:~-1%"=="\" set "BASE_DIR=%BASE_DIR:~0,-1%"
set "PROPS=%BASE_DIR%\.mvn\wrapper\maven-wrapper.properties"

for /f "usebackq tokens=1,* delims==" %%A in ("%PROPS%") do (
  if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)
if "%DIST_URL%"=="" (
  echo Cannot read distributionUrl from %PROPS%
  exit /b 1
)

for %%F in ("%DIST_URL%") do set "DIST_ZIP=%%~nxF"
set "DIST_NAME=%DIST_ZIP:-bin.zip=%"
if "%MAVEN_USER_HOME%"=="" set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
set "DIST_DIR=%MAVEN_USER_HOME%\wrapper\dists\%DIST_NAME%"
set "MAVEN_HOME=%DIST_DIR%\%DIST_NAME%"

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  echo Downloading %DIST_URL%
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference='Stop';" ^
    "New-Item -ItemType Directory -Force -Path '%DIST_DIR%' | Out-Null;" ^
    "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12;" ^
    "Invoke-WebRequest -UseBasicParsing -Uri '%DIST_URL%' -OutFile '%DIST_DIR%\%DIST_ZIP%';" ^
    "Expand-Archive -Force -Path '%DIST_DIR%\%DIST_ZIP%' -DestinationPath '%DIST_DIR%';" ^
    "Remove-Item '%DIST_DIR%\%DIST_ZIP%'"
  if errorlevel 1 (
    echo Failed to download Maven
    exit /b 1
  )
)

set "MAVEN_PROJECTBASEDIR=%BASE_DIR%"
"%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
