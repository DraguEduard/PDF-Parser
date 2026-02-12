#!/bin/bash
# ══════════════════════════════════════════════════════════════
# ProspectParser Pro - Build Script pentru Ubuntu
# Developed by Dragu Eduard
# ══════════════════════════════════════════════════════════════

set -e
echo ""
echo "  ══════════════════════════════════════════════════"
echo "   ProspectParser Pro - Build"
echo "   Developed by Dragu Eduard"
echo "  ══════════════════════════════════════════════════"
echo ""

# 1. Verifică și instalează JDK
if ! command -v javac &> /dev/null; then
    echo "[1/4] Instalare Java JDK 21..."
    sudo apt-get update -qq
    sudo apt-get install -y -qq openjdk-21-jdk
else
    echo "[1/4] Java JDK OK: $(javac -version 2>&1)"
fi

# 2. Verifică și instalează Maven
if ! command -v mvn &> /dev/null; then
    echo "[2/4] Instalare Maven..."
    sudo apt-get install -y -qq maven
else
    echo "[2/4] Maven OK: $(mvn -version 2>&1 | head -1)"
fi

# 3. Compilare
echo "[3/4] Compilare proiect..."
cd "$(dirname "$0")"
mvn clean package -q -DskipTests

# Foloseste JAR-ul obfuscat daca exista, altfel cel normal
if [ -f target/prospect-parser-1.0.0-obf.jar ]; then
    cp target/prospect-parser-1.0.0-obf.jar prospect-parser-1.0.0.jar
    echo "  [OK] JAR obfuscat (cod protejat)"
elif [ -f target/prospect-parser-1.0.0.jar ]; then
    cp target/prospect-parser-1.0.0.jar .
    echo "  [!] JAR normal (ProGuard nu a rulat, codul nu e protejat)"
else
    echo ""
    echo "  EROARE: JAR-ul nu a fost creat!"
    exit 1
fi
JAR_SIZE=$(du -h prospect-parser-1.0.0.jar | cut -f1)

echo "[4/4] Done!"
echo ""
echo "  ══════════════════════════════════════════════════"
echo "   BUILD COMPLET!"
echo ""
echo "   Fișier: prospect-parser-1.0.0.jar ($JAR_SIZE)"
echo ""
echo "   Pornire:"
echo "     ./run.sh"
echo "     sau: dublu-click pe run.sh (dacă e executabil)"
echo "     sau: java -jar prospect-parser-1.0.0.jar"
echo "  ══════════════════════════════════════════════════"
echo ""
