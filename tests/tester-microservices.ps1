<#
.SYNOPSIS
    Teste l'architecture microservices de bout en bout, uniquement par la gateway (port 9999).
.DESCRIPTION
    Vérifie : annuaire Eureka, configuration centralisée, routage, répartition de charge entre
    les deux instances du catalogue, communication commande -> catalogue (réservation de stock),
    compensation, annulation, et non-exposition des endpoints internes.
#>
param([string]$Gateway = "http://localhost:9999")
$ErrorActionPreference = 'Stop'
$script:ok = 0; $script:ko = 0

function Appel([string]$Methode, [string]$Url, $Corps = $null) {
    $p = @{ Uri = $Url; Method = $Methode; UseBasicParsing = $true; ContentType = 'application/json; charset=utf-8'; Headers = @{ Accept = 'application/json' } }
    if ($null -ne $Corps) { $p.Body = [Text.Encoding]::UTF8.GetBytes(($Corps | ConvertTo-Json -Depth 5 -Compress)) }
    try {
        $r = Invoke-WebRequest @p
        $txt = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
        return [pscustomobject]@{ Code = [int]$r.StatusCode; Json = $(if ($txt) { $txt | ConvertFrom-Json }); Instance = $r.Headers['X-Instance'] }
    } catch [System.Net.WebException] {
        if (-not $_.Exception.Response) { throw "Injoignable : $Url (architecture démarrée ?)" }
        $txt = (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream(), [Text.Encoding]::UTF8)).ReadToEnd()
        $json = $null; try { $json = $txt | ConvertFrom-Json } catch { }
        return [pscustomobject]@{ Code = [int]$_.Exception.Response.StatusCode; Json = $json; Instance = $null }
    }
}

function Verifier([string]$Nom, [bool]$Condition, [string]$Detail = '') {
    if ($Condition) { $script:ok++; Write-Host ("[OK] {0,-58} {1}" -f $Nom, $Detail) -ForegroundColor Green }
    else            { $script:ko++; Write-Host ("[KO] {0,-58} {1}" -f $Nom, $Detail) -ForegroundColor Red }
}

Write-Host "Tests de l'architecture microservices UniShop v4" -ForegroundColor Cyan
Write-Host ("-" * 100)

# --- Infrastructure
$apps = (Appel GET "http://localhost:8761/eureka/apps").Json.applications.application
$noms = @($apps | ForEach-Object { $_.name })
$nbCatalogue = @(($apps | Where-Object { $_.name -eq 'CATALOGUE-SERVICE' }).instance).Count
Verifier "Eureka : services enregistrés" ($noms -contains 'CATALOGUE-SERVICE' -and $noms -contains 'COMMANDE-SERVICE' -and $noms -contains 'GATEWAY-SERVICE') ($noms -join ', ')
Verifier "Eureka : 2 instances de catalogue-service" ($nbCatalogue -ge 2) "$nbCatalogue instance(s)"

$cfg = (Appel GET "http://localhost:8888/catalogue-service/default").Json
Verifier "Config server : configuration de catalogue-service" ($cfg.propertySources.Count -ge 2) (($cfg.propertySources | ForEach-Object { ($_.name -split '/')[-1] }) -join ' + ')

# --- Routage et répartition de charge (catalogue)
$r = Appel GET "$Gateway/api/produits"
Verifier "Gateway -> catalogue : GET /api/produits" ($r.Code -eq 200 -and @($r.Json).Count -ge 4) "HTTP $($r.Code), $(@($r.Json).Count) produits"
$r = Appel GET "$Gateway/api/produits?q=souris"
Verifier "Gateway -> catalogue : recherche ?q=souris" ($r.Code -eq 200 -and @($r.Json)[0].nom -eq 'Souris sans fil') "HTTP $($r.Code)"

$instances = @(); 1..6 | ForEach-Object { $instances += (Appel GET "$Gateway/api/produits/2").Instance }
$distinctes = @($instances | Sort-Object -Unique)
Verifier "Répartition de charge : 6 appels sur 2 instances" ($distinctes.Count -ge 2) ($instances -join ' | ')

$stock0 = (Appel GET "$Gateway/api/produits/2").Json.stock

# --- Commandes : communication commande-service -> catalogue-service
$r = Appel POST "$Gateway/api/commandes" @{ nom = 'Test Microservices'; email = 'micro@example.com'; lignes = @(@{ produitId = 2; quantite = 1 }, @{ produitId = 3; quantite = 1 }) }
$idCommande = $r.Json.id
Verifier "Gateway -> commande : POST /api/commandes (2 lignes)" ($r.Code -eq 201) "HTTP $($r.Code), commande $idCommande, total $($r.Json.montantTotal)"
$stock1 = (Appel GET "$Gateway/api/produits/2").Json.stock
Verifier "Stock réservé dans catalogue-service (autre base)" ($stock1 -eq $stock0 - 1) "stock $stock0 -> $stock1"

$r = Appel GET "$Gateway/api/commandes/$idCommande"
Verifier "GET /api/commandes/{id} (copie nom/prix du produit)" ($r.Code -eq 200 -and $r.Json.lignes.Count -eq 2) "HTTP $($r.Code)"

# --- Compensation : la 2e ligne échoue, la 1re doit être libérée
$r = Appel POST "$Gateway/api/commandes" @{ nom = 'Test Microservices'; email = 'micro@example.com'; lignes = @(@{ produitId = 2; quantite = 1 }, @{ produitId = 3; quantite = 100000 }) }
$stock2 = (Appel GET "$Gateway/api/produits/2").Json.stock
Verifier "Stock insuffisant sur une ligne : 409" ($r.Code -eq 409) "HTTP $($r.Code) - $($r.Json.message)"
Verifier "Compensation : stock du produit 2 inchangé" ($stock2 -eq $stock1) "stock $stock1 -> $stock2"

# --- Annulation : libération du stock à distance
$r = Appel PATCH "$Gateway/api/commandes/$idCommande/statut" @{ statut = 'ANNULEE' }
$stock3 = (Appel GET "$Gateway/api/produits/2").Json.stock
Verifier "Annulation de la commande" ($r.Code -eq 200 -and $r.Json.statut -eq 'ANNULEE') "HTTP $($r.Code)"
Verifier "Stock libéré dans catalogue-service" ($stock3 -eq $stock0) "stock $stock1 -> $stock3"

# --- Sécurité : les endpoints internes ne passent pas par la gateway
$r = Appel POST "$Gateway/internal/produits/2/reservation" @{ quantite = 1 }
Verifier "Endpoint interne /internal/** non exposé par la gateway" ($r.Code -eq 404) "HTTP $($r.Code)"

Write-Host ("-" * 100)
$c = if ($script:ko -eq 0) { 'Green' } else { 'Red' }
Write-Host "Résultat : $($script:ok) OK, $($script:ko) KO" -ForegroundColor $c
