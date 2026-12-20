# GV Deck para Android

Cliente nativo para Android 10 o posterior.

## Beta 2.0

En Android, abrí **Diseño** para elegir **Fondo del panel** o **Aurora**. Mantené pulsada una tecla
para elegir **Imagen del botón**. Cada imagen se aplica al seleccionarla y se quita con **Quitar**.
Guardá primero los demás ajustes. La app conserva una copia local reducida y centrada. Las imágenes
quedan fuera de la copia de Windows. El interruptor **Botones 3D** se aplica con **Guardar**.

En Windows, **Vista móvil** muestra las proporciones del tablero y bloquea la interacción con la
grilla. Los fondos locales y el orden personalizado de Android solo se ven en el teléfono. **Ayuda →
Activación automática** permite asociar aplicaciones con perfiles. El catálogo local del Store
ofrece Lucide y Tabler. **Explorar extensiones en línea** abre el registro externo.

Usá **Vincular teléfono** para Wi-Fi o **Ayuda → Vincular por QR USB** con el túnel conectado. El
cliente Android 2.0 recibe desde Windows los iconos y las etiquetas de la carpeta activa. **Cerrar**
exige la confirmación del título en el teléfono dentro de 15 segundos. Si cambió la ventana o venció
el plazo, repetí la operación. Usá las dos aplicaciones 2.0 para esta función.

## Conexión en 1.9.1

En Diseño podés desactivar Botones 3D. El QR Wi-Fi usa GVD2 y el de USB usa GVUSB. Usá Windows 1.9.1
para generar ambos códigos.

Abrí GV Deck en Windows y elegí **Vincular teléfono**. En Android usá **Escanear QR** para asociar
la PC. El vínculo es local. No hace falta una cuenta de Macro Deck.

- **Wi-Fi** busca la PC por mDNS en la misma red inalámbrica. Usá **Buscar** si cambia la dirección.
  Si el router aísla clientes o filtra multicast, probá un QR nuevo o USB.
- **USB** requiere depuración USB autorizada en esta PC y el túnel ADB de Windows en TCP 8294. Ambos
  modos usan el panel nativo y HTTPS. Si se renueva el certificado de la PC, repetí la vinculación.
- **Vivo** muestra el transporte y los datos de la PC. En **Diagnóstico** revisá el estado. Para
  compartir batería y habilitar los ajustes de pantalla desde Windows, activá **Controles desde la
  PC** y mantené el panel visible y el teléfono desbloqueado.
- En **Store** podés instalar 32 iconos Lucide sin Internet. Los enlaces externos requieren
  descargar e importar paquetes de iconos compatibles. No instalan plugins de otros fabricantes.

## Compilación

Con Node 24, JDK 21, Android SDK Platform 34 y Build Tools 34.0.0 en ANDROID_HOME, ejecutá
`node build.ts` desde esta carpeta. La primera compilación descarga ZXing 3.5.4 y D8 8.9.35 y
verifica sus hashes. El proceso valida direcciones y el paquete Wake-on-LAN con pruebas JVM, genera
el APK, verifica su firma y lo deja en `out/GV-Deck.apk`.

Guardá una copia privada y cifrada de `signing/` para firmar actualizaciones. Contiene la clave
personal y su contraseña en archivos separados, excluidos de Git. Sin la misma firma Android exige
desinstalar para cambiar de clave. El paquete general permite vincular por QR desde la versión 1.6.
Consultá la [guía de uso](../docs/uso.md).

Para incluir ajustes propios de fábrica, usá `node build.ts --personal` en la PC previamente
configurada con Wi-Fi y certificado local. El resultado `out/GV-Deck-personal.apk` puede incluir la
configuración local, la MAC, el certificado público y accesos de esa PC. Guardalo en privado. Si
actualizás una versión personalizada con el APK general, volvé a vincular por QR si perdés los
ajustes de fábrica.

## Alcance

Incluye pantalla completa, opción para mantener la pantalla encendida, idioma según el sistema
(es/en/pt), última dirección y búsqueda mDNS. El servidor conserva la configuración del panel. Usá
una red de confianza.

## Controles del teléfono

El inicio muestra el nivel de batería y la carga. El brillo se ajusta solo para la ventana de GV
Deck. En el extremo izquierdo se usa el brillo del sistema. La opción de mantener la pantalla
encendida se aplica al abrir el panel y se desactiva al volver al inicio. Con **Controles desde la
PC** desactivado, la aplicación no envía estos datos al servidor.

- Agregá el mosaico **GV Deck** desde la edición de ajustes rápidos de Android para abrir la
  configuración.
- Mantené presionado el icono del lanzador y elegí **Abrir panel** para solicitar el último destino
  guardado.
- Usá una etiqueta NFC con un registro URI NDEF o una automatización Android con acción VIEW
  dirigida a `app.gentlevanguard.deck`. El enlace `gvdeck://settings` abre la configuración. El
  enlace exacto `gvdeck://open` pide confirmación antes de abrir la dirección guardada. Si no hay
  una dirección guardada se muestra la configuración.
- Los enlaces de conexión solo abren destinos conocidos. Los enlaces de acción de 0.7 solicitan
  confirmación para un botón o script guardado. Las etiquetas requieren NFC habilitado y
  compatibilidad con el esquema de URI en el teléfono.

El gesto horizontal en un espacio vacío cambia de carpeta. El menú Pantalla admite brillo temporal
de la ventana, giro y vibración con permiso local en Wi-Fi. El gesto vertical recorre los perfiles.
En los ajustes nativos, deslizá sobre Conexión para elegir otro destino. Los enlaces gvdeck://wifi y
gvdeck://usb solo permiten los destinos integrados. Los scripts deben existir previamente en la PC.

## Acciones y emparejamiento de 0.7

La [guía de uso](../docs/uso.md) explica las seis posiciones, el widget, el permiso de cámara y los
efectos. Los enlaces gvdeck://action/1 hasta gvdeck://action/6 no admiten argumentos. Para probarlos
sin generar efectos, cancelá en la confirmación. Un QR con el texto gvdeck://test comprueba la
lectura sin cambiar la sesión.

Para verificar el contrato del QR de Windows con Android, ejecutá desde la raíz del fork después de
compilar el APK y con el SDK de .NET 10 disponible.

```powershell
$qr = Join-Path $env:TEMP ("gv-test-" + [guid]::NewGuid() + ".png")
dotnet run --project personal/desktop/tests -c Release -- --test-qr $qr
$src = "personal/android"
$jar = "$src/out/zxing-3.5.4.jar"
javac --release 11 -encoding UTF-8 -cp $jar -d "$src/out" "$src/Endpoint.java" "$src/QrData.java" "$src/QrDataTest.java"
java -cp "$src/out;$jar" app.gentlevanguard.deck.QrDataTest $qr
```

## Pruebas locales de Android

El proceso de compilación ejecuta las pruebas de direcciones, enlaces, brillo y batería. Para
repetir las de dispositivo en PowerShell, usá este bloque.

```powershell
$classes = (Get-ChildItem out -Directory -Filter 'build-*' | Sort-Object LastWriteTime -Descending | Select-Object -First 1).FullName + '\classes'
javac --release 11 -cp $classes -d out DeviceTest.java
java -cp "out;$classes" app.gentlevanguard.deck.DeviceTest
```

### Estado de PC · 1.4

En Ajustes → Conexión → Actualización del widget de PC, «Solo con el panel» conserva el
funcionamiento anterior. Los intervalos de 15, 30 y 60 minutos son aproximados. La consulta
automática usa la sesión HTTPS existente, necesita Wi-Fi y batería suficiente, y puede demorarse por
ahorro de energía. La antigüedad de la última lectura permite detectar datos desactualizados. Si la
sesión caducó, abrí el panel para renovarla.

Android conserva la tarea con el permiso normal RECEIVE_BOOT_COMPLETED. El servicio protegido por
BIND_JOB_SERVICE usa JobScheduler (14001). Solo se agenda si hay algún widget con métricas visibles.
Ocultar todos cancela la tarea y quitar el último restaura el valor predeterminado. Las lecturas no
se guardan en preferencias. Cada consulta usa el mismo endpoint de lectura de Vivo, sin comandos ni
renovación de credenciales.

Para verificar en un equipo de prueba con datos visibles, seleccioná 15 min y cerrá el panel.
Verificá la tarea con `adb shell cmd jobscheduler get-job-state app.gentlevanguard.deck 14001`. Con
Wi-Fi, ejecutá `adb shell cmd jobscheduler run -f app.gentlevanguard.deck 14001` y comprobá en el
inicio la antigüedad de la lectura. Ocultá las métricas y verificá que la tarea desaparece de la
lista. Restaurá «Solo con el panel» y la visibilidad previa.
