# Actualización de GV Deck en Windows

El instalador 1.0.0 trabaja con el usuario actual de Windows x64. Requiere Microsoft Edge WebView2. Admite una instalación nueva o el paso desde la edición 0.9.0 en la ruta personal original. La carpeta sigue llamándose v0.2 para mantener la ubicación del ejecutable y su regla de red.

## Antes de actualizar

1. Guardá las ediciones y comprobá que disponés de un respaldo reciente de tus perfiles y de la base de datos. El instalador conserva el programa anterior. Los datos, las claves y la vinculación se guardan aparte.
2. Cerrá GV Deck. Esperá a que terminen GVDeck.exe y GVDeckHost.exe.
3. Usá la copia local de confianza. En la carpeta que contiene el instalador, ejecutá en PowerShell lo siguiente y compará el valor con SHA256SUMS.txt.

~~~powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\GV-Deck-1.0.0-Windows-x64.exe
~~~

## Actualizar

Abrí el instalador y confirmá la actualización. La preparación usa una carpeta nueva en el mismo volumen. El instalador comprueba la versión y los archivos esenciales antes de cambiar las carpetas. Al terminar, abrí GV Deck desde el acceso habitual. Revisá las dos carpetas del perfil, la conexión y las opciones en Ayuda. La programación de copias conserva su configuración previa.

Si ya existe una versión distinta, una preparación incompleta o una carpeta de recuperación que podría perderse, el instalador se detiene. Conservá esas carpetas y revisá su contenido antes de cualquier intervención. La instalación nueva crea accesos directos. La actualización mantiene los que ya existían.

## Volver a 0.9.0

Guardá los cambios, cerrá GV Deck y abrí PowerShell en la carpeta del instalador. Ejecutá el siguiente comando y confirmá que querés volver.

~~~powershell
& .\GV-Deck-1.0.0-Windows-x64.exe /RESTORE
~~~

La recuperación requiere la copia anterior creada al actualizar. Conserva 1.0.0 en otra carpeta. No borra las preferencias de Android ni revierte cambios de formato en la base de datos. Si hiciste cambios incompatibles, revisá el respaldo de datos antes de abrir una versión anterior. El APK 1.0 puede requerir el panel clásico al conectarse a un servidor anterior.

## Interrupciones

En **%LOCALAPPDATA%\GV Deck** las siguientes carpetas cumplen funciones distintas.

| Carpeta | Contenido |
| --- | --- |
| v0.2 | Instalación activa |
| previous-090 | Instalación original completa tras actualizar |
| staging-100 | Archivos preparados si se interrumpió la instalación |
| reverted-100 | Versión 1.0 conservada tras volver a 0.9 |

Si falla el segundo cambio de nombre el instalador intenta restaurar la carpeta activa de inmediato. Ante un corte de energía con v0.2 ausente y previous-090 presente, usá /RESTORE. Si queda una carpeta incompleta, cerrá los programas y preservá todas las copias mientras revisás qué versión contiene cada una. Evitá mezclar archivos de distintas versiones.

## Compilar y validar

Desde la raíz del repositorio, prepará una salida limpia siguiendo personal/HOST.md. La versión de archivo de GVDeck.exe debe ser 1.0.0.0. El directorio de salida del instalador debe existir y estar fuera de la carpeta de distribución. Usá rutas absolutas para $out y $setup. La marca Panel-080.ico se conserva por compatibilidad con los accesos anteriores.

~~~powershell
Copy-Item -LiteralPath personal/desktop/gv.ico -Destination "$out\Panel-080.ico"
& "${env:ProgramFiles(x86)}\NSIS\makensis.exe" /V2 /INPUTCHARSET UTF8 "/DPAYLOAD=$out" "/DOUTPUT=$setup" personal/desktop/Installer.nsi
7z t "$setup"
node personal/validation/installer.ts
~~~

La prueba compila instaladores NSIS con ejecutables ficticios, rutas temporales y un mutex propio. Verifica instalación nueva, detección de archivos ocupados, rechazo de una versión ya instalada, actualización, recuperación explícita, fallo en mitad del intercambio y recuperación tras una interrupción. Conserva las carpetas temporales para diagnóstico. El modo silencioso /S presupone autorización para instalar o actualizar. /S /RESTORE recupera la copia anterior.
