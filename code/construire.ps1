# Fabrique l'appli : Zombie Shooter 2.exe, dans le dossier du dessus (fermer le jeu avant)
# Il faut un JDK (25 ou plus) : celui de JAVA_HOME, sinon le plus recent du dossier .jdks d'IntelliJ.
# -Publication : prepare plutot les fichiers d'une version pour les joueurs, dans code\publication (c'est GitHub qui s'en sert).
param([switch]$Publication)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jeu = Split-Path $PSScriptRoot
$version = (Get-Content version.txt -Raw).Trim()
if ($version -notmatch '^\d+\.\d+(\.\d+){0,2}$') { throw "version.txt : '$version' n'est pas un numero de version" }
function Test-JeuOuvert { [bool](Get-Process 'Zombie Shooter 2' -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq "$jeu\Zombie Shooter 2.exe" }) }
if (-not $Publication -and (Test-JeuOuvert)) { throw 'Le jeu est ouvert : ferme-le, puis relance ce script. Rien n''a ete modifie.' }
$jdk = $env:JAVA_HOME
if (-not $jdk) { $jdk = (Get-ChildItem "$HOME\.jdks" -Directory | Sort-Object LastWriteTime | Select-Object -Last 1).FullName }
function Invoke-Outil($nom, $arguments) {
    & "$jdk\bin\$nom.exe" @arguments
    if ($LASTEXITCODE -ne 0) { throw "$nom a echoue" }
}
function Write-Texte($fichier, $lignes) { [IO.File]::WriteAllText("$PSScriptRoot\$fichier", ($lignes -join "`n") + "`n", (New-Object Text.UTF8Encoding $false)) }

# Un paquet : une archive nommee d'apres son contenu. Meme contenu = meme fichier, au bit pres (ordre et date fixes),
# pour que les joueurs ne retelechargent que ce qui a change.
function New-Paquet($nom, $fichiers, $options) {
    $liste = [string[]]@($fichiers)
    [Array]::Sort($liste, [StringComparer]::Ordinal)
    Write-Texte "construction\$nom.txt" ($liste | ForEach-Object { $d, $f = $_ -split '\|'; "-C $d `"$f`"" })
    Invoke-Outil jar (@('--create', '--file', 'construction\paquet.jar', '--no-manifest', '--date=2026-01-01T00:00:00Z') + $options + "@construction\$nom.txt")
    $empreinte = (Get-FileHash construction\paquet.jar -Algorithm SHA256).Hash.ToLower()
    $fichier = "$nom-$($empreinte.Substring(0, 12)).jar"
    Move-Item construction\paquet.jar "construction\paquets\$fichier"
    "paquet.$nom=$fichier $empreinte $((Get-Item "construction\paquets\$fichier").Length) v$version"
}
function Get-Fichiers($dossier) {
    $racine = (Resolve-Path $dossier).Path
    Get-ChildItem $dossier -Recurse -File | ForEach-Object { ($dossier -replace '\\', '/') + '|' + $_.FullName.Substring($racine.Length + 1).Replace('\', '/') }
}

if (Test-Path construction) { Remove-Item -Recurse -Force construction }
New-Item -ItemType Directory construction\classes, construction\lanceur, construction\jar, construction\paquets | Out-Null
$java = @('--release', '25', '-encoding', 'UTF-8', '-d')
Invoke-Outil javac ($java + 'construction\classes' + (Get-ChildItem src\jeu -Recurse -Filter *.java | ForEach-Object { $_.FullName }))
Invoke-Outil javac ($java + 'construction\lanceur' + 'src\lanceur\Lanceur.java')
Copy-Item version.txt construction\classes
# Les paquets, du plus precis au plus general : chaque fichier va dans le premier qui le reconnait, et le reste avec le code.
# Un paquet deja publie qui ne change pas n'est jamais retelecharge : ne pas renommer ni melanger sans raison.
# Les decors : ceux de la 1.2 restent ensemble (changer cette liste ferait tout retelecharger, 45 Mo).
# Un decor plus recent a son propre paquet, tout seul : decors/ile-1000.png va dans decors-ile.
$anciens = 'archives|arene|batiment|bouchon|camp|camp-etape[1-5]|caserne|casse|centrale|desert|entrainement|entrepot|gala|labo|ligne|lotissement|metro|mine|pont|prefecture|ville'
$nouveaux = Get-ChildItem ressources\decors -Filter *.png | ForEach-Object { $_.BaseName -replace '-\d+$' } | Sort-Object -Unique | Where-Object { $_ -notmatch "^($anciens)$" }
$paquets = @(
    @{ nom = 'decors'; ou = "^decors/($anciens)(-\d+)?\.png$"; options = @('--no-compress') }
    $nouveaux | ForEach-Object { @{ nom = "decors-$_"; ou = "^decors/$_(-\d+)?\.png$"; options = @('--no-compress') } }
    @{ nom = 'musique-hardcore'; ou = '^son/hardcore_gamer(_music|[2-5])\.mp3$'; options = @('--no-compress') }
    @{ nom = 'musique-hardcore-2'; ou = '^son/hardcore_'; options = @('--no-compress') }
    @{ nom = 'musique-2'; ou = '^son/musiques/(horde|cendres|aube|eclipse|ouragan)\.mp3$'; options = @('--no-compress') }
    @{ nom = 'musique-eurobeat'; ou = '^son/eurobeat/'; options = @('--no-compress') }
    @{ nom = 'musique-boss'; ou = '^son/boss/'; options = @('--no-compress') }
    @{ nom = 'musique'; ou = '^son/musiques/'; options = @('--no-compress') }
    @{ nom = 'bruitages'; ou = '^son/'; options = @('--no-compress') }
    @{ nom = 'personnages'; ou = '^(persos|tenues)/'; options = @() }
    @{ nom = 'monstres'; ou = '^monstres/'; options = @() }
    @{ nom = 'campagne'; ou = '^campagne/.*\.png$'; options = @() }
    @{ nom = 'camp'; ou = '^camp/.*\.png$'; options = @() }
    @{ nom = 'interface'; ou = '\.png$'; options = @() })
$contenu = @{}
$reste = foreach ($f in Get-Fichiers 'ressources') {
    $chemin = $f.Substring($f.IndexOf('|') + 1)
    $p = $paquets | Where-Object { $chemin -match $_.ou } | Select-Object -First 1
    if ($p) { $contenu[$p.nom] += @($f) } else { $f }
}
$manifeste = @("version=$version", 'lanceur=1', (New-Paquet 'jeu' (@(Get-Fichiers 'construction\classes') + $reste) @()))
foreach ($p in $paquets) {
    if (-not $contenu[$p.nom]) { throw "le paquet $($p.nom) est vide" }
    $manifeste += New-Paquet $p.nom $contenu[$p.nom] $p.options
}
Write-Texte 'construction\version.properties' $manifeste

Invoke-Outil jar @('--create', '--file', 'construction\jar\lanceur.jar', '--main-class', 'lanceur.Lanceur', '-C', 'construction\lanceur', '.')
Invoke-Outil jpackage @('--type', 'app-image', '--name', 'Zombie Shooter 2', '--app-version', $version, '--icon', 'icone.ico',
    '--input', 'construction\jar', '--main-jar', 'lanceur.jar', '--dest', 'construction\appli',
    '--add-modules', 'java.desktop', '--jlink-options', '--strip-native-commands --strip-debug --no-man-pages --no-header-files --compress zip-9', '--java-options', '--enable-native-access=ALL-UNNAMED', '--java-options', '-Xmx1g')
$appli = 'construction\appli\Zombie Shooter 2'
Copy-Item -Recurse construction\paquets, construction\version.properties "$appli\app"

if ($Publication) {
    # Ce que les joueurs ont deja garde l'etiquette de la version ou il est range : inutile de le renvoyer
    if (Test-Path publication) { Remove-Item -Recurse -Force publication }
    New-Item -ItemType Directory publication | Out-Null
    $avant = if (Test-Path avant.properties) { Get-Content avant.properties } else { @() }
    $final = foreach ($l in $manifeste) {
        $m = $l -split '[= ]'
        $deja = if ($l -like 'paquet.*') { $avant | Where-Object { ($_ -split '[= ]')[2] -eq $m[2] } | Select-Object -First 1 }
        if ($deja) { $deja } else { if ($l -like 'paquet.*') { Copy-Item "construction\paquets\$($m[1])" publication }; $l }
    }
    Write-Texte 'publication\version.properties' $final
    & "$env:SystemRoot\System32\tar.exe" -a -c -f publication\Zombie-Shooter-2.zip -C construction\appli 'Zombie Shooter 2'
    if ($LASTEXITCODE -ne 0) { throw 'Le zip a echoue' }
    Remove-Item -Recurse -Force construction
    Get-ChildItem publication | ForEach-Object { Write-Host ('{0}  {1:n1} Mo' -f $_.Name, ($_.Length / 1MB)) }
    return
}

# L'appli va tout en haut du dossier du jeu : le .exe, et les deux dossiers dont il a besoin
# (il a pu etre ouvert pendant la construction : on ne touche a rien dans ce cas)
if (Test-JeuOuvert) { throw 'Le jeu vient d''etre ouvert : ferme-le, puis relance ce script. Rien n''a ete modifie.' }
foreach ($n in 'app', 'runtime', 'Zombie Shooter 2.exe') {
    if (Test-Path "$jeu\$n") { Remove-Item -Recurse -Force "$jeu\$n" }
    Move-Item "$appli\$n" $jeu
}
Remove-Item -Recurse -Force construction
Write-Host "Appli prete : $jeu\Zombie Shooter 2.exe (version $version)"
