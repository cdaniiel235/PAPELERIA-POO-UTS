@echo off
cd /d "%~dp0"
java -Dinventario.db=inventario_demo.db -cp "dist/inventario-papeleria.jar;lib/*" edu.uts.inventario.Main
if errorlevel 1 pause
