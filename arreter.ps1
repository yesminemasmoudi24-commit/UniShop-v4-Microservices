# Arrête tous les microservices UniShop v4 lancés par demarrer.ps1 (processus java de ce dossier).
$procs = Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -like '*UniShop-v4-Microservices*' }
foreach ($p in $procs) {
    Stop-Process -Id $p.ProcessId -Force
    Write-Host "Arrêté : PID $($p.ProcessId)"
}
if (-not $procs) { Write-Host "Aucun microservice UniShop v4 en cours." }
