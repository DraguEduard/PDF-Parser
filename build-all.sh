#!/bin/bash
# ══════════════════════════════════════════════════════════════
# ProspectParser Pro - Build COMPLET
# Creează:
#   1. Fat JAR (Linux + oricine cu Java)
#   2. Pachet Windows portabil (cu JRE inclus, fără instalare)
#
# Developed by Dragu Eduard
# ══════════════════════════════════════════════════════════════

set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo ""
echo "  ══════════════════════════════════════════════════"
echo "   ProspectParser Pro - Build Complet"
echo "   Developed by Dragu Eduard"
echo "  ══════════════════════════════════════════════════"
echo ""

# ─── 1. Verifică cerințe ───
echo "[1/5] Verificare cerințe..."

if ! command -v javac &> /dev/null; then
    echo "  → Instalare Java JDK..."
    sudo apt-get update -qq
    sudo apt-get install -y -qq openjdk-21-jdk
fi
echo "  ✓ Java: $(javac -version 2>&1)"

if ! command -v mvn &> /dev/null; then
    echo "  → Instalare Maven..."
    sudo apt-get install -y -qq maven
fi
echo "  ✓ Maven: $(mvn -version 2>&1 | head -1)"

# ─── 2. Compilare JAR ───
echo "[2/5] Compilare si obfuscare..."
mvn clean package -q -DskipTests 2>&1 | grep -i "error" || true

# Foloseste JAR-ul obfuscat daca exista
if [ -f target/prospect-parser-1.0.0-obf.jar ]; then
    cp target/prospect-parser-1.0.0-obf.jar prospect-parser-1.0.0.jar
    echo "  ✓ JAR obfuscat creat (cod protejat) ($(du -h prospect-parser-1.0.0.jar | cut -f1))"
elif [ -f target/prospect-parser-1.0.0.jar ]; then
    cp target/prospect-parser-1.0.0.jar .
    echo "  ⚠ JAR normal creat (ProGuard nu a rulat, codul NU e protejat)"
    echo "    Verificati erorile: mvn package"
else
    echo "EROARE: Compilarea a esuat! Rulati: mvn clean package"
    exit 1
fi

# ─── 3. Creare pachet Windows portabil ───
echo "[3/5] Creare pachet Windows..."

WIN_DIR="$SCRIPT_DIR/ProspectParser-Windows"
rm -rf "$WIN_DIR"
mkdir -p "$WIN_DIR"

# Copiază JAR-ul
cp prospect-parser-1.0.0.jar "$WIN_DIR/"

# Creează launcher .bat
cat > "$WIN_DIR/ProspectParser.bat" << 'BATEOF'
@echo off
chcp 65001 >nul 2>&1
title ProspectParser Pro - Dragu Eduard

:: Verifică dacă avem JRE local
if exist "%~dp0jre\bin\java.exe" (
    set JAVA_CMD=%~dp0jre\bin\java.exe
    goto :run
)

:: Verifică Java pe sistem
java -version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    set JAVA_CMD=java
    goto :run
)

:: Nu avem Java
echo.
echo  ╔══════════════════════════════════════════════════╗
echo  ║  Java nu este instalat!                         ║
echo  ║                                                  ║
echo  ║  Optiuni:                                        ║
echo  ║  1. Descarcati Adoptium JRE 21 de la:            ║
echo  ║     https://adoptium.net/                        ║
echo  ║                                                  ║
echo  ║  2. Sau puneti un folder "jre" langa acest .bat  ║
echo  ║     (dezarhivati un JRE portabil)                ║
echo  ╚══════════════════════════════════════════════════╝
echo.
pause
exit /b 1

:run
echo Pornire ProspectParser Pro...
"%JAVA_CMD%" --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
             --add-opens javafx.graphics/com.sun.glass.ui=ALL-UNNAMED ^
             -Dfile.encoding=UTF-8 ^
             -jar "%~dp0prospect-parser-1.0.0.jar" %*

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo  Eroare la pornire. Verificati Java 17+.
    pause
)
BATEOF

# Creează README pentru Windows
cat > "$WIN_DIR/CITESTE-MA.txt" << 'READEOF'
══════════════════════════════════════════════════════════
  ProspectParser Pro
  Developed by Dragu Eduard
══════════════════════════════════════════════════════════

CUM RULEZ:
  Dublu-click pe ProspectParser.bat

DACĂ NU MERGE (nu ai Java):

  Varianta A - Instalează Java:
    1. Descarcă de la: https://adoptium.net/
    2. Alege "Latest LTS" → Windows x64 → MSI
    3. Instalează (next, next, finish)
    4. Dublu-click pe ProspectParser.bat

  Varianta B - JRE portabil (fără instalare):
    1. Descarcă JRE 21 de la: https://adoptium.net/temurin/releases/
       → Alege: OS=Windows, Arch=x64, Package=JRE, Tip=.zip
    2. Dezarhivează ZIP-ul
    3. Redenumește folderul dezarhivat în "jre"
    4. Pune folderul "jre" LÂNGĂ ProspectParser.bat
    5. Dublu-click pe ProspectParser.bat

══════════════════════════════════════════════════════════
READEOF

echo "  ✓ Pachet Windows creat în: ProspectParser-Windows/"

# ─── 4. Descarcă JRE Windows portabil (opțional) ───
echo "[4/5] Descărcare JRE Windows portabil..."

JRE_URL="https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jre/hotspot/normal/eclipse"
JRE_ZIP="$WIN_DIR/jre-windows.zip"

if command -v curl &> /dev/null; then
    echo "  → Descărcare Adoptium JRE 21 Windows x64..."
    if curl -sL -o "$JRE_ZIP" "$JRE_URL" 2>/dev/null && [ -s "$JRE_ZIP" ] && file "$JRE_ZIP" | grep -q "Zip"; then
        echo "  → Dezarhivare JRE..."
        cd "$WIN_DIR"
        unzip -q "$JRE_ZIP" 2>/dev/null
        # Redenumește folderul în "jre"
        JRE_FOLDER=$(ls -d jdk-* 2>/dev/null | head -1)
        if [ -n "$JRE_FOLDER" ] && [ -d "$JRE_FOLDER" ]; then
            mv "$JRE_FOLDER" jre
            rm -f "$JRE_ZIP"
            echo "  ✓ JRE Windows inclus! Userul nu trebuie să instaleze nimic."
        else
            rm -f "$JRE_ZIP"
            echo "  ⚠ JRE nu s-a dezarhivat corect. Userul va trebui să instaleze Java."
        fi
        cd "$SCRIPT_DIR"
    else
        rm -f "$JRE_ZIP"
        echo "  ⚠ Nu am putut descărca JRE. Userul va trebui să instaleze Java."
        echo "    (Poți descărca manual de la https://adoptium.net/ și pune în folder 'jre')"
    fi
else
    echo "  ⚠ curl nu e instalat. Userul va trebui să instaleze Java."
fi

# ─── 5. Creare ZIP final ───
echo "[5/5] Creare ZIP distribuibil..."
cd "$SCRIPT_DIR"
rm -f ProspectParser-Windows.zip
cd ProspectParser-Windows
zip -r -q "$SCRIPT_DIR/ProspectParser-Windows.zip" .
cd "$SCRIPT_DIR"

ZIP_SIZE=$(du -h ProspectParser-Windows.zip | cut -f1)

echo ""
echo "  ══════════════════════════════════════════════════"
echo "   BUILD COMPLET!"
echo ""
echo "   Pentru Linux:"
echo "     ./run.sh"
echo ""
echo "   Pentru Windows (trimite acest ZIP):"
echo "     ProspectParser-Windows.zip ($ZIP_SIZE)"
echo "     → Userul dezarhivează și dă dublu-click"
echo "       pe ProspectParser.bat"
echo ""
if [ -d "ProspectParser-Windows/jre" ]; then
echo "   ✓ JRE INCLUS - userul NU trebuie să instaleze nimic!"
else
echo "   ⚠ JRE nu e inclus - userul trebuie să instaleze Java 17+"
echo "     Poți adăuga manual: descarcă JRE de la adoptium.net,"
echo "     dezarhivează, redenumește în 'jre', pune în folder"
fi
echo "  ══════════════════════════════════════════════════"
echo ""
