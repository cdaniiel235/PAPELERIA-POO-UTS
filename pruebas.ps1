$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
& ./compilar.ps1
New-Item -ItemType Directory -Force target/test-classes | Out-Null
$fuentes = Get-ChildItem src/test/java/edu/uts/inventario/*.java | ForEach-Object FullName
& javac --release 17 -encoding UTF-8 -cp 'target/classes;lib/*' -d target/test-classes $fuentes
if ($LASTEXITCODE -ne 0) { throw 'No se pudieron compilar las pruebas.' }
& java -cp 'target/classes;target/test-classes;lib/*' edu.uts.inventario.PruebaInventario
if ($LASTEXITCODE -ne 0) { throw 'Una prueba fallo.' }
& java -cp 'target/classes;target/test-classes;lib/*' edu.uts.inventario.PruebaTemario
if ($LASTEXITCODE -ne 0) { throw 'Una prueba del corte 3 fallo.' }
& java -cp 'target/classes;target/test-classes;lib/*' edu.uts.inventario.PruebaVentas
if ($LASTEXITCODE -ne 0) { throw 'Una prueba de ventas fallo.' }
& java -cp 'target/classes;target/test-classes;lib/*' edu.uts.inventario.PruebaAnulacionVentas
if ($LASTEXITCODE -ne 0) { throw 'Una prueba de anulacion o reporte de ventas fallo.' }
& java -cp 'target/classes;target/test-classes;lib/*' edu.uts.inventario.PruebaUsuarios
if ($LASTEXITCODE -ne 0) { throw 'Una prueba de usuarios fallo.' }
