param(
    [string]$MinecraftDir = $(if ($env:MC_GAME_DIR) { $env:MC_GAME_DIR } else { Join-Path $env:APPDATA ".minecraft" }),
    [string]$OutputJar = ""
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$buildClasses = Join-Path $scriptDir "build\classes"
$buildLibs = Join-Path $scriptDir "build\libs"

if (Test-Path $buildClasses) {
    Remove-Item -Recurse -Force $buildClasses
}
New-Item -ItemType Directory -Path $buildClasses -Force | Out-Null
New-Item -ItemType Directory -Path $buildLibs -Force | Out-Null

if (-not $OutputJar) {
    $OutputJar = Join-Path $buildLibs "interactkey-fabric-1.21.1-1.2.0.jar"
}

$processedMods = Get-ChildItem (Join-Path $MinecraftDir ".fabric\processedMods\*.jar") -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
$mcJar = Get-ChildItem (Join-Path $MinecraftDir ".fabric\remappedJars\minecraft-1.21.1-*\client-intermediary.jar") -ErrorAction SilentlyContinue | Select-Object -Last 1 -ExpandProperty FullName
$libraries = Get-ChildItem (Join-Path $MinecraftDir "libraries") -Recurse -Filter "*.jar" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName

if (-not $mcJar) {
    throw "Could not locate client-intermediary.jar under '$MinecraftDir\.fabric\remappedJars'. Pass -MinecraftDir or set MC_GAME_DIR."
}

$jars = @($mcJar) + @($processedMods) + @($libraries) | Where-Object { $_ }
$cp = $jars -join ";"

$srcFile = Join-Path $scriptDir "src\main\java\com\servercandy\interactkey\InteractKeyMod.java"
javac -encoding UTF-8 --release 21 -cp $cp -d $buildClasses $srcFile
if ($LASTEXITCODE -ne 0) {
    throw "Compilation failed with exit code $LASTEXITCODE"
}

Copy-Item -Recurse (Join-Path $scriptDir "src\main\resources\*") $buildClasses -Force

$outDir = Split-Path -Parent $OutputJar
if ($outDir -and -not (Test-Path $outDir)) {
    New-Item -ItemType Directory -Path $outDir -Force | Out-Null
}

jar cf $OutputJar -C $buildClasses .
if ($LASTEXITCODE -ne 0) {
    throw "JAR packaging failed with exit code $LASTEXITCODE"
}

Write-Host "Mod successfully built to $OutputJar"
