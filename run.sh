#!/bin/bash
# ProspectParser Pro - Launcher
# Dublu-click sau ./run.sh

cd "$(dirname "$0")"

if [ ! -f prospect-parser-1.0.0.jar ]; then
    echo "JAR-ul nu exista! Rulati mai intai: ./build.sh"
    read -p "Apasati Enter..."
    exit 1
fi

java --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED \
     --add-opens javafx.graphics/com.sun.glass.ui=ALL-UNNAMED \
     -Dfile.encoding=UTF-8 \
     -jar prospect-parser-1.0.0.jar "$@"
