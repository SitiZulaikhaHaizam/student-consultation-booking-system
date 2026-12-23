@echo off
rem Compile and run SCBS (needs JDK 17 or newer)
cd /d "%~dp0"
if not exist out mkdir out
javac -sourcepath src -d out src\Main.java
if errorlevel 1 exit /b 1
java -cp out Main
pause
