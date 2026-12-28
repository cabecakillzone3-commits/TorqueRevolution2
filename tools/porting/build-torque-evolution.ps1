#Requires -Version 5.1
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$ProjectDir,
    [Parameter(Mandatory=$true)][string]$ApktoolJar,
    [Parameter(Mandatory=$true)][string]$AndroidBuildTools,
    [Parameter(Mandatory=$true)][string]$OutputDir,
    [string]$KeystorePath = ""
)
$ErrorActionPreference = "Stop"
function Require-Path([string]$Path,[string]$Label) {
    if (-not (Test-Path -LiteralPath $Path)) { throw "$Label não encontrado: $Path" }
}
Require-Path $ProjectDir "Pasta do projeto decodificado"
Require-Path $ApktoolJar "Apktool JAR"
Require-Path $AndroidBuildTools "Android SDK Build-Tools"
$zipalign = Join-Path $AndroidBuildTools "zipalign.exe"
$apksigner = Join-Path $AndroidBuildTools "apksigner.bat"
if (-not (Test-Path $apksigner)) { $apksigner = Join-Path $AndroidBuildTools "apksigner.exe" }
Require-Path $zipalign "zipalign"
Require-Path $apksigner "apksigner"
Require-Path (Get-Command java -ErrorAction Stop).Source "Java"
Require-Path (Get-Command keytool -ErrorAction Stop).Source "keytool"
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$unsigned = Join-Path $OutputDir "TorqueEvolution-unsigned.apk"
$aligned = Join-Path $OutputDir "TorqueEvolution-aligned.apk"
$signed = Join-Path $OutputDir "TorqueEvolution.apk"
if ([string]::IsNullOrWhiteSpace($KeystorePath)) { $KeystorePath = Join-Path $OutputDir "torque-evolution-release-local.jks" }
if (-not (Test-Path $KeystorePath)) {
    $secure = Read-Host "Crie uma senha forte para a chave local" -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
    if ($password.Length -lt 12) { throw "Use uma senha com pelo menos 12 caracteres." }
    & keytool -genkeypair -v -keystore $KeystorePath -alias torqueevolution -keyalg RSA -keysize 3072 -validity 10000 -storepass $password -keypass $password -dname "CN=Torque Evolution, OU=Android, O=Torque Evolution, L=Brazil, ST=SC, C=BR"
    if ($LASTEXITCODE -ne 0) { throw "Falha ao criar keystore." }
} else {
    $secure = Read-Host "Senha da keystore existente" -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}
Write-Host "[1/4] Reconstruindo com Apktool..."
& java -jar $ApktoolJar b $ProjectDir -o $unsigned
if ($LASTEXITCODE -ne 0) { throw "Apktool falhou ($LASTEXITCODE)." }
Write-Host "[2/4] Aplicando zipalign..."
& $zipalign -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign falhou ($LASTEXITCODE)." }
Write-Host "[3/4] Assinando..."
& $apksigner sign --ks $KeystorePath --ks-key-alias torqueevolution --ks-pass "pass:$password" --key-pass "pass:$password" --out $signed $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner falhou ($LASTEXITCODE)." }
Write-Host "[4/4] Verificando assinatura..."
& $apksigner verify --verbose --print-certs $signed
if ($LASTEXITCODE -ne 0) { throw "Verificação da assinatura falhou." }
Write-Host "APK reconstruído e assinatura verificada: $signed"
Write-Warning "A assinatura é própria. Não permite atualização sobre o APK da Play Store. Guarde a keystore e a senha em local seguro."
