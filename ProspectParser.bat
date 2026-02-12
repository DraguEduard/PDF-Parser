@echo off
chcp 65001 >nul 2>&1
title ProspectParser Pro - Dragu Eduard

:: Verifică Java
java -version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo  EROARE: Java nu este instalat!
    echo.
    echo  Descarcati Java 17+ de la: https://adoptium.net/
    echo  Sau: https://www.oracle.com/java/technologies/downloads/
    echo.
    pause
    exit /b 1
)

:: Verifică versiunea Java >= 17
for /f "tokens=3" %%g in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    set JAVA_VER=%%g
)
set JAVA_VER=%JAVA_VER:"=%

:: Lansează aplicația
echo Pornire ProspectParser Pro...
java --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
     --add-opens javafx.graphics/com.sun.glass.ui=ALL-UNNAMED ^
     -Dfile.encoding=UTF-8 ^
     -jar prospect-parser-1.0.0.jar %*

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo  Eroare la pornirea aplicatiei. Verificati ca aveti Java 17+.
    echo  Rulati: java -version
    echo.
    pause
)
