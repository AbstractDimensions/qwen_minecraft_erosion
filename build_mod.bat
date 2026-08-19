@echo off
setlocal enabledelayedexpansion

echo ============================================
echo   Tectonic Terrain Mod - Auto Builder v1.0.1
echo ============================================
echo.
echo This script will:
echo   1. Check for Java 21
echo   2. Download Gradle Wrapper if missing
echo   3. Build the mod with limited RAM (safe for 16GB systems)
echo   4. Copy the .jar to the root folder
echo.

REM --- Find Java 21 ---
set JAVA_EXE=
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set JAVA_EXE="%JAVA_HOME%\bin\java.exe"
    )
)
if not defined JAVA_EXE (
    if exist "C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe" (
        for /f "delims=" %%i in ('dir /b /o:n "C:\Program Files\Eclipse Adoptium\jdk-21*"') do (
            set JAVA_EXE="C:\Program Files\Eclipse Adoptium\%%i\bin\java.exe"
            goto :found
        )
    )
)
:found
if not defined JAVA_EXE (
    echo [ERROR] Java 21 not found. Please install it from https://adoptium.net/
    pause
    exit /b 1
)

echo [INFO] Using Java: %JAVA_EXE%
%JAVA_EXE% -version
echo.

REM --- Setup Gradle ---
if not exist "gradlew.bat" (
    echo [INFO] Gradle wrapper not found. Downloading...
    curl -L -o gradle.zip https://services.gradle.org/distributions/gradle-8.10-bin.zip
    tar -xf gradle.zip
    move gradle-8.10 gradle-home
    del gradle.zip
    
    echo @echo off > gradlew.bat
    echo call "%~dp0gradle-home\bin\gradle.bat" %%* >> gradlew.bat
)

REM --- Build ---
echo ============================================
echo   Starting Build...
echo ============================================
echo.

REM Set memory limits explicitly
set ORG_GRADLE_PROJECT_org.gradle.jvmargs=-Xmx512M -XX:MaxMetaspaceSize=256M

call gradlew.bat build --no-daemon --stacktrace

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
echo Searching for compiled JAR...
for /r "build\libs" %%f in (*.jar) do (
    if not "%%~nxf"=="tectonic-terrain-1.0.0-sources.jar" (
        echo [FOUND] %%f
        copy "%%f" ".\" >nul
        echo [COPIED] to root folder: %%~nxf
    )
)

echo.
echo Done! Look for 'tectonic-terrain-1.0.0.jar' in this folder.
pause
