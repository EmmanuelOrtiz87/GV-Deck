# Compilación de GV Deck para Windows x64

El editor WinForms usa WebView2. El servidor y el panel del teléfono se compilan desde la misma
revisión. El paquete incorpora los entornos de .NET y ASP.NET Core desde el SDK x64. Conservá
LICENSE, NOTICE y THIRD-PARTY-NOTICES. La compilación para Windows y Android no incluye la imagen
opcional de Car Thing ni un actualizador externo.

## Compilar

Desde una copia nueva con .NET SDK 10.0.405 x64, Node 24, Git y NSIS 3 en Windows, definí
DOTNET_ROOT para el SDK. Usá PowerShell 7. La carpeta de destino debe ser nueva. Los comandos
generan el instalador de usuario y prueban la extracción completa en un directorio aislado. Los
recursos se compilan desde la misma revisión.

```powershell
$ErrorActionPreference="Stop"
$PSNativeCommandUseErrorActionPreference=$true
Push-Location ui
try {
  npm ci --ignore-scripts --no-audit --no-fund
  npm run build:web-client
  npm run build:desktop
} finally { Pop-Location }
node personal/validation/installer.ts
node personal/desktop/package.ts (Join-Path $env:TEMP ("gv-build-"+[guid]::NewGuid())) --verify
```

Para ensayar también la actualización, agregá `--upgrade-from RUTA` después de `--verify`. Usá la
carpeta `isolated/test/v0.2` de un paquete anterior de laboratorio. La prueba copia ese árbol a un
directorio nuevo, compara todos los archivos con la instalación limpia y comprueba que `/RESTORE`
recupera el contenido original. Nunca uses la instalación personal como origen.

El equipo de destino requiere Windows x64 y WebView2. USB necesita Android Platform Tools con
ANDROID_HOME apuntando al directorio que contiene platform-tools. El instalador admite una
instalación limpia o una actualización desde las versiones enumeradas en el asistente, incluida
2.5.0. Rechaza una ruta v0.2 que sea una unión. No lo ejecutes sobre una instalación de desarrollo
con ese enlace.

Para repetir la prueba de arrastre en Windows, ejecutá
`dotnet run --project personal/validation/drop` desde el repositorio completo. WebView2 simula el
arrastre de dos ejecutables de Windows, con y sin icono, y verifica la vista previa, la cancelación
y la confirmación sin abrir los programas.

Para generar una vista previa sin conexión de los gráficos de 2.7, ejecutá
`node personal/validation/telemetry-preview.ts ejemplo.html`. Usá un destino nuevo. La página usa el
gráfico del mezclador con datos simulados y bloquea conexiones de red.

## Operación

- Usar la carpeta del ejecutable como directorio de trabajo. El archivo vacío `.macro-deck-packaged`
  selecciona `%APPDATA%\GVDeck`. Para una prueba aislada, establecer `GVDECK_DATA_DIRECTORY` solo en
  el proceso hijo.
- No copies claves ni la base de datos activa entre instalaciones.

## Red en 2.0

El modo Wi-Fi se activa con `%LOCALAPPDATA%\GVDeck\wifi-auto.enabled` y se aplica al reiniciar GV
Deck. Permití TCP 8294 entrante solo al ejecutable GVDeckHost.exe por interfaz inalámbrica desde la
subred local. Si cambia la ruta del ejecutable, actualizá la regla. Para usar solo USB, desactivá
Wi-Fi en GV Deck y reinicialo. Nunca reenvíes el puerto privado del editor.

Android busca `_gvdeck._tcp` y verifica la huella del certificado de la PC antes de usar la sesión.
Un cambio de dirección no requiere volver a compilar. USB usa `adb reverse tcp:8294 tcp:8294`. El
servicio web de 8293 queda en loopback.
