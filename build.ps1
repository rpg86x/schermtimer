param(
    [string]$Sdk = "$env:USERPROFILE\AppData\Local\Android\Sdk",
    [string]$Java = 'C:\Program Files\Microsoft\jdk-11.0.16.101-hotspot'
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = $PSScriptRoot
$out = Join-Path $root 'build'
$bt = Join-Path $Sdk 'build-tools\34.0.0'
$android = Join-Path $Sdk 'platforms\android-34\android.jar'
function Run([string]$exe, [string[]]$arguments) {
    & $exe @arguments
    if ($LASTEXITCODE -ne 0) { throw "Build failed: $exe ($LASTEXITCODE)" }
}
New-Item -ItemType Directory -Force -Path $out, "$out\classes", "$out\dex" | Out-Null
$sources = @(Get-ChildItem (Join-Path $root 'src') -Recurse -Filter '*.java' | ForEach-Object FullName)
Run "$Java\bin\javac.exe" (@('-encoding', 'UTF-8', '-source', '8', '-target', '8', '-classpath', $android, '-d', "$out\classes") + $sources)
Run "$Java\bin\jar.exe" @('cf', "$out\classes.jar", '-C', "$out\classes", '.')
Run "$Java\bin\java.exe" @('-cp', "$bt\lib\d8.jar", 'com.android.tools.r8.D8', '--lib', $android, '--min-api', '26', '--output', "$out\dex", "$out\classes.jar")
Run "$bt\aapt.exe" @('package', '-f', '-M', "$root\AndroidManifest.xml", '-I', $android, '-F', "$out\unsigned.apk")
Push-Location "$out\dex"
try { Run "$bt\aapt.exe" @('add', "$out\unsigned.apk", 'classes.dex') }
finally { Pop-Location }
Run "$bt\zipalign.exe" @('-f', '4', "$out\unsigned.apk", "$out\aligned.apk")
$key = Join-Path $out 'local-debug.keystore'
if (-not (Test-Path -LiteralPath $key)) {
    Run "$Java\bin\keytool.exe" @('-genkeypair', '-keystore', $key, '-storepass', 'android', '-keypass', 'android', '-alias', 'androiddebugkey', '-dname', 'CN=Local Pixel Debug', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000')
}
Run "$Java\bin\java.exe" @('-jar', "$bt\lib\apksigner.jar", 'sign', '--ks', $key, '--ks-pass', 'pass:android', '--out', "$out\Schermtimer.apk", "$out\aligned.apk")
Run "$Java\bin\java.exe" @('-jar', "$bt\lib\apksigner.jar", 'verify', '--verbose', "$out\Schermtimer.apk")
Write-Output "APK: $out\Schermtimer.apk"
