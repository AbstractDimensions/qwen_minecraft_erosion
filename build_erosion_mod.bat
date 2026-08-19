@echo off
setlocal EnableDelayedExpansion

echo ============================================
echo   RuneVision Erosion Mod - Auto Builder
echo ============================================
echo.
echo This script will:
echo   1. Find Java 21 (with manual override options)
echo   2. Download and install Gradle if needed
echo   3. Build the erosion mod
echo.
echo Options during Java check:
echo   - Type SKIP to use whatever Java is in your PATH
echo   - Type a custom path to your Java 21 installation
echo.
echo Please wait, checking for Java...
echo.

:: Initialize variables
set "JAVA_EXE="
set "JAVA_HOME_CHECK="
set "FOUND_JAVA=0"

:: First check if JAVA_HOME is set
if not "%JAVA_HOME%"=="" (
    echo [INFO] JAVA_HOME environment variable found: %JAVA_HOME%
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
        set "FOUND_JAVA=1"
        echo [INFO] Found java.exe at %JAVA_EXE%
    ) else (
        echo [WARNING] java.exe not found in JAVA_HOME
    )
)

:: If not found yet, try common locations
if "!FOUND_JAVA!"=="0" (
    echo [INFO] Searching common Java installation locations...
    
    :: Check Eclipse Adoptium
    for /d %%i in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Eclipse Adoptium\jdk-22*" "C:\Program Files\Eclipse Adoptium\jdk-23*") do (
        if exist "%%i\bin\java.exe" (
            set "JAVA_EXE=%%i\bin\java.exe"
            set "FOUND_JAVA=1"
            echo [FOUND] Java at: %%i
            goto :got_java
        )
    )
    
    :: Check Oracle/OpenJDK
    for /d %%i in ("C:\Program Files\Java\jdk-21*" "C:\Program Files\Java\jdk-22*" "C:\Program Files\Java\jdk-23*") do (
        if exist "%%i\bin\java.exe" (
            set "JAVA_EXE=%%i\bin\java.exe"
            set "FOUND_JAVA=1"
            echo [FOUND] Java at: %%i
            goto :got_java
        )
    )
    
    :: Check local app data
    for /d %%i in ("%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-21*" "%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-22*") do (
        if exist "%%i\bin\java.exe" (
            set "JAVA_EXE=%%i\bin\java.exe"
            set "FOUND_JAVA=1"
            echo [FOUND] Java at: %%i
            goto :got_java
        )
    )
)

:got_java
if "!FOUND_JAVA!"=="1" (
    goto :verify_version
)

:: If still not found, offer manual input
echo.
echo ============================================
echo   Java 21 Not Auto-Detected
echo ============================================
echo.
echo You can:
echo   1. Type the full path to your Java 21 folder
echo      (the folder that contains bin\java.exe)
echo   2. Type SKIP to use whatever Java is currently in PATH
echo   3. Type LIST to see what was searched
echo   4. Press Enter to retry auto-detection
echo.
echo Example paths:
echo   C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot
echo   C:\Program Files\Java\jdk-21
echo.

:manual_loop
set /p "USER_INPUT=Enter choice: "

if /i "!USER_INPUT!"=="SKIP" (
    echo [INFO] Skipping auto-detection, using system PATH Java
    set "JAVA_EXE=java"
    goto :verify_version
)

if /i "!USER_INPUT!"=="LIST" (
    echo.
    echo Searching...
    echo.
    echo Eclipse Adoptium installations:
    dir "C:\Program Files\Eclipse Adoptium" /b 2>nul || echo   None found
    echo.
    echo Oracle/OpenJDK installations:
    dir "C:\Program Files\Java" /b 2>nul || echo   None found
    echo.
    goto :manual_loop
)

if "!USER_INPUT!"=="" (
    echo [INFO] Retrying auto-detection...
    goto :got_java
)

:: User provided a path
if exist "!USER_INPUT!\bin\java.exe" (
    set "JAVA_EXE=!USER_INPUT!\bin\java.exe"
    echo [INFO] Using Java at: !JAVA_EXE!
    goto :verify_version
) else (
    echo [ERROR] No java.exe found at: !USER_INPUT!\bin\
    echo Please check the path and try again.
    goto :manual_loop
)

:verify_version
echo.
echo [INFO] Checking Java version...
echo Command: "!JAVA_EXE!" -version

"!JAVA_EXE!" -version > "%TEMP%\java_ver.txt" 2>&1
type "%TEMP%\java_ver.txt"
echo.

:: Parse version - handle multiple formats
set "JAVA_MAJOR=0"

:: Try to extract version from output
for /f "tokens=3 delims= " %%a in ('findstr /i "version" "%TEMP%\java_ver.txt"') do (
    set "VER_RAW=%%a"
    set "VER_RAW=!VER_RAW:"=!"
    for /f "tokens=1 delims=." %%b in ("!VER_RAW!") do (
        set "JAVA_MAJOR=%%b"
    )
)

:: Handle case where first token might be "1" (Java 8 format)
if "!JAVA_MAJOR!"=="1" (
    for /f "tokens=2 delims=." %%b in ('findstr /i "version" "%TEMP%\java_ver.txt" ^| findstr /i "1\."') do (
        set "JAVA_MAJOR=%%b"
    )
)

del "%TEMP%\java_ver.txt" 2>nul

echo [INFO] Detected Java major version: !JAVA_MAJOR!

if "!JAVA_MAJOR!"=="0" (
    echo [WARNING] Could not determine Java version automatically.
    echo.
    set /p "CONTINUE=Continue anyway? (y/n): "
    if /i not "!CONTINUE!"=="y" exit /b 1
    goto :build_prep
)

if !JAVA_MAJOR! LSS 21 (
    echo.
    echo [WARNING] Java !JAVA_MAJOR! detected, but Java 21+ is recommended.
    echo The mod MAY work with older versions, but issues are possible.
    echo.
    set /p "CONTINUE=Continue anyway? (y/n): "
    if /i not "!CONTINUE!"=="y" (
        echo.
        echo Please install Java 21 from: https://adoptium.net/
        pause
        exit /b 1
    )
) else (
    echo [OK] Java !JAVA_MAJOR! is compatible!
)

:build_prep
echo.
echo ============================================
echo   Preparing Build Environment
echo ============================================
echo.

:: Navigate to mod directory
cd /d "%~dp0erosion_mod"
if %errorlevel% neq 0 (
    echo [ERROR] Could not find erosion_mod directory!
    echo Make sure this script is in the parent folder of erosion_mod.
    pause
    exit /b 1
)

echo [INFO] Working directory: %CD%
echo.

:: Check for Gradle wrapper
if not exist "gradlew.bat" (
    echo [INFO] Setting up Gradle wrapper...
    
    mkdir gradle\wrapper 2>nul
    
    echo Downloading gradle-wrapper.jar...
    powershell -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle\wrapper\gradle-wrapper.jar'" 2>nul
    if !errorlevel! neq 0 (
        echo [ERROR] Failed to download gradle-wrapper.jar
        echo Check your internet connection.
        pause
        exit /b 1
    )
    
    echo Creating gradle-wrapper.properties...
    (
        echo distributionBase=GRADLE_USER_HOME
        echo distributionPath=wrapper/dists
        echo distributionUrl=https\://services.gradle.org/distributions/gradle-8.10-bin.zip
        echo networkTimeout=10000
        echo validateDistributionUrl=true
        echo zipStoreBase=GRADLE_USER_HOME
        echo zipStorePath=wrapper/dists
    ) > gradle\wrapper\gradle-wrapper.properties
    
    echo Downloading gradlew.bat...
    powershell -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/master/gradlew.bat' -OutFile 'gradlew.bat'" 2>nul
    if !errorlevel! neq 0 (
        echo [ERROR] Failed to download gradlew.bat
        pause
        exit /b 1
    )
    
    echo [OK] Gradle wrapper setup complete.
    echo.
)

:: Set local Gradle cache
set "GRADLE_USER_HOME=%CD%\gradle-cache"
mkdir "%GRADLE_USER_HOME%" 2>nul

echo ============================================
echo   Starting Build Process
echo ============================================
echo.
echo This may take 5-10 minutes on first build.
echo Subsequent builds will be much faster.
echo.
echo Build command: gradlew.bat build --no-daemon
echo.

:: Run the build
call gradlew.bat build --no-daemon --console=plain -Dorg.gradle.jvmargs="-Xmx2G"

if %errorlevel% neq 0 (
    echo.
    echo ============================================
    echo   BUILD FAILED
    echo ============================================
    echo.
    echo Common causes:
    echo   - Internet connection issues
    echo   - Insufficient RAM (try closing other programs)
    echo   - Antivirus interference
    echo   - Corrupted Gradle cache (delete gradle-cache folder)
    echo.
    echo Check the error messages above for details.
    echo.
    pause
    exit /b 1
)

echo.
echo ============================================
echo   BUILD SUCCESSFUL!
echo ============================================
echo.
echo Your mod file is located at:
echo   %CD%\build\libs\
echo.
echo Install instructions:
echo   1. Copy erosion-mod-1.0.0.jar to .minecraft\mods\
echo      (NOT the -sources.jar or -dev.jar files)
echo   2. Install Fabric Loader for Minecraft 1.21.4
echo   3. Launch Minecraft with Fabric profile
echo.
echo Config file location:
echo   .minecraft\config\erosion_mod.json
echo.
pause
