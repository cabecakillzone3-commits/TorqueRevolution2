[CmdletBinding()]
param(
    [string]$ApktoolJar = "",
    [string]$AndroidBuildTools = "",
    [string]$OutputDir = ""
)
$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($OutputDir)) { $OutputDir = Join-Path $ProjectRoot "build-torque-evolution" }
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
if ([string]::IsNullOrWhiteSpace($ApktoolJar)) {
    $candidate = Join-Path $ProjectRoot "apktool.jar"
    if (Test-Path $candidate) { $ApktoolJar = $candidate }
}
if (-not (Test-Path $ApktoolJar)) { throw "Apktool JAR não encontrado. Informe -ApktoolJar." }
if ([string]::IsNullOrWhiteSpace($AndroidBuildTools)) {
    $sdk = $env:ANDROID_SDK_ROOT
    if ([string]::IsNullOrWhiteSpace($sdk)) { $sdk = $env:ANDROID_HOME }
    if ($sdk) {
        $bt = Join-Path $sdk "build-tools"
        if (Test-Path $bt) {
            $latest = Get-ChildItem $bt -Directory | Sort-Object Name -Descending | Select-Object -First 1
            if ($latest) { $AndroidBuildTools = $latest.FullName }
        }
    }
}
$zipalign = Join-Path $AndroidBuildTools "zipalign.exe"
$apksigner = Join-Path $AndroidBuildTools "apksigner.bat"
if (-not (Test-Path $apksigner)) { $apksigner = Join-Path $AndroidBuildTools "apksigner.exe" }
if (-not (Test-Path $zipalign)) { throw "zipalign.exe não encontrado; informe -AndroidBuildTools." }
if (-not (Test-Path $apksigner)) { throw "apksigner não encontrado; informe -AndroidBuildTools." }
$unsigned = Join-Path $OutputDir "TorqueEvolution-unsigned.apk"
$aligned = Join-Path $OutputDir "TorqueEvolution-aligned.apk"
$signed = Join-Path $OutputDir "TorqueEvolution.apk"
$keystore = Join-Path $OutputDir "torque-evolution-local.jks"
$alias = "torqueevolution"
Write-Host "[1/5] Reconstruindo APK..."
Push-Location $ProjectRoot
try {
    & java -jar $ApktoolJar b $ProjectRoot -o $unsigned
    if ($LASTEXITCODE -ne 0) { throw "Apktool falhou: $LASTEXITCODE" }
} finally { Pop-Location }
Write-Host "[2/5] Alinhando APK..."
& $zipalign -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign falhou: $LASTEXITCODE" }
if (-not (Test-Path $keystore)) {
    Write-Host "[3/5] Criando chave local..."
    & keytool -genkeypair -v -keystore $keystore -alias $alias -keyalg RSA -keysize 2048 -validity 10000 -storepass "changeit" -keypass "changeit" -dname "CN=Torque Evolution, OU=Local Build, O=Torque Evolution, L=Brazil, ST=SC, C=BR"
    if ($LASTEXITCODE -ne 0) { throw "keytool falhou: $LASTEXITCODE" }
    Write-Warning "Chave criada com senha local padrão changeit. Proteja e substitua antes de distribuir."
} else { Write-Host "[3/5] Reutilizando chave local." }
Write-Host "[4/5] Assinando APK..."
& $apksigner sign --ks $keystore --ks-key-alias $alias --ks-pass pass:changeit --key-pass pass:changeit --out $signed $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner falhou: $LASTEXITCODE" }
Write-Host "[5/5] Verificando assinatura..."
& $apksigner verify --verbose $signed
if ($LASTEXITCODE -ne 0) { throw "Verificação de assinatura falhou." }
Write-Host "APK criado: $signed"
Write-Warning "O pacote permanece org.prowl.torque. A assinatura local não permite atualização sobre a versão da Play Store e a licença Play pode não aceitar o APK modificado."
