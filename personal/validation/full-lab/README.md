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
