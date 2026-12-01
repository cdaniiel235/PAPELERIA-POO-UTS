$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
# java.home permite encontrar jar aunque Windows solo tenga java y javac en PATH.
$inicio = New-Object System.Diagnostics.ProcessStartInfo
$inicio.FileName = 'java'
$inicio.Arguments = '-XshowSettings:properties -version'
$inicio.UseShellExecute = $false
$inicio.CreateNoWindow = $true
$inicio.RedirectStandardError = $true
$proceso = [System.Diagnostics.Process]::Start($inicio)
$configuracion = $proceso.StandardError.ReadToEnd()
$proceso.WaitForExit()
if ($proceso.ExitCode -ne 0) { throw 'No se pudo consultar el JDK.' }
$rutaJdk = [regex]::Match($configuracion, 'java.home\s*=\s*([^\r\n]+)').Groups[1].Value.Trim()
if (-not (Test-Path -LiteralPath "$rutaJdk\bin\javac.exe")) {
    throw 'Instala un JDK 17 o posterior y configura java en PATH.'
}
New-Item -ItemType Directory -Force target/classes,dist | Out-Null
$fuentes = Get-ChildItem src/main/java/edu/uts/inventario/*.java | ForEach-Object FullName
& "$rutaJdk\bin\javac.exe" --release 17 -encoding UTF-8 -cp 'lib/*' -d target/classes $fuentes
if ($LASTEXITCODE -ne 0) { throw 'Fallo la compilacion.' }
Copy-Item -LiteralPath src/main/resources/META-INF -Destination target/classes -Recurse -Force
& "$rutaJdk\bin\jar.exe" --create --file dist/inventario-papeleria.jar --main-class edu.uts.inventario.Main -C target/classes .
if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear el JAR.' }
Write-Host 'Compilacion terminada. Abre ejecutar.cmd para iniciar.'
