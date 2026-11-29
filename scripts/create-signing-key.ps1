# Creates the Finanziere upload keystore and its properties file, following the layout used for the
# other apps:  <keys dir>\finanziere-release.jks  and  <keys dir>\finanziere-signing.properties
# Passwords are generated here, written only to the properties file, and never printed.
# Usage (PowerShell):  .\scripts\create-signing-key.ps1
param(
    [string]$Jdk = "$env:USERPROFILE\.jdks\jdk-17.0.21.0.3",
    [string]$KeysDir = "$env:USERPROFILE\.android-keys"
)
$ErrorActionPreference = 'Stop'

$keytool = Join-Path $Jdk 'bin\keytool.exe'
$jks = Join-Path $KeysDir 'finanziere-release.jks'
$props = Join-Path $KeysDir 'finanziere-signing.properties'
$alias = 'finanziere'

if (-not (Test-Path $keytool)) { throw "keytool not found at $keytool" }
if ((Test-Path $jks) -or (Test-Path $props)) { throw "Key files already exist in $KeysDir. Not overwriting." }
New-Item -ItemType Directory -Force -Path $KeysDir | Out-Null

function New-Password {
    $bytes = New-Object byte[] 24
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    ([Convert]::ToBase64String($bytes)) -replace '[^A-Za-z0-9]', 'x'
}
$storePassword = New-Password
$env:FIN_STORE_PASS = $storePassword

try {
    & $keytool -genkeypair -keystore $jks -storetype PKCS12 -storepass:env FIN_STORE_PASS `
        -keypass:env FIN_STORE_PASS -alias $alias -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=AG Apps Production, O=AG Apps Production"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }

    $storeFile = $jks -replace '\\', '/'
    @(
        "storeFile=$storeFile",
        "storePassword=$storePassword",
        "keyAlias=$alias",
        "keyPassword=$storePassword"
    ) | Set-Content -Path $props -Encoding ASCII

    Write-Host "Created $jks"
    Write-Host "Created $props"
    Write-Host ""
    Write-Host "Certificate fingerprints (needed for the OAuth client and Play Console):"
    & $keytool -list -v -keystore $jks -storepass:env FIN_STORE_PASS -alias $alias |
        Select-String 'SHA1:|SHA256:'
}
finally {
    Remove-Item Env:FIN_STORE_PASS -ErrorAction SilentlyContinue
}
Write-Host ""
Write-Host "Back up both files somewhere safe. Never commit them."
