param(
    [Parameter(Mandatory = $true)]
    [string]$ApkPath,
    [string]$OutputRoot = ""
)

$ErrorActionPreference = "Stop"
$ApktoolVersion = "3.0.3"
$ApktoolUrl = "https://github.com/iBotPeaches/Apktool/releases/download/v3.0.3/apktool_3.0.3.jar"
$ApktoolSha256 = "dbf930b076c6b9be08d57c449cacefc3bdd6b71ebd59b3066fc0e1f5b14f9423"

$resolvedApk = (Resolve-Path -LiteralPath $ApkPath).Path
if (-not (Test-Path -LiteralPath $resolvedApk -PathType Leaf)) {
    throw "APK não encontrado: $ApkPath"
}
if ([IO.Path]::GetExtension($resolvedApk).ToLowerInvariant() -ne ".apk") {
    throw "O arquivo informado não é um .apk."
}
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "Java não encontrado. Instale o JDK 17 ou superior e tente novamente."
}

$scriptPath = $MyInvocation.MyCommand.Path
if ([string]::IsNullOrWhiteSpace($scriptPath)) { throw "Não foi possível localizar o caminho deste script. Salve o arquivo .ps1 no disco antes de executar." }
if ([string]::IsNullOrWhiteSpace($OutputRoot)) { $OutputRoot = Join-Path (Split-Path -Parent $scriptPath) "..\..\port-work" }
$root = [IO.Path]::GetFullPath($OutputRoot)
New-Item -ItemType Directory -Force -Path $root | Out-Null
$toolPath = Join-Path $root "apktool_$ApktoolVersion.jar"

if (-not (Test-Path -LiteralPath $toolPath)) {
    Write-Host "Baixando Apktool $ApktoolVersion da distribuição oficial..."
    Invoke-WebRequest -Uri $ApktoolUrl -OutFile $toolPath
}

$toolHash = (Get-FileHash -LiteralPath $toolPath -Algorithm SHA256).Hash.ToLowerInvariant()
if ($toolHash -ne $ApktoolSha256) {
    Remove-Item -LiteralPath $toolPath -Force
    throw "Hash do Apktool não confere. O arquivo foi removido por segurança."
}

$apkHash = (Get-FileHash -LiteralPath $resolvedApk -Algorithm SHA256).Hash.ToLowerInvariant()
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$projectDir = Join-Path $root "opentorque-decoded-$stamp"
$zipPath = Join-Path $root "opentorque-decoded-$stamp.zip"

Write-Host "APK SHA-256: $apkHash"
Write-Host "Decodificando resources, manifest e DEX para Smali..."
& java -jar $toolPath d --force -o $projectDir $resolvedApk
if ($LASTEXITCODE -ne 0) {
    throw "Apktool falhou com código $LASTEXITCODE. O diretório de saída foi preservado para diagnóstico."
}

$manifestPath = Join-Path $projectDir "AndroidManifest.xml"
$apktoolYml = Join-Path $projectDir "apktool.yml"
if (-not (Test-Path $manifestPath) -or -not (Test-Path $apktoolYml)) {
    throw "A saída não contém AndroidManifest.xml e apktool.yml; não será empacotada como projeto válido."
}

$smaliDirs = @(Get-ChildItem -LiteralPath $projectDir -Directory -Filter "smali*" -ErrorAction SilentlyContinue)
$smaliCount = 0
foreach ($dir in $smaliDirs) {
    $smaliCount += @(Get-ChildItem -LiteralPath $dir.FullName -Recurse -File -Filter "*.smali").Count
}
if ($smaliCount -eq 0) {
    throw "Nenhum arquivo Smali foi encontrado. A decodificação do código não foi concluída."
}

Write-Host "Compactando projeto decodificado..."
Compress-Archive -Path (Join-Path $projectDir "*") -DestinationPath $zipPath -CompressionLevel Optimal
Write-Host ""
Write-Host "DECODIFICAÇÃO CONCLUÍDA"
Write-Host "Pasta: $projectDir"
Write-Host "ZIP:   $zipPath"
Write-Host "Arquivos Smali: $smaliCount"
Write-Host "SHA-256 APK de entrada: $apkHash"
Write-Host ""
Write-Host "Envie o ZIP gerado nesta conversa. Não envie chaves de assinatura nem dados privados."
