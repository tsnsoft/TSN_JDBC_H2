@echo off
rem Zapusk bez Maven i bez interneta. Nuzhen tolko JDK 17 ili novee.
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    echo JDK not found: javac is not in PATH. Open the project in NetBeans instead.
    pause
    exit /b 1
)
javac -encoding UTF-8 -cp lib\h2-2.3.232.jar -d out src\main\java\tsn\jdbc\h2\*.java
if errorlevel 1 (
    pause
    exit /b 1
)
java -cp "out;lib\h2-2.3.232.jar" tsn.jdbc.h2.Main
if errorlevel 1 pause
