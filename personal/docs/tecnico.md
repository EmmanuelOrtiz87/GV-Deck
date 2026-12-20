# GV Deck 2.1 · Referencia técnica

El Estudio intercambia diseños en la sesión vinculada mediante `/api/gv-studio`. La recepción
automática es opcional. La captura se comparte manualmente. Las autorizaciones de **Un toque**
permanecen en el teléfono. Consultá la
[guía de sincronización](../../README.md#compartir-el-diseño-con-la-pc).

GVD2 admite una dirección LAN privada canónica en HTTPS 8294. GVUSB acepta únicamente 127.0.0.1 en
HTTPS 8294. Ambos llevan un código temporal y la huella de la PC. Un QR de Wi-Fi con la dirección
del túnel se rechaza.

El catálogo de botones admite el campo opcional window (minimize, maximize o close). Estas acciones
usan WM_SYSCOMMAND y excluyen el escritorio y la barra de tareas. El destino se resuelve al
ejecutar. Cerrar requiere confirmar el título. Las otras dos acciones admiten autorización por
tecla.

La edición local devuelve 503 en los clientes HTTP de Connect, avatar, licencias de Companion,
anuncios y descarga de Companion. Se mantienen los identificadores de integración, formatos y
licencias originales. Store y los paquetes de GV Deck usan canales separados. El bloqueo de esos
seis clientes no equivale a un firewall para extensiones de terceros.

El modo Wi-Fi se activa con `%LOCALAPPDATA%\GVDeck\wifi-auto.enabled` y se aplica al reiniciar GV
Deck. Permití TCP 8294 entrante solo al ejecutable GVDeckHost.exe por interfaz inalámbrica desde la
subred local. Si cambia la ruta del ejecutable, actualizá la regla. Para usar solo USB, desactivá
Wi-Fi en GV Deck y reinicialo. Nunca reenvíes el puerto privado del editor.

Android busca `_gvdeck._tcp` y verifica la huella del certificado de la PC antes de usar la sesión.
Un cambio de dirección no requiere volver a compilar. USB usa `adb reverse tcp:8294 tcp:8294`. El
servicio web de 8293 queda en loopback.

## Historial hasta 1.8

## Versión 1.6

El QR GVD2 incluye el origen HTTPS privado, vencimiento, código de un solo uso y huella SHA-256 del
certificado DER. El cliente nativo comprueba el certificado y el nombre del servidor. Guarda la
sesión en preferencias privadas de Android separadas de WebView. Para validar el flujo con un
servidor aislado, ejecutá `node personal/validation/qr-lab.ts` desde el repositorio.

## Versión 1.3

Las reglas focusApps de boardStyles asocian nombres de proceso normalizados con tema, columnas y
movimiento. Se usa una consulta compartida con los indicadores. El widget recibe CPU y RAM de
lecturas existentes sin servicio adicional y conserva solo la preferencia de visibilidad.

Compilá el host y los clientes desde la misma revisión. Comprobá /api/system/build-info con
personal/validation/installed.ts --usb después de actualizar.

## Versión 1.2

Si hay indicadores visibles, el tablero consulta el servidor por HTTPS con cinco segundos entre
lecturas correctas y diez tras un error. Descarta lecturas vencidas y cancela la actualización al
salir. Las teclas mantienen sus acciones originales. Las preferencias boardStyles guardan el
indicador y la plantilla anterior por separado del perfil de Windows.

El actualizador verifica que los archivos estén completos en GitHub, con identificadores y resúmenes
diferentes. SHA-256 comprueba integridad frente a los metadatos de la release. El instalador de
Windows carece de firma Authenticode. Para firmarlo se necesita un certificado de firma de código
confiable y un servicio de sellado de tiempo. La clave privada debe quedar fuera del repositorio.

## Versión 1.1

Vivo consulta POST /api/gv-live mientras está visible. El widget puede consultar en segundo plano si
se habilita. El servidor exige HTTPS, un token de dispositivo y el host desbloqueado. Cada lectura
devuelve indicadores de la PC y el diseño opcional.

En Windows, el actualizador consulta la última versión estable privada por GitHub CLI y comprueba el
tamaño y SHA-256 del instalador. La consulta al inicio requiere activación. No se guardan
credenciales de GitHub en GV Deck. En Android, los estilos y el orden quedan en el teléfono. NFC
experimental guarda solo el momento del último evento compatible con etiqueta.

## Versión 1.0

BoardTransport usa HTTPS en el origen Wi-Fi de la compilación y la sesión de Clásico. POST
/api/gv-board exige un dispositivo autenticado. El flujo NDJSON incluye la carpeta, el cliente y
hasta 256 botones con identificador, posición y SHA-256. Se reconecta al interrumpirse. Las
pulsaciones se envían una sola vez a /api/actions/widget con el resumen de la acción. El servidor
comprueba su vigencia. La actualización de Windows conserva 0.9 para recuperación. Consultá
[Actualización](../UPGRADE.md).

## Cambios de 0.9

NativeBoard presenta la cuadrícula Android con vistas Java. El cliente WebView mantiene
autenticación y transporte HTTPS. El canal gv-board-v1 recibe el catálogo de botones y la carpeta
actual. El cambio de ubicación invalida el canal anterior. No se reintentan pulsaciones. Los iconos
del perfil personal se incorporan al APK al compilar. Los estilos se guardan por identificador.
SmallWidget valida los accesos y guarda su selección por instancia.

La barra de Windows usa el recurso oficial de GV Agenda. El editor accede a /api/gv-phone/history
exclusivamente mediante el secreto de escritorio y la conexión local de confianza. El servidor
conserva en memoria hasta 50 resultados de acciones, sin parámetros ni rutas. Al cerrarlo se
descartan. Las copias se programan con /api/backups/settings y el servicio
BackupScheduleBackgroundService. Incluí contexto.md junto a las demás guías.

## Cambios de 0.8

El editor Angular gobierna los modos de color y comunica el tema resuelto a WinForms por WebView2.
Solo se admiten dos mensajes de tema del documento local de administración. Estudio conserva el
modelo de carpetas y las coordenadas. Pulso aplica superficies a teclas sin relleno propio y sin
fondo personalizado en la carpeta. El tablero sigue usando WebView. La portada y los widgets Android
son nativos.

GET y POST /api/gv-volume requieren la política ClientAccess. La entrada level es un entero de 0
a 100. Se usa IVolumeService sobre AudioTarget.DefaultOutput, se consulta el resultado y se rechaza
el acceso si el host está bloqueado. La salida ausente devuelve 503. El control no reintenta una
escritura.

## Cambios de 0.7.2

WidgetPress es una actividad privada con un indicador temporal. Cada PendingIntent inmutable
selecciona una posición. El APK personal incorpora SHA-256 del campo data de cada botón validado
contra su destino y argumentos. Se verifica la asignación al mostrar el widget y antes de enviar por
el canal gv-widget-v1. El cliente comprueba perfil, sesión y bloqueo. POST /api/actions/widget exige
acceso de cliente, compara la huella y despacha una copia de los datos comprobados. La huella
detecta cambios, no sustituye a la autenticación. Se permite una recarga antes del envío y ninguna
repetición posterior. Android renueva las vistas al reemplazar el paquete o abrir la actividad
principal. Los enlaces públicos conservan QuickActions.

## Cambios de 0.7.1

El widget 2 × 3 usa seis PendingIntent inmutables y una posición por URI. El build personal resuelve
la selección desde un único perfil local, valida los destinos de las macros e incorpora referencias
e íconos al APK privado. No incluye los comandos ni los argumentos. Si falta una acción o hay
ambigüedad queda la asignación manual. Las asignaciones guardadas prevalecen al actualizar.

## Cambios de 0.7

- Windows genera el QR temporal en memoria con QRCoder 1.9.0. Android lee la luminancia local con
  ZXing 3.5.4. Solo acepta el origen HTTPS incorporado al APK y códigos vigentes de seis dígitos. El
  formulario existente procesa la autorización. No guardar imágenes del QR ni registrar el
  contenido.
- El compilador D8 8.2 del SDK 34 falla sobre clases de ZXing. El build descarga D8 8.9.35 y ZXing
  con SHA-256 fijado. La cámara usa una API heredada de Android. El paquete personal incorpora la
  MAC del adaptador local. WakePacket envía 102 bytes por UDP 9 a la dirección de difusión de la
  subred local.
- QuickActions pide hasta 256 botones y scripts por un WebMessagePort asociado al HTTPS configurado.
  Los enlaces externos solo seleccionan posición. La aplicación pide confirmación local y el cliente
  revalida identificador y etiqueta, no el contenido interno de la macro. Los scripts sin entradas
  usan POST /api/companion/scripts/{id}/run. Los botones usan POST /api/actions/execute con
  onShortPress. Ambos usan la sesión existente y respetan el bloqueo del host.
- Los efectos se crean con pointerdown pasivo y CSS sin capturar el puntero. El selector y la
  vibración guardan sus preferencias por origen.

## Componentes y límites

El fork personal parte de Macro Deck 3.1.2 (f2b90f7). El editor de Windows usa WinForms, WebView2 y
la interfaz Angular compilada desde este repositorio. El ejecutable GVDeck.exe administra el ciclo
de vida de GVDeckHost.exe. La interfaz de Android combina una actividad Java con un WebView para el
panel. El cliente y el servidor deben compilarse desde el mismo commit. La versión 3.1.2 que aparece
en el editor identifica el motor.

| Canal                   | Uso                     | Límite                                                                                                                                                                       |
| ----------------------- | ----------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Loopback aleatorio      | Editor y administración | Puerto privado, secreto nuevo por arranque y verificación HMAC antes de abrir sesión. Nunca redirigirlo.                                                                     |
| HTTP 127.0.0.1 TCP 8293 | Panel por USB           | Redirección ADB de un solo puerto, autorización de la PC y sesión propia.                                                                                                    |
| HTTPS TCP 8294          | Panel por Wi-Fi         | IP fija de la interfaz inalámbrica y del teléfono. Regla de Windows limitada al ejecutable y al par de IP. CA pública de la instalación incorporada al APK para ese destino. |

No publicar el APK personal, la configuración de red ni las carpetas de datos. El cambio de IP
requiere revisar la regla y el archivo local. Si cambia la PC, revisar también el certificado y
reconstruir el APK. La reserva DHCP de ambas IP en el router evita cambios imprevistos.

## Control del teléfono

1. En Android, la preferencia remote está apagada al instalar. Solo abre un WebMessagePort al cargar
   la página inicial del origen HTTPS configurado. El canal se cierra al navegar y al destruir el
   panel.
2. PhoneLink.java informa batería, carga, orientación y brillo explícito de la ventana cada 30
   segundos en primer plano. El brillo automático se representa sin valor. El cliente autenticado
   envía ReportCompanionState por el WebSocket existente. El servidor obtiene el identificador de
   dispositivo de la sesión.
3. El botón Pantalla consulta GET /api/gv-phone en el puerto privado. GvPhoneController exige
   transporte local y el secreto en la cabecera. La etiqueta de modelo GV Deck solo filtra
   resultados. Con cero o varios candidatos no se habilita la operación.
4. POST /api/gv-phone/{id}/{action} valida el destino y la lista cerrada de comandos. Las opciones
   son brillo 25, 50, 75 o 100, giro automático, vertical u horizontal y vibración. HTTP 202 indica
   envío. Para confirmar el efecto, revisá el teléfono y volvé a consultar Pantalla. La última
   lectura puede quedar congelada si la ventana pierde foco.
5. El panel valida y traduce el evento a un mensaje acotado. Android comprueba el foco y restringe
   la vibración a un pulso de 60 ms por segundo. Al volver a ajustes se recupera el brillo local y
   se libera la orientación. No se conceden permisos de escritura global, captura de pantalla ni
   ejecución de scripts.

## Instalación y recuperación

- [Compilación de Windows](../HOST.md) y [Android](../android/README.md). La carpeta de instalación
  de Windows conserva el nombre v0.2 para mantener válida la ruta autorizada por el firewall.
  Consultá la versión en las propiedades del ejecutable.
- El perfil, la base SQLite y las claves están en %APPDATA%\GVDeck. La configuración Wi-Fi y los
  datos de WebView2 están en %LOCALAPPDATA%\GVDeck. Las instantáneas privadas están en
  %LOCALAPPDATA%\GVDeckSnapshots. No mezcles bases y claves de otros equipos.
- Para volver a 0.2, cerrá el editor, verificá que terminó GVDeckHost y respaldá los datos actuales.
  Conservá la carpeta instalada con otro nombre y restaurá la copia backup-02 como v0.2 en
  %LOCALAPPDATA%\GV Deck. No sobrescribas los datos del perfil. Android exige la misma firma y un
  código de versión igual o superior para actualizar conservando datos.
- Ante una falla, revisá primero la barra del editor, el estado de red y los registros locales en
  %APPDATA%\GVDeck\logs. No compartas registros sin revisar su contenido.

## Verificación reproducible

Desde la raíz, con Node 24 y .NET 10, ejecutá en PowerShell los pasos siguientes. El modo verify
presupone que todavía se quiere comparar contra el perfil original. Las ediciones intencionales
pueden generar diferencias.

```powershell
node --test personal/migrate.test.ts
node personal/migrate.ts verify
node personal/android/build.ts
npm --prefix ui run test:web-client
$env:GVDECK_VALIDATE_LOCAL='1'
dotnet test host/tests/MacroDeckHost.Tests.UnitTests -c Release -p:BuildChannel=Production -p:Version=3.1.2 --filter FullyQualifiedName~GvDeckProfileTests
```

Las [pruebas del perfil](../validation/README.md) sustituyen los servicios del sistema operativo.
Para probar la conexión, abrí ambas carpetas sin tocar botones y comprobá el estado en Windows.
Repetí con USB y Wi-Fi. Verificá que Pantalla solo permita enviar órdenes al habilitar los controles
en Android. No pruebes atajos globales sobre una sesión de trabajo activa.

## Comprobación de la instalación 0.3

Con GV Deck abierto, ejecutá `node personal/validation/installed.ts` desde la raíz. Agregá `--usb`
para comparar la versión instalada en el teléfono por ADB. La prueba compara la revisión servida y
la instalada, verifica que la consulta anónima de pantalla no entregue datos y compara las tres
guías. No envía comandos al teléfono ni pulsa botones.

En Android 17 se verificaron las dos sesiones, la navegación 15 + 7, la lectura de batería, el
cambio de brillo al 50 %, el giro vertical y la recuperación de giro automático. Android registró
una solicitud de vibración. Tras volver a ajustes se recuperó el brillo del sistema y se desactivó
el permiso opcional. En la primera apertura tras actualizar, si Pantalla no detecta el teléfono,
volvé a ajustes y abrí Wi-Fi otra vez para cargar el cliente actualizado.

La compilación Angular emitió avisos de tamaño del paquete inicial y tres hojas de estilo, además de
una importación sin uso. La compilación Java señala uso de API obsoletas. Las advertencias no
impidieron instalar ni probar esta versión.

## 0.4 · Recuperación y gestos

La instalación conserva la ruta autorizada por el firewall. En esta PC, backup-03-delta contiene los
binarios reemplazados, la documentación y los dos archivos de arranque del cliente 0.3. Las
dependencias y recursos con hash de esa versión siguen en la instalación. Es una copia parcial para
revertir este cambio, no un instalador.

- Android usa una sola actividad. Las solicitudes VIEW y NDEF se limitan a destinos predefinidos y
  requieren confirmación para conectar. Los favoritos quedan en preferencias locales. El acceso
  desde la PC sigue restringido a la dirección HTTPS integrada.
- Antes de cargar el cliente, los fallos transitorios de GET se reintentan tras 1, 2, 4, 8 y luego
  16 segundos. Se pausa en segundo plano. Se excluyen errores de certificado, credenciales y
  solicitudes POST. Después de cargar el cliente, la recuperación de sesión y WebSocket queda a
  cargo del panel web.
- Windows conserva en memoria el número de serie confirmado con Conectar USB. Con Reconectar activo
  comprueba el transporte ADB y el mapeo, sin sustituir un puerto ocupado. El cierre cancela la
  tarea. El servidor sostiene la presencia durante 15 segundos después de cada desconexión.
- Los gestos exigen un desplazamiento mínimo de 65 píxeles CSS en menos de 701 ms y un eje dominante
  de al menos el doble del otro. La preferencia del panel se guarda por origen. Navegar no cambia el
  perfil de inicio configurado en la PC.

Para repetir las pruebas del túnel con dispositivos simulados, ejecutá
`dotnet run --project personal/desktop/tests -c Release`. En el Samsung se probó la recuperación al
reiniciar el servidor con la segunda carpeta abierta, la apertura sin servidor disponible y el
restablecimiento automático de una redirección USB retirada durante la sesión. El equipo tenía el
cliente en caché. No se aisló la ruta de arranque sin caché en el teléfono.

Se verificaron los cuatro accesos registrados, la entrega de un intento NDEF simulado con
confirmación y una sola actividad tras alternar USB y Wi-Fi. La prueba de perfil único mostró el
aviso correcto. Las pruebas automatizadas cubren el cambio entre varios perfiles. En el Samsung con
Android 17 se agregó el mosaico desde el diálogo del sistema. Al activarlo con
`cmd statusbar click-tile` desde el panel de macros y desde la pantalla de inicio, se abrieron los
ajustes de GV Deck en una sola instancia. Después se comprobó la conexión por Wi-Fi. La lectura por
radio requiere una etiqueta física y sigue pendiente.

## 0.5 · Segundo servidor y revisión de versiones

Ejecutá `node personal/validation/lab.ts` con el editor abierto y el Samsung autorizado por USB. La
prueba crea una base vacía y un directorio temporal propio en Windows. La instancia escucha en la PC
en 8393 y 8394. Solo redirige 8393 al teléfono y al terminar retira ese túnel y cierra el servidor
temporal. Conserva los registros en %TEMP% bajo gvdeck-test-*. Con `--interactive` deja dos minutos
para ingresar `127.0.0.1:8393` en Android. No crees otra cuenta. Volvé a **Wi-Fi** al terminar.

Se verificó el alta inicial del servidor vacío en Android y la vuelta al panel habitual por Wi-Fi
mediante un evento NDEF simulado con confirmación. Android reconoce las cuatro URI previstas y
descarta un destino desconocido. Esta prueba cubre el software con NFC apagado.

El [repositorio original](https://github.com/Macro-Deck-App/Macro-Deck) publica
[versiones](https://github.com/Macro-Deck-App/Macro-Deck/releases). El monitor semanal de
GentleVanguard compara la última estable con la referencia registrada bajo
`macro-deck-published-release`. Los cambios requieren revisión manual de notas, compatibilidad de
perfiles, seguridad, licencias y pruebas del fork. No hay descarga automática de ejecutables ni
fusión automática.

El APK incluye LICENSE, NOTICE y THIRD-PARTY-NOTICES en assets/legal. En Windows están en host. La
marca y los iconos son propios. Las dos integraciones de Discord quedan sin registrar y se desactiva
el canal de anuncios del proyecto original. Se conservan los mensajes de diagnóstico locales y los
datos del usuario.

## Novedades de 0.6

PanelService es un servicio Android connectedDevice no exportado. El WebView de la actividad
conserva el socket. La notificación usa acciones explícitas e inmutables. El servicio termina al
liberar el panel o quitar la tarea y no se reinicia solo. Requiere notificaciones habilitadas. Los
favoritos externos quedan fuera. Para verificarlo, esperá al menos 25 segundos en Inicio, comprobá
la presencia en Windows y pulsá Detener en la notificación. Confirmá la desaparición de la sesión
tras el plazo de presencia.

## 1.4

El editor reemplaza de forma local y atómica GVDeck/design.v1 en LocalAppData. El servidor valida 60
combinaciones y expone el entero opcional en POST /api/gv-live. Android solo importa bajo demanda.
No se sincronizan credenciales, teclas, acciones ni identificadores. La tarea Android 14001 usa
JobScheduler con red Wi-Fi y sin reintentos inmediatos. POST /api/gv-media exige HTTPS, dispositivo
autorizado y host desbloqueado. Los destinos se vuelven a consultar al transferir.
