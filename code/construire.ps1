# Fabrique l'appli : Zombie Shooter 2.exe, dans le dossier du dessus (fermer le jeu avant)
# Il faut un JDK (25 ou plus) : celui de JAVA_HOME, sinon le plus recent du dossier .jdks d'IntelliJ.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jeu = Split-Path $PSScriptRoot
function Test-JeuOuvert { [bool](Get-Process 'Zombie Shooter 2' -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq "$jeu\Zombie Shooter 2.exe" }) }
if (Test-JeuOuvert) { throw 'Le jeu est ouvert : ferme-le, puis relance ce script. Rien n''a ete modifie.' }
$jdk = $env:JAVA_HOME
if (-not $jdk) { $jdk = (Get-ChildItem "$HOME\.jdks" -Directory | Sort-Object LastWriteTime | Select-Object -Last 1).FullName }
function Invoke-Outil($nom, $arguments) {
    & "$jdk\bin\$nom.exe" @arguments
    if ($LASTEXITCODE -ne 0) { throw "$nom a echoue" }
}
if (Test-Path construction) { Remove-Item -Recurse -Force construction }
New-Item -ItemType Directory construction\classes, construction\jar | Out-Null

Invoke-Outil javac (@('-encoding', 'UTF-8', '-d', 'construction\classes') + (Get-ChildItem src\jeu\*.java | ForEach-Object { $_.FullName }))
Invoke-Outil jar @('--create', '--file', 'construction\jar\zombie-shooter-2.jar', '--main-class', 'jeu.Fenetre', '-C', 'construction\classes', '.', '-C', 'ressources', '.')
Invoke-Outil jpackage @('--type', 'app-image', '--name', 'Zombie Shooter 2', '--app-version', '1.0', '--icon', 'icone.ico',
    '--input', 'construction\jar', '--main-jar', 'zombie-shooter-2.jar', '--dest', 'construction\appli',
    '--add-modules', 'java.desktop', '--java-options', '--enable-native-access=ALL-UNNAMED', '--java-options', '-Xmx1g')

# L'appli va tout en haut du dossier du jeu : le .exe, et les deux dossiers dont il a besoin
# (il a pu etre ouvert pendant la construction : on ne touche a rien dans ce cas)
if (Test-JeuOuvert) { throw 'Le jeu vient d''etre ouvert : ferme-le, puis relance ce script. Rien n''a ete modifie.' }
foreach ($n in 'app', 'runtime', 'Zombie Shooter 2.exe') {
    if (Test-Path "$jeu\$n") { Remove-Item -Recurse -Force "$jeu\$n" }
    Move-Item "construction\appli\Zombie Shooter 2\$n" $jeu
}
Remove-Item -Recurse -Force construction
Write-Host "Appli prete : $jeu\Zombie Shooter 2.exe"
