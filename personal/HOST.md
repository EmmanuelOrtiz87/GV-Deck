# Compilación de GV Deck para Windows x64

El fork deriva de Macro Deck 3.1.2, revisión f2b90f7, bajo Apache 2.0. El editor WinForms usa WebView2. El servidor y el panel del teléfono se compilan desde la misma revisión. El paquete conserva el editor web, los recursos de dispositivos especiales y el entorno .NET de la instalación local 3.1.2. Estos recursos pueden mostrar la marca original. Conservá LICENSE, NOTICE y THIRD-PARTY-NOTICES. Uso personal. No se incluye el actualizador oficial.

## Compilar

Desde la raíz del repositorio privado, con .NET SDK 10.0.405, Node 24, Git, WebView2 y Macro Deck 3.1.2 instalado, usá una carpeta de salida nueva. Los comandos requieren PowerShell 7. La cuenta y el perfil están fuera de la carpeta de salida.

~~~powershell
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
$base=Join-Path $env:LOCALAPPDATA 'Macro Deck'
if ((Get-Item "$base/MacroDeck.exe").VersionInfo.ProductVersion -ne '3.1.2') { throw 'Revisá la compatibilidad de los recursos.' }
$out=Join-Path $env:LOCALAPPDATA ('GV Deck/build-' + [guid]::NewGuid())
Push-Location ui
try {
  npm ci --ignore-scripts --no-audit --no-fund
  npm run build:web-client
  npm run test:web-client
} finally { Pop-Location }
dotnet publish host/src/MacroDeckHost -c Release -r win-x64 -p:BuildChannel=Production -p:Version=3.1.2 -o "$out/host" -m:3
dotnet publish personal/desktop -c Release -r win-x64 --self-contained -o $out
Rename-Item -LiteralPath "$out/host/MacroDeckHost.exe" -NewName GVDeckHost.exe
foreach ($item in 'runtime','LICENSE','NOTICE','THIRD-PARTY-NOTICES') {
  Copy-Item -LiteralPath "$base/host/$item" "$out/host" -Recurse
}
Copy-Item ui/web-client/dist "$out/host/wwwroot" -Recurse
Copy-Item "$base/host/wwwroot/admin","$base/host/wwwroot/targets" "$out/host/wwwroot" -Recurse
New-Item -ItemType File "$out/host/.macro-deck-packaged"
Get-Item "$out/GVDeck.exe"
~~~

## Operación


- Usar la carpeta del ejecutable como directorio de trabajo. El archivo vacío `.macro-deck-packaged` selecciona `%APPDATA%\GVDeck`. Para una prueba aislada, establecer `GVDECK_DATA_DIRECTORY` solo en el proceso hijo.
- El cliente escucha en `http://127.0.0.1:8293/`. HTTPS requiere certificado y configuración en el puerto 8294. Conservar el modo local hasta crear la cuenta desde el editor y probar las acciones.
- Solo si se necesita red local, `GVDECK_LAN=1` habilita las interfaces de red al iniciar. Preferir HTTPS en red. El descubrimiento y las conexiones automáticas USB se desactivan por defecto en un perfil nuevo. Las preferencias importadas pueden cambiar los valores.
- El puerto privado del editor se publica en `%TEMP%\gv-deck-host.port`. Nunca reenviar ese puerto. La configuración inicial exige el flujo autenticado de escritorio. El navegador puede acceder a `/admin/` con credenciales después del alta.
- No copiar claves ni la base de datos activa entre instalaciones. El almacén de credenciales distingue la identidad de GV Deck. Volver a vincular las integraciones que lo requieran.
