<#
.SYNOPSIS
    Construit puis démarre toute l'architecture microservices de UniShop, dans l'ordre.
.DESCRIPTION
    1. config-service      (8888)  configuration centralisée
    2. discovery-service   (8761)  annuaire Eureka
    3. catalogue-service   (8091 et 8093 : DEUX instances, pour la répartition de charge)
    4. commande-service    (8092)
    5. gateway-service     (9999)  point d'entrée unique
    Chaque service s'ouvre dans sa propre fenêtre (journaux visibles).
    Prérequis : MySQL/MariaDB de XAMPP démarré (les bases catalogue_db et commande_db sont créées automatiquement).
.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\demarrer.ps1
    powershell -ExecutionPolicy Bypass -File .\demarrer.ps1 -SansBuild
#>
param([switch]$SansBuild)

$ErrorActionPreference = 'Stop'
$env:PATH = "C:\apache-maven-3.9.16\bin;" + $env:PATH
$env:JAVA_HOME = "C:\java\jdk-21.0.13.1+2"
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
Set-Location $PSScriptRoot

if (-not $SansBuild) {
    Write-Host "Construction des 5 microservices (mvn package)..." -ForegroundColor Cyan
    & mvn -q -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw "La construction Maven a échoué." }
}

function Lancer([string]$Titre, [string]$Module, [string]$Port) {
    $jar = Join-Path $PSScriptRoot "$Module\target\$Module.jar"
    $cmd = "`$host.UI.RawUI.WindowTitle = '$Titre'; `$env:PORT = '$Port'; & '$java' -jar '$jar'"
    Start-Process powershell -ArgumentList '-NoExit', '-Command', $cmd | Out-Null
    Write-Host "  -> $Titre lancé (port $Port)"
}

function Attendre([string]$Url, [string]$Quoi, [int]$Secondes = 120) {
    $fin = (Get-Date).AddSeconds($Secondes)
    while ((Get-Date) -lt $fin) {
        try { $r = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { Write-Host "     OK : $Quoi" -ForegroundColor Green; return } } catch { }
        Start-Sleep -Seconds 2
    }
    throw "Délai dépassé en attendant $Quoi ($Url). Consultez sa fenêtre."
}

Write-Host "1/5 Configuration" -ForegroundColor Cyan
Lancer 'config-service :8888' 'config-service' '8888'
Attendre 'http://localhost:8888/actuator/health' 'config-service'

Write-Host "2/5 Découverte (Eureka)" -ForegroundColor Cyan
Lancer 'discovery-service :8761' 'discovery-service' '8761'
Attendre 'http://localhost:8761/' 'discovery-service'

Write-Host "3/5 Catalogue (2 instances)" -ForegroundColor Cyan
Lancer 'catalogue-service :8091' 'catalogue-service' '8091'
Lancer 'catalogue-service :8093' 'catalogue-service' '8093'
Attendre 'http://localhost:8091/actuator/health' 'catalogue-service :8091'
Attendre 'http://localhost:8093/actuator/health' 'catalogue-service :8093'

Write-Host "4/5 Commandes" -ForegroundColor Cyan
Lancer 'commande-service :8092' 'commande-service' '8092'
Attendre 'http://localhost:8092/actuator/health' 'commande-service'

Write-Host "5/5 Gateway" -ForegroundColor Cyan
Lancer 'gateway-service :9999' 'gateway-service' '9999'
Attendre 'http://localhost:9999/actuator/health' 'gateway-service'
Write-Host "     Attente de l'enregistrement des services dans Eureka..."
Attendre 'http://localhost:9999/api/produits' 'route /api/produits via la gateway' 90
Attendre 'http://localhost:9999/api/commandes' 'route /api/commandes via la gateway' 90

Write-Host ""
Write-Host "Architecture démarrée." -ForegroundColor Green
Write-Host "  Point d'entrée unique : http://localhost:9999/api/produits"
Write-Host "  Tableau Eureka        : http://localhost:8761"
Write-Host "  Configuration         : http://localhost:8888/catalogue-service/default"
Write-Host "  Tests                 : powershell -ExecutionPolicy Bypass -File .\tests\tester-microservices.ps1"
