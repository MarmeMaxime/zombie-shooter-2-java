# Envoie une nouvelle version AUX JOUEURS :   powershell -ExecutionPolicy Bypass -File code\publier.ps1 1.2
# C'est la seule facon de le faire : committer et pousser ne change rien pour eux.
# Pose l'etiquette v1.2 ; GitHub fabrique alors le jeu et le publie (quelques minutes, onglet Actions du depot).
param([Parameter(Mandatory)][string]$Version)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
function Invoke-Git { & git @args; if ($LASTEXITCODE -ne 0) { throw "git $($args[0]) a echoue" } }
if ($Version -notmatch '^\d+\.\d+(\.\d+){0,2}$') { throw "'$Version' n'est pas un numero de version (exemple : 1.2)" }
if ((& git branch --show-current) -ne 'main') { throw 'Il faut etre sur la branche main.' }
if (& git status --porcelain) { throw 'Il reste des changements a committer : la version ne les contiendrait pas.' }
if (& git ls-remote --tags origin "refs/tags/v$Version") { throw "La version $Version a deja ete publiee." }
$ancienne = (Get-Content code\version.txt -Raw).Trim()
if ([version]$Version -lt [version]$ancienne) { throw "$Version est plus vieille que $ancienne : les joueurs ne la prendraient pas." }
if ($Version -ne $ancienne) {
    [IO.File]::WriteAllText("$PSScriptRoot\version.txt", $Version)
    Invoke-Git add code/version.txt
    Invoke-Git commit -q -m "Version $Version"
}
Invoke-Git tag "v$Version"
& git push -q --atomic origin main "v$Version"
if ($LASTEXITCODE -ne 0) {   # rien n'est parti : on enleve l'etiquette, pour pouvoir relancer la meme commande
    & git tag -d "v$Version" | Out-Null
    throw 'GitHub a refuse l''envoi (la raison est au-dessus). Rien n''est publie.'
}
Write-Host "Version $Version envoyee : GitHub la fabrique, elle arrive chez les joueurs dans quelques minutes."
