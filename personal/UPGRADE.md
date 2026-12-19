# Actualización de GV Deck en Windows

El instalador 1.5.0 trabaja con el usuario actual de Windows x64. Requiere Microsoft Edge WebView2.
Admite una instalación nueva o el paso desde la edición 1.4.0 en la ruta personal original. La
carpeta sigue llamándose v0.2 para mantener la ubicación del ejecutable y su regla de red.

## Antes de actualizar

1. Guardá las ediciones y comprobá que disponés de un respaldo reciente de tus perfiles y de la base
   de datos. El instalador conserva el programa anterior. Los datos, las claves y la vinculación se
   guardan aparte.
2. Cerrá GV Deck. Esperá a que terminen GVDeck.exe y GVDeckHost.exe.
3. Usá la copia local de confianza. En la carpeta que contiene el instalador, ejecutá en PowerShell
   lo siguiente y compará el valor con SHA256SUMS.txt.

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\GV-Deck-1.5.0-Windows-x64.exe
```

## Actualizar

Abrí el instalador y confirmá la actualización. La preparación usa una carpeta nueva en el mismo
volumen. El instalador comprueba la versión y los archivos esenciales antes de cambiar las carpetas.
Al terminar, abrí GV Deck desde el acceso habitual. Revisá las dos carpetas del perfil, la conexión
y las opciones en Ayuda. La programación de copias conserva su configuración previa.

Si ya existe una versión distinta, una preparación incompleta o una carpeta de recuperación que
podría perderse, el instalador se detiene. Conservá esas carpetas y revisá su contenido antes de
cualquier intervención. La instalación nueva crea accesos directos. La actualización mantiene los
que ya existían.

## Volver a 1.4.0

Guardá los cambios, cerrá GV Deck y abrí PowerShell en la carpeta del instalador. Ejecutá el
siguiente comando y confirmá que querés volver.

```powershell
& .\GV-Deck-1.5.0-Windows-x64.exe /RESTORE
```

La recuperación requiere la copia anterior creada al actualizar. Conserva 1.5.0 en otra carpeta. No
borra las preferencias de Android ni revierte cambios de formato en la base de datos. Si hiciste
cambios incompatibles, revisá el respaldo de datos antes de abrir una versión anterior. El APK 1.5
puede requerir el panel clásico al conectarse a un servidor anterior.

## Interrupciones

En **%LOCALAPPDATA%\GV Deck** las siguientes carpetas cumplen funciones distintas.

| Carpeta      | Contenido                                            |
| ------------ | ---------------------------------------------------- |
| v0.2         | Instalación activa                                   |
| previous-140 | Instalación original completa tras actualizar        |
| staging-150  | Archivos preparados si se interrumpió la instalación |
| reverted-150 | Versión 1.5 conservada tras volver a 1.4             |

Si falla el segundo cambio de nombre el instalador intenta restaurar la carpeta activa de inmediato.
Ante un corte de energía con v0.2 ausente y previous-140 presente, usá /RESTORE. Si queda una
carpeta incompleta, cerrá los programas y preservá todas las copias mientras revisás qué versión
contiene cada una. Evitá mezclar archivos de distintas versiones.

## Compilar y validar

Desde la raíz del repositorio, prepará una salida limpia siguiendo personal/HOST.md. La versión de
archivo de GVDeck.exe debe ser 1.5.0.0. El directorio de salida del instalador debe existir y estar
fuera de la carpeta de distribución. Usá rutas absolutas para $out y $setup. La marca Panel-080.ico
se conserva por compatibilidad con los accesos anteriores.

```powershell
Copy-Item -LiteralPath personal/desktop/gv.ico -Destination "$out\Panel-080.ico"
& "${env:ProgramFiles(x86)}\NSIS\makensis.exe" /V2 /INPUTCHARSET UTF8 "/DPAYLOAD=$out" "/DOUTPUT=$setup" personal/desktop/Installer.nsi
7z t "$setup"
node personal/validation/installer.ts
```

La prueba compila instaladores NSIS con ejecutables ficticios, rutas temporales y un mutex propio.
Verifica instalación nueva, detección de archivos ocupados, rechazo de una versión ya instalada,
actualización, recuperación explícita, fallo en mitad del intercambio y recuperación tras una
interrupción. Conserva las carpetas temporales para diagnóstico. El modo silencioso /S presupone
autorización para instalar o actualizar. /S /RESTORE recupera la copia anterior.

## Buscar actualizaciones desde Windows

Desde **Ayuda → Actualizaciones**, elegí **Buscar**. Si activás la consulta al abrir GV Deck, el
editor revisa la última release estable del repositorio privado al iniciarse. La opción está
desactivada de fábrica. Requiere GitHub CLI en la ubicación estándar de Program Files y una sesión
con permiso de lectura para EmmanuelOrtiz87/GV-Deck.

Solo las versiones superiores ofrecen actualizar Windows. Android admite la misma versión del editor
y las posteriores. Para cada equipo se solicita primero permiso para descargar y luego confirmación
para instalar. El cliente exige ambos archivos de la versión y verifica el tamaño y SHA-256 del
archivo elegido contra la API de GitHub. Esta comprobación no garantiza la identidad del autor si se
vulnera el repositorio. La descarga queda en %LOCALAPPDATA%\GVDeck\updates. Un archivo incompleto o
rechazado nunca debe ejecutarse.

En Windows, después de guardar y confirmar, el editor se cierra y el instalador interactivo espera a
que quede libre el programa mediante /WAIT. En Android, conectá solo el teléfono USB autorizado con
GV Deck instalado. Se usa la instalación de reemplazo de ADB. Android verifica la firma y rechaza el
retroceso de versión. Las credenciales de GitHub quedan en la PC.

Para validar la comprobación sin instalar nada, ejecutá desde la raíz del código:

```powershell
dotnet run --project personal/desktop/tests -- --check-release
```

La prueba consulta la última release, descarga el APK en un archivo temporal, comprueba su resumen y
descarta esa copia. Sin el argumento, usa únicamente datos sintéticos.
