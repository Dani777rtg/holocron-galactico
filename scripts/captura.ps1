<#
  Toma una captura de evidencia y la guarda en screenshots/<Nombre>.png
  Uso:
    powershell -ExecutionPolicy Bypass -File scripts/captura.ps1 -Nombre E5_03_busqueda_sky
    powershell -ExecutionPolicy Bypass -File scripts/captura.ps1 -Nombre E2_05_people17_404 -Modo pantalla
  Modos:
    emulador (por defecto) -> pantalla del teléfono vía adb
    pantalla               -> todo el escritorio de Windows
#>
param(
    [Parameter(Mandatory = $true)][string]$Nombre,
    [ValidateSet('emulador', 'pantalla')][string]$Modo = 'emulador'
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot -Parent
$carpeta = Join-Path $raiz 'screenshots'
New-Item -ItemType Directory -Force -Path $carpeta | Out-Null

$limpio = ($Nombre -replace '\.png$', '') -replace '[^A-Za-z0-9_\-]', '_'
$destino = Join-Path $carpeta "$limpio.png"

if ($Modo -eq 'emulador') {
    $adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
    if (-not $adb) {
        $adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
    }
    if (-not (Test-Path $adb)) {
        Write-Error "No encontré adb. Agrega platform-tools al PATH o instala el SDK de Android."
    }
    $dispositivos = & $adb devices | Select-String -Pattern "`tdevice$"
    if (-not $dispositivos) {
        Write-Error "No hay emulador/teléfono conectado. Abre el emulador y vuelve a intentar."
    }
    # Se captura en el dispositivo y se baja con pull (evita que PowerShell corrompa el PNG binario)
    & $adb shell screencap -p /sdcard/holocron_cap.png
    & $adb pull /sdcard/holocron_cap.png "$destino" | Out-Null
    & $adb shell rm /sdcard/holocron_cap.png
}
else {
    Add-Type -AssemblyName System.Windows.Forms, System.Drawing
    Add-Type @"
using System.Runtime.InteropServices;
public static class Dpi { [DllImport("user32.dll")] public static extern bool SetProcessDPIAware(); }
"@
    [Dpi]::SetProcessDPIAware() | Out-Null   # captura a resolución real aunque Windows tenga escalado
    $area = [System.Windows.Forms.SystemInformation]::VirtualScreen
    $bmp = New-Object System.Drawing.Bitmap $area.Width, $area.Height
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.CopyFromScreen($area.Left, $area.Top, 0, 0, $bmp.Size)
    $bmp.Save($destino, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $bmp.Dispose()
}

Write-Output "Captura guardada: screenshots/$limpio.png"
