# Compilación de GV Deck para Windows x64

El fork deriva de Macro Deck 3.1.2, revisión f2b90f7, bajo Apache 2.0. El editor WinForms usa
WebView2. El servidor y el panel del teléfono se compilan desde la misma revisión. El paquete
compila el editor Angular y conserva los recursos de dispositivos especiales y el entorno .NET de
una distribución previa de GV Deck compatible con la base 3.1.2. Estos recursos pueden mostrar la
marca original. Conservá LICENSE, NOTICE y THIRD-PARTY-NOTICES. Uso personal. No se incluye el
actualizador oficial.

## Compilar

Desde la raíz del repositorio privado, con .NET SDK 10.0.405, Node 24, Git, WebView2 y los recursos
de GV Deck ya instalados, usá una carpeta de salida nueva. Los comandos requieren PowerShell 7. La
cuenta y el perfil están fuera de la carpeta de salida.

```powershell
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
$base=Join-Path $env:LOCALAPPDATA 'GV Deck/v1.9'
if (!(Test-Path "$base/host/runtime")) { throw 'Falta el runtime de GV Deck.' }
$out=Join-Path $env:LOCALAPPDATA ('GV Deck/build-' + [guid]::NewGuid())
Push-Location ui
try {
  npm ci --ignore-scripts --no-audit --no-fund
  npm run build:web-client
  npm run build:desktop
  npm run test:web-client
} finally { Pop-Location }
dotnet publish host/src/MacroDeckHost -c Release -r win-x64 -p:BuildChannel=Production -p:Version=3.1.2 -o "$out/host" -m:3
dotnet publish personal/desktop -c Release -r win-x64 --self-contained -o $out
Rename-Item -LiteralPath "$out/host/MacroDeckHost.exe" -NewName GVDeckHost.exe
foreach ($item in 'runtime','LICENSE','NOTICE','THIRD-PARTY-NOTICES') {
  Copy-Item -LiteralPath "$base/host/$item" "$out/host" -Recurse
}
Copy-Item ui/web-client/dist "$out/host/wwwroot" -Recurse
Copy-Item ui/angular/dist/desktop-ui/browser "$out/host/wwwroot/admin" -Recurse
Copy-Item ui/angular/dist/desktop-ui/3rdpartylicenses.txt "$out/host/wwwroot/admin"
Copy-Item personal/docs "$out/docs" -Recurse
Copy-Item "$base/host/wwwroot/targets" "$out/host/wwwroot" -Recurse
New-Item -ItemType File "$out/host/.macro-deck-packaged"
Get-Item "$out/GVDeck.exe"
```

## Operación

- Usar la carpeta del ejecutable como directorio de trabajo. El archivo vacío `.macro-deck-packaged`
  selecciona `%APPDATA%\GVDeck`. Para una prueba aislada, establecer `GVDECK_DATA_DIRECTORY` solo en
  el proceso hijo.
- No copies claves ni la base de datos activa entre instalaciones.

## Red en 1.9

El modo Wi-Fi se activa con `%LOCALAPPDATA%\GVDeck\wifi-auto.enabled` y se aplica al reiniciar GV
Deck. Permití TCP 8294 entrante solo al ejecutable GVDeckHost.exe por interfaz inalámbrica desde la
subred local. Si cambia la ruta del ejecutable, actualizá la regla. Para usar solo USB, desactivá
Wi-Fi en GV Deck y reinicialo. Nunca reenvíes el puerto privado del editor.

Android busca `_gvdeck._tcp` y verifica la huella del certificado de la PC antes de usar la sesión.
Un cambio de dirección no requiere volver a compilar. USB usa `adb reverse tcp:8294 tcp:8294`. El
servicio web de 8293 queda en loopback.
