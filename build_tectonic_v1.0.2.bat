@echo off
setlocal enabledelayedexpansion

echo ============================================
echo   Tectonic Terrain Mod - Auto Builder v1.0.3
echo ============================================
echo.

cd /d "%~dp0tectonic_mod"

REM --- Find Java 21 ---
set JAVA_EXE=
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set JAVA_EXE="%JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_EXE (
    for /d %%i in ("C:\Program Files\Eclipse Adoptium\jdk-21*") do (
        set JAVA_EXE="%%i\bin\java.exe"
        goto :found
    )
)
:found
if not defined JAVA_EXE (
    echo [ERROR] Java 21 not found. Install from https://adoptium.net/
    pause
    exit /b 1
)

echo [INFO] Using Java: %JAVA_EXE%
%JAVA_EXE% -version
echo.

REM --- Setup Gradle Wrapper ---
if not exist "gradlew.bat" (
    echo [INFO] Downloading Gradle Wrapper...
    powershell -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle/wrapper/gradle-wrapper.jar'"
    (
        echo distributionUrl=https\://services.gradle.org/distributions/gradle-8.10-bin.zip
    ) > gradle/wrapper/gradle-wrapper.properties
    
    echo @echo off > gradlew.bat
    echo java -jar "%~dp0tectonic_mod\gradle\wrapper\gradle-wrapper.jar" %%* >> gradlew.bat
)

REM --- Build ---
echo ============================================
echo   Building Tectonic Terrain v1.0.3...
echo ============================================
echo.

set GRADLE_OPTS=-Xmx512M -XX:MaxMetaspaceSize=256M
call gradlew.bat build --no-daemon

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ============================================
    echo   BUILD FAILED
    echo ============================================
    pause
    exit /b 1
)

echo.
echo ============================================
echo   BUILD SUCCESSFUL
echo ============================================
echo.
echo Copying JAR to root folder...
for /r "build\libs" %%f in (*.jar) do (
    if not "%%~nxf"=="tectonic-terrain-1.0.2-sources.jar" (
        copy "%%f" "%~dp0" >nul
        echo [COPIED] %%~nxf
    )
)

echo.
echo Done! Look for 'tectonic-terrain-1.0.2.jar' in the root folder.
pause
