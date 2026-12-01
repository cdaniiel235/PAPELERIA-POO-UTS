@echo off
cd /d "%~dp0"
java -cp "dist/inventario-papeleria.jar;lib/*" edu.uts.inventario.Main
if errorlevel 1 pause
