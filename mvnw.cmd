@echo off
setlocal enabledelayedexpansion

set "WRAPPER_DIR=%~dp0"
set "PROPERTIES_FILE=%WRAPPER_DIR%.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPERTIES_FILE%" (
  echo ERROR: Cannot find %PROPERTIES_FILE%
  exit /b 1
)

for /f "usebackq tokens=1,* delims==" %%A in ("%PROPERTIES_FILE%") do (
  if "%%A"=="distributionUrl" set "DISTRIBUTION_URL=%%B"
)

if not defined DISTRIBUTION_URL (
  echo ERROR: distributionUrl not set in %PROPERTIES_FILE%
  exit /b 1
)

for %%F in ("%DISTRIBUTION_URL%") do set "ARCHIVE_NAME=%%~nF"
set "CACHE_DIR=%USERPROFILE%\.m2\wrapper\dists\%ARCHIVE_NAME%"
set "MAVEN_HOME=%CACHE_DIR%\unpacked"

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  echo Maven Wrapper: downloading %DISTRIBUTION_URL%
  if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"
  powershell -NoProfile -Command "Invoke-WebRequest -Uri '%DISTRIBUTION_URL%' -OutFile '%CACHE_DIR%\dist.zip'" || exit /b 1
  if exist "%CACHE_DIR%\tmp" rmdir /S /Q "%CACHE_DIR%\tmp"
  powershell -NoProfile -Command "Expand-Archive -Path '%CACHE_DIR%\dist.zip' -DestinationPath '%CACHE_DIR%\tmp' -Force" || exit /b 1
  for /d %%D in ("%CACHE_DIR%\tmp\*") do (
    xcopy "%%D" "%MAVEN_HOME%\" /E /I /Y >nul
  )
  rmdir /S /Q "%CACHE_DIR%\tmp"
  del "%CACHE_DIR%\dist.zip"
)

call "%MAVEN_HOME%\bin\mvn.cmd" %*
