# Compilación de GV Deck para Windows x64

El fork deriva de Macro Deck 3.1.2, revisión f2b90f7, bajo Apache 2.0. El editor WinForms usa WebView2. El servidor y el panel del teléfono se compilan desde la misma revisión. El paquete compila el editor Angular y conserva los recursos de dispositivos especiales y el entorno .NET de la instalación local 3.1.2. Estos recursos pueden mostrar la marca original. Conservá LICENSE, NOTICE y THIRD-PARTY-NOTICES. Uso personal. No se incluye el actualizador oficial.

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
~~~

## Operación


- Usar la carpeta del ejecutable como directorio de trabajo. El archivo vacío `.macro-deck-packaged` selecciona `%APPDATA%\GVDeck`. Para una prueba aislada, establecer `GVDECK_DATA_DIRECTORY` solo en el proceso hijo.
- El cliente escucha en `http://127.0.0.1:8293/`. HTTPS requiere certificado y configuración en el puerto 8294. Conservar el modo local hasta crear la cuenta desde el editor y probar las acciones.
- La red se configura en `%LOCALAPPDATA%\GVDeck\wifi.json`. El host solo admite la IP de teléfono configurada en la interfaz Wi-Fi seleccionada, con TLS en 8294. No reenvíes el puerto del editor.
- El puerto privado del editor se publica en `%TEMP%\gv-deck-host.port`. Nunca reenviar ese puerto. La configuración inicial exige el flujo autenticado de escritorio. El navegador puede acceder a `/admin/` con credenciales después del alta.
- No copiar claves ni la base de datos activa entre instalaciones. El almacén de credenciales distingue la identidad de GV Deck. Volver a vincular las integraciones que lo requieran.

## Wi-Fi personal

El archivo local contiene un objeto JSON con las claves `pc` y `phone`, ambas IPv4 privadas. La regla entrante de Windows **GV Deck 0.2 HTTPS phone** se limita al programa instalado, esas dos direcciones, perfil público, interfaz inalámbrica y TCP 8294. El control de acceso del propio host rechaza otras IP. El emparejamiento sigue siendo obligatorio.

Si cambia la dirección del teléfono, actualizá el archivo y la regla para el mismo teléfono y reiniciá GV Deck. Si cambia la de la PC, además verificá que el certificado incluya la nueva IP y recompilá el APK personal con el certificado público de esta instalación. Mantené la misma firma para conservar las preferencias. Si cambiás la ruta del ejecutable, actualizá también el programa autorizado por la regla. Usá USB mientras tanto.

Para volver a modo local, cerrá el editor, guardá el archivo de configuración con otro nombre y deshabilitá la regla. Al volver a abrir, ambos puertos solo escucharán en la PC. No cambies el perfil de red ni desactives el firewall.
