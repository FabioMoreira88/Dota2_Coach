# Gera o app de gravação para Windows com o jpackage (vem no JDK).
#   .\recorder-app\empacotar.ps1        -> pasta recorder-app\target\dist\Dota2CoachGravador com o .exe
#   .\recorder-app\empacotar.ps1 -Msi   -> instalador .msi (precisa do WiX Toolset instalado)
# Para os jogadores, informe os endereços de produção (sem eles, o app aponta para localhost):
#   .\recorder-app\empacotar.ps1 -Msi -Servidor https://api.exemplo.com.br -Site https://exemplo.com.br
# Rode na pasta backend.
param(
    [switch]$Msi,
    [string]$Servidor = "http://localhost:8080",
    [string]$Site = "http://localhost:3000"
)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

.\mvnw.cmd -q -pl recorder-app -am package -DskipTests "-Dgravador.servidor=$Servidor" "-Dgravador.site=$Site"

$entrada = "recorder-app\target\jpackage-entrada"
$destino = "recorder-app\target\dist"
Remove-Item -Recurse -Force $entrada, $destino -ErrorAction SilentlyContinue
New-Item -ItemType Directory $entrada | Out-Null
Copy-Item "recorder-app\target\dota2coach-gravador.jar" $entrada

$comum = @(
    "--name", "Dota2CoachGravador",
    "--app-version", "0.1.0",
    "--vendor", "Raio-X Coach",
    "--description", "Grava suas partidas de Dota 2 para a análise do coach",
    "--input", $entrada,
    "--main-jar", "dota2coach-gravador.jar",
    "--add-modules", "java.base,java.desktop,java.net.http,jdk.httpserver,java.logging,java.naming,java.xml,java.management",
    "--java-options", "-Xmx128m",
    "--dest", $destino
)

if ($Msi) {
    jpackage --type msi @comum --win-per-user-install --win-menu --win-menu-group "Raio-X Coach" --win-shortcut
} else {
    jpackage --type app-image @comum
}
Write-Host "Pronto: $destino (servidor $Servidor, site $Site)"
