# G15 Apex — Launcher desde Windows (PowerShell) vía ADB
param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$ScriptArgs
)

$ErrorActionPreference = "Stop"

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    Write-Error "adb no está en PATH. Instala Android Platform Tools."
    exit 1
}

$LocalSh = Join-Path $PSScriptRoot "g15_apex.sh"
$RemoteSh = "/data/local/tmp/g15_apex.sh"

Write-Host "[g15-apex] Esperando dispositivo ADB..."
adb wait-for-device

$Device = (adb shell getprop ro.product.device).Trim()
$Model  = (adb shell getprop ro.product.model).Trim()
Write-Host "[g15-apex] Conectado: $Model ($Device)"

if ($Device -notin @("lamu", "lamul", "lamulg")) {
    Write-Warning "Este dispositivo no reporta codename lamu (Moto G15). Continúa bajo tu responsabilidad."
}

adb push $LocalSh $RemoteSh | Out-Null
adb shell chmod 755 $RemoteSh

if (-not $ScriptArgs -or $ScriptArgs.Count -eq 0) {
    adb shell sh $RemoteSh --diag
} else {
    $Joined = ($ScriptArgs | ForEach-Object { $_ }) -join " "
    adb shell "sh $RemoteSh $Joined"
}
