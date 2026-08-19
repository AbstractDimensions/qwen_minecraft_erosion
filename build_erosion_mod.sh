#!/bin/bash

echo "============================================"
echo "  RuneVision Erosion Mod - Auto Builder"
echo "============================================"
echo ""
echo "This script will:"
echo "  1. Check for Java 21"
echo "  2. Build the erosion mod using existing Gradle wrapper"
echo ""
echo "Please wait, this may take a few minutes..."
echo ""

# Check for Java
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java is not installed!"
    echo ""
    echo "Please install Java 21 from: https://adoptium.net/"
    echo "Then run this script again."
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)

if [ "$JAVA_VERSION" -lt 21 ]; then
    echo "[WARNING] Java version $JAVA_VERSION detected, but Java 21+ is required."
    echo ""
    echo "Please install Java 21 from: https://adoptium.net/"
    echo "Then run this script again."
    exit 1
fi

echo "[OK] Java $JAVA_VERSION found."
echo ""

# Navigate to mod directory
cd "$(dirname "$0")/erosion_mod" || {
    echo "[ERROR] Could not find erosion_mod directory!"
    exit 1
}

# Set GRADLE_USER_HOME to local directory to save space
export GRADLE_USER_HOME="$PWD/gradle-cache"
mkdir -p "$GRADLE_USER_HOME"

echo "============================================"
echo "  Building Erosion Mod..."
echo "============================================"
echo ""
echo "This will download dependencies and compile the mod."
echo "First builds may take 5-10 minutes. Subsequent builds are faster."
echo ""

# Run the build
./gradlew build --no-daemon --console=plain

if [ $? -ne 0 ]; then
    echo ""
    echo "[ERROR] Build failed! See errors above."
    echo ""
    echo "Common issues:"
    echo "  - Internet connection problems (needed for downloading dependencies)"
    echo "  - Not enough disk space (need ~2GB free)"
    echo "  - Not enough RAM (16GB should be enough)"
    echo ""
    exit 1
fi

echo ""
echo "============================================"
echo "  BUILD SUCCESSFUL!"
echo "============================================"
echo ""
echo "Your mod file is located at:"
echo "  $PWD/build/libs/"
echo ""
echo "Look for the file named like:"
echo "  erosion-mod-1.0.0.jar (NOT the -sources or -dev ones)"
echo ""
echo "To install:"
echo "  1. Install Fabric Loader for Minecraft 1.21.4"
echo "  2. Copy the .jar file to your .minecraft/mods folder"
echo "  3. Launch Minecraft with Fabric profile"
echo ""
echo "Configuration can be edited in:"
echo "  .minecraft/config/erosion_mod.json"
echo ""
