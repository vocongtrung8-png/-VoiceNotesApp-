@echo off
set GRADLE_VERSION=8.7
set GRADLE_DISTRIBUTION_URL=https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip
set GRADLE_USER_HOME=%USERPROFILE%\.gradle

if not exist "%GRADLE_USER_HOME%\wrapper\dists\gradle-%GRADLE_VERSION%-bin" (
    echo Downloading Gradle %GRADLE_VERSION%...
    mkdir "%GRADLE_USER_HOME%\wrapper\dists" 2>nul
    cd "%GRADLE_USER_HOME%\wrapper\dists"
    curl -L -o gradle-%GRADLE_VERSION%-bin.zip %GRADLE_DISTRIBUTION_URL%
    powershell -command "Expand-Archive -Force gradle-%GRADLE_VERSION%-bin.zip"
)

for /r "%GRADLE_USER_HOME%\wrapper\dists\gradle-%GRADLE_VERSION%-bin" %%i in (gradle.bat) do (
    set GRADLE_BIN=%%i
    goto :run
)
:run
if "%GRADLE_BIN%"=="" (
    echo Error: Gradle not found
    exit /b 1
)
"%GRADLE_BIN%" %*
