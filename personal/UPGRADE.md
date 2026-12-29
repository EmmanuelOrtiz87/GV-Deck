# Actualización de GV Deck en Windows

El instalador 2.7.1 trabaja con el usuario actual de Windows x64. Requiere Microsoft Edge WebView2.
Admite instalaciones nuevas y actualizaciones compatibles desde 1.6.0 hasta 2.7.0. Usá la ruta
original sin enlaces de directorio. La carpeta sigue llamándose v0.2 para mantener la ubicación del
ejecutable y su regla de red.

## Respaldo local

Guardá los cambios y salí desde **Ayuda → Salir de GV Deck**. Cuando terminen GVDeck.exe y
GVDeckHost.exe, copiá `%APPDATA%\GVDeck` y `%LOCALAPPDATA%\GVDeck` a carpetas separadas con acceso
restringido. Contienen datos privados y claves. Conservá la base y las claves de la misma copia.
Verificá los archivos antes de actualizar. El directorio `%LOCALAPPDATA%\GV Deck\v0.2`, con un
espacio en el nombre, contiene el programa.

## Verificar el instalador

El instalador de Windows 2.7.1 no tiene firma Authenticode. Usá el archivo de origen conocido. En la
carpeta del instalador, ejecutá este comando en PowerShell y compará el resultado con SHA256SUMS.txt
antes de abrirlo.

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\GV-Deck-2.7.1-Windows-x64.exe
```

La versión 2.7.1 admite actualizar 2.7.0, incluida la revisión de audio. Si ya tenés 2.7.1, el
instalador evita repetir la instalación.

## Actualizar

Abrí el instalador y confirmá la actualización. La preparación usa una carpeta nueva en el mismo
volumen. El instalador comprueba la versión y los archivos esenciales antes de cambiar las carpetas.
Al terminar, abrí GV Deck desde el acceso habitual. Revisá todas las carpetas del perfil, la
conexión y las opciones en Ayuda. La programación de copias conserva su configuración previa.

Si ya existe una versión distinta, una preparación incompleta o una carpeta de recuperación que
podría perderse, el instalador se detiene. Conservá esas carpetas y revisá su contenido antes de
cualquier intervención. La instalación nueva crea accesos directos. La actualización mantiene los
que ya existían.

## Comprobar la actualización

Verificá la versión de GVDeck.exe en Propiedades → Detalles. Conservá la instalación de cada usuario
en su propia cuenta. Si cambiás de cuenta, salí de GV Deck antes de iniciar otra instancia.

Con el teléfono en el mismo Wi-Fi y sin cable, comprobá los botones y abrí una carpeta. En **Vivo**,
verificá que cambien CPU y memoria. Minimizá la app y volvé a Home. Si no se reconecta, tocá
**Buscar** y revisá **Vincular teléfono → Firewall** en Windows. La instalación por usuario y la
autorización de una regla de firewall son operaciones distintas. Si rechazás el aviso de
administrador, la regla no se agrega.

## Volver a la versión anterior

Guardá los cambios, cerrá GV Deck y abrí PowerShell en la carpeta del instalador. Ejecutá el
siguiente comando y confirmá que querés volver.

```powershell
& .\GV-Deck-2.7.1-Windows-x64.exe /RESTORE
```

La recuperación requiere la copia anterior creada al actualizar. Conserva 2.7.1 en otra carpeta. No
borra las preferencias de Android ni revierte cambios de formato en la base de datos. Si hiciste
cambios incompatibles, revisá el respaldo de datos antes de abrir una versión anterior.

## Interrupciones

En **%LOCALAPPDATA%\GV Deck** las siguientes carpetas cumplen funciones distintas.

| Carpeta             | Contenido                                            |
| ------------------- | ---------------------------------------------------- |
| v0.2                | Instalación activa                                   |
| previous-before-271 | Instalación original completa tras actualizar        |
| staging-271         | Archivos preparados si se interrumpió la instalación |
| reverted-271        | Versión 2.7.1 guardada tras restaurar la anterior    |

Si falla el segundo cambio de nombre el instalador intenta restaurar la carpeta activa de inmediato.
Ante un corte de energía con v0.2 ausente y previous-before-271 presente, usá /RESTORE. Si queda una
carpeta incompleta, cerrá los programas y preservá todas las copias mientras revisás qué versión
contiene cada una. Evitá mezclar archivos de distintas versiones.

## Compilar y validar

Desde la raíz del repositorio, con DOTNET_ROOT configurado y NSIS instalado, elegí un directorio de
salida nuevo. Consultá personal/HOST.md para preparar el entorno.

```powershell
node personal/desktop/package.ts ../gvdeck-271 --verify
node personal/validation/installer.ts
```

La prueba compila instaladores NSIS con ejecutables ficticios, rutas temporales y un mutex propio.
Verifica instalación nueva, detección de archivos ocupados, rechazo de una versión ya instalada,
actualización, recuperación explícita, fallo en mitad del intercambio y recuperación tras una
interrupción. Conserva las carpetas temporales para diagnóstico. El modo silencioso /S presupone
autorización para instalar o actualizar. /S /RESTORE recupera la copia anterior.

## Retirar GV Deck de Windows

1. Guardá una copia privada de tus datos como se indica en **Respaldo local**. Si querés volver a la
   versión anterior, usá **Volver a la versión anterior** en lugar de retirar el programa.
2. Salí desde **Ayuda → Salir de GV Deck**. Comprobá que terminaron GVDeck y GVDeckHost.
3. Quitá los accesos directos de GV Deck del escritorio y del menú Inicio. En la instalación
   habitual, mové únicamente la carpeta del programa %LOCALAPPDATA%\GV Deck\v0.2 a la Papelera.
   Conservá las carpetas de recuperación y las dos carpetas de datos GVDeck sin espacio.
4. Si autorizaste una regla de firewall, revisá en Firewall de Windows las reglas de entrada. Retirá
   únicamente la regla creada para el ejecutable de esa instalación si ya no se usa. Ante dudas,
   consultá al administrador. No cambies reglas compartidas ni de otras aplicaciones.

## Buscar actualizaciones desde Windows

Desde **Ayuda → Actualizaciones**, elegí **Buscar**. Si activás la consulta al abrir GV Deck, el
editor revisa la última release estable del repositorio público al iniciarse. La opción está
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
