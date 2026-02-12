@echo off
chcp 65001 >nul 2>&1
echo.
echo  ══════════════════════════════════════════════════
echo   ProspectParser Pro - Build Script
echo   Developed by Dragu Eduard
echo  ══════════════════════════════════════════════════
echo.

:: Verifică Maven
mvn --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo  EROARE: Maven nu este instalat!
    echo  Descarcati de la: https://maven.apache.org/download.cgi
    echo.
    pause
    exit /b 1
)

:: Verifică Java
java -version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo  EROARE: Java nu este instalat!
    echo  Descarcati Java 17+ de la: https://adoptium.net/
    echo.
    pause
    exit /b 1
)

echo  [1/2] Compilare si impachetare...
call mvn clean package -q -DskipTests
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo  EROARE la compilare! Verificati erorile de mai sus.
    pause
    exit /b 1
)

echo  [2/2] Copiere JAR...
copy /Y target\prospect-parser-1.0.0.jar . >nul
echo.
echo  ══════════════════════════════════════════════════
echo   BUILD COMPLET!
echo.
echo   Fisiere create:
echo     prospect-parser-1.0.0.jar  (aplicatia)
echo     ProspectParser.bat          (launcher)
echo.
echo   Pornire: dublu-click pe ProspectParser.bat
echo   Sau: java -jar prospect-parser-1.0.0.jar
echo  ══════════════════════════════════════════════════
echo.
pause
