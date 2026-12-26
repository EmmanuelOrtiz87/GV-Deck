# Cliente completo en una sesión de laboratorio

La APK usa DeckActivity, NativeBoard, LivePanel y los recursos de Estudio y Mezcla de la versión en
desarrollo. El paquete independiente es `app.gentlevanguard.deck.fulltest27`. La compilación aplica
los ajustes de prueba en una copia temporal. Desactiva el cambio de ruta, la vinculación externa, el
control del teléfono y los enlaces de la app habitual. El certificado de sesión y la IP del teléfono
limitan las lecturas por HTTPS. El servidor de descarga usa HTTP con ruta aleatoria e IP restringida
durante 15 minutos. Usar una red privada de confianza y comprobar el hash del archivo antes de
instalar.

El host de prueba usa GvHardware, GvTelemetry y GvPanels y cuenta los toques en memoria. No carga
perfiles ni ejecuta órdenes de escritorio. El mezclador carece de sesiones de aplicaciones. No hay
controles multimedia reales, clima, servicios externos ni sincronización del Estudio. La captura
WASAPI se inicia al activar el espectro y solo devuelve niveles.

## Preparación

Usar Windows con .NET 10, JDK 21, Android SDK 34, Node con soporte de TypeScript y el módulo
`qrcode` del stack. Desde la raíz de GV Deck, con las dependencias de Android ya verificadas en
`personal/android/out`, preparar una carpeta temporal nueva. Los siguientes comandos son para
terminales existentes. Los procesos automatizados se lanzan ocultos. Usar las direcciones privadas
de la PC y del teléfono comprobadas en la sesión actual.

```powershell
$lab = (Resolve-Path personal/validation/full-lab).Path
$cache = (Resolve-Path personal/android).Path
$work = node "$lab/prepare.ts"
Set-Location $work
dotnet build -c Release
dotnet bin/Release/net10.0/Full.dll $ipPC $ipTelefono
```

En otro proceso, con las mismas variables y una vez que trace.txt indique ready, ejecutar la
compilación. El directorio de caché solo aporta los dos JAR verificados. El entorno de trabajo
contiene el token de sesión, una clave de firma temporal y la APK vinculada. No publicar ni
versionar ese directorio. La identidad de firma cambia en cada compilación. Para repetir, usar un
perfil Android de pruebas limpio o retirar únicamente la edición anterior de **GV Deck 2.7 Prueba**
con autorización del propietario.

```powershell
Set-Location $work
node "$lab/build.ts" $cache $work
$hash = (Get-FileHash ./GV-Deck-2.7-Prueba.apk).Hash
node "$lab/download.ts" $ipPC $ipTelefono $hash
```

## Prueba y cierre

1. Mostrar `qr-r2.png`. Confirmar la instalación independiente. Tras la primera conexión, cerrar la
   descarga escribiendo el primer segmento de la ruta del enlace en `lab-stop.txt`.
2. Aceptar **Probar** una vez. Crear el archivo vacío `interrupt` en la carpeta temporal. Comprobar
   en `trace.txt` una segunda suscripción con el contador aún en uno.
3. Esperar 30 segundos sin tocar el tablero y otros 15 para verificar la rotación nocturna.
   Comprobar que el primer toque despierta el panel sin registrar una pulsación.
4. Abrir **Vivo → Mezcla → Widgets → Activar espectro**. Con audio de prueba en Windows, comprobar
   la respuesta de las barras. Detener el espectro y volver al tablero.
5. Crear el archivo vacío `finish`, comprobar el cierre de los puertos y comparar las huellas del
   perfil y Wi-Fi con las iniciales. El host finaliza automáticamente a los 30 minutos.

## Réplica visual opcional

Con autorización del propietario, preparar una carpeta nueva como arriba y ejecutar desde ella la
comprobación sin puertos y luego el host de réplica. La sesión normal conserva los seis botones de
ejemplo y no consulta el perfil.

```powershell
dotnet bin/Release/net10.0/Full.dll --check-replica
dotnet bin/Release/net10.0/Full.dll $ipPC $ipTelefono --replica
```

Se espera un perfil con dos carpetas de 15 y 10 botones individuales en cuadrículas de 5 × 3, 22
iconos WebP de 128 píxeles y tres controles de ventana. El host lee en memoria el perfil, los
paquetes de iconos y el diseño global de salida del Estudio de Windows. El catálogo usa
identificadores aleatorios. El móvil recibe los recursos visuales por HTTPS. No se transmiten los
flujos de acciones ni se extraen preferencias de la app Android habitual.

En otro proceso con las mismas variables, compilar y entregar la APK de réplica.

```powershell
Set-Location $work
node "$lab/build.ts" $cache $work --replica
$hash = (Get-FileHash ./GV-Deck-2.7-Replica.apk).Hash
node "$lab/download.ts" $ipPC $ipTelefono $hash --replica
```

Comprobar el paquete `app.gentlevanguard.deck.replica27`. Esperar la primera lectura de diseño y
comparar las dos carpetas. Los toques se cuentan y la vista previa de cierre es ficticia. El host
rechaza las escrituras del Estudio. Cerrar ambos servidores como en la sesión normal.
