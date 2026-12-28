[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$ProjectDir,
    [Parameter(Mandatory=$true)][string]$ApktoolJar,
    [Parameter(Mandatory=$true)][string]$AndroidBuildTools,
    [string]$OutputDir = ""
)
$ErrorActionPreference = "Stop"
function Require-Path([string]$Path,[string]$Label) {
    if (-not (Test-Path -LiteralPath $Path)) { throw "$Label não encontrado: $Path" }
}
Require-Path $ProjectDir "Pasta decodificada do Torque Pro"
Require-Path (Join-Path $ProjectDir "apktool.yml") "apktool.yml"
Require-Path (Join-Path $ProjectDir "AndroidManifest.xml") "AndroidManifest.xml"
Require-Path $ApktoolJar "Apktool JAR"
Require-Path $AndroidBuildTools "Android SDK Build-Tools"
$zipalign = Join-Path $AndroidBuildTools "zipalign.exe"
$apksigner = Join-Path $AndroidBuildTools "apksigner.bat"
if (-not (Test-Path $apksigner)) { $apksigner = Join-Path $AndroidBuildTools "apksigner.exe" }
Require-Path $zipalign "zipalign"
Require-Path $apksigner "apksigner"
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw "Java/JDK não encontrado no PATH." }
if (-not (Get-Command keytool -ErrorAction SilentlyContinue)) { throw "keytool não encontrado no PATH." }
if ([string]::IsNullOrWhiteSpace($OutputDir)) { $OutputDir = Join-Path (Split-Path -Parent $ProjectDir) "build-torque-evolution" }
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$unsigned = Join-Path $OutputDir "TorqueEvolution-unsigned.apk"
$aligned = Join-Path $OutputDir "TorqueEvolution-aligned.apk"
$signed = Join-Path $OutputDir "TorqueEvolution.apk"
$keystore = Join-Path $OutputDir "torque-evolution-local.jks"
$secure = Read-Host "Digite uma senha forte para a keystore (mínimo 12 caracteres)" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
if ($password.Length -lt 12) { throw "Use uma senha com pelo menos 12 caracteres." }
if (-not (Test-Path $keystore)) {
    & keytool -genkeypair -v -keystore $keystore -alias torqueevolution -keyalg RSA -keysize 3072 -validity 10000 -storepass $password -keypass $password -dname "CN=Torque Evolution, OU=Android, O=Torque Evolution, L=Brazil, ST=SC, C=BR"
    if ($LASTEXITCODE -ne 0) { throw "Falha ao criar keystore." }
}
Write-Host "[1/4] Reconstruindo o APK..."
& java -jar $ApktoolJar b $ProjectDir -o $unsigned
if ($LASTEXITCODE -ne 0) { throw "Apktool falhou ($LASTEXITCODE)." }
Write-Host "[2/4] Aplicando zipalign..."
& $zipalign -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign falhou ($LASTEXITCODE)." }
Write-Host "[3/4] Assinando APK..."
& $apksigner sign --ks $keystore --ks-key-alias torqueevolution --ks-pass "pass:$password" --key-pass "pass:$password" --out $signed $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner falhou ($LASTEXITCODE)." }
Write-Host "[4/4] Validando assinatura..."
& $apksigner verify --verbose --print-certs $signed
if ($LASTEXITCODE -ne 0) { throw "A verificação da assinatura falhou." }
Write-Host "APK reconstruído e assinatura verificada: $signed"
Write-Warning "A assinatura local não permite atualizar a versão instalada pela Play Store. Guarde a keystore e a senha."
