# GV Deck

[Code signing policy](personal/FIRMA.md) · [Privacidad](personal/PRIVACIDAD.md)

**Windows y Android 2.7.1.** Si ya tenés Android 2.7.1, actualizá solo Windows desde 2.7.0. Esta
revisión incluye las correcciones de audio y firewall. El instalador de Windows se ofrece sin firma
Authenticode. Consultá la [guía de actualización y recuperación](personal/UPGRADE.md).

GV Deck deriva de
[Macro Deck 3.1.2](https://github.com/Macro-Deck-App/Macro-Deck/tree/f2b90f7c26c62bf5c339161f16a4e097f13683fe).
Es un proyecto independiente. Conserva el historial del original y sus [avisos de licencia](NOTICE).

**Multimedia.** En **Vivo → Mezcla → Widgets**, **Reproductor activo** selecciona una integración
conectada a GV Deck, como Spotify, Jellyfin o YouTube Music Desktop. La carátula depende de esa
integración. Si escuchás audio en Windows y ves **Sin reproductor**, verificá la conexión del
servicio. Las teclas multimedia de Home y el espectro funcionan por separado.

**Audio de Windows 2.7.** En Vivo → Mezcla → Widgets, activá el espectro para ver las bandas de la
salida de Windows. Podés consultar el volumen y el silencio en paralelo. Tocá **Detener espectro**
al terminar. También se detiene al salir de Widgets o bloquear el teléfono.

**Android 2.7.1 con Windows 2.7.1 o 2.7.0.** Elegí **Actualizar** en Android para conservar la
vinculación. Si abrís los ajustes rápidos y volvés al mismo tablero, la app solicita la carpeta que
estabas usando. Esperá a que reaparezcan los botones antes de tocar uno. La reconexión no repite
acciones. Si la carpeta ya no existe, el servidor elige una disponible.

![GentleVanguard · GV Deck · Atajos de Windows desde tu teléfono](cover.png)

**Controlá tu PC desde Android.** Convertí el teléfono en una botonera para abrir aplicaciones,
manejar el audio y organizar ventanas y escritorios. Configurá los atajos en Windows y usalos por
Wi-Fi o USB. La conexión es local y funciona sin crear una cuenta.

[**Descargar GV Deck**](https://github.com/EmmanuelOrtiz87/GV-Deck/releases/latest) ·
[Instalación](#instalación) · [Primeros pasos](#primeros-pasos) ·
[Recorrido visual](#recorrido-visual) · [Guía de uso](personal/docs/uso.md) · [Ayuda](#ayuda)

[Historial de cambios](CHANGELOG.md) · Windows x64 · Android 10 o posterior ·
[Licencia Apache 2.0](LICENSE)

## Qué podés hacer

| Si querés…                               | Empezá por…                                                                                           |
| ---------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| Trabajar con varias ventanas             | Agregá minimizar, maximizar y cerrar al panel. Antes de cerrar, verificá el título en el teléfono.    |
| Cambiar de herramientas al abrir una app | En **Diseño → Automatizaciones**, asociá una botonera al programa. Al salir, recuperás la anterior.   |
| Personalizar el panel                    | Elegí un tema, repartí una foto entre las teclas o combiná colores y logos en relieve.                |
| Consultar el estado de la PC             | Abrí **Vivo** para ver CPU, memoria y conexión. En Android también podés agregar un widget de inicio. |

**Arrastre en Windows.** Arrastrá un archivo `.exe` local desde el Explorador hasta una celda vacía
del editor de Windows. Revisá la vista previa y elegí **Crear botón** o **Cancelar**. El selector
permite buscar por nombre y categoría. Windows ofrece ayuda específica si falla la conexión USB.
Consultá el [plan de versiones](personal/docs/roadmap.md) para distinguir las pruebas pendientes de
las funciones publicadas.

En **Nueva carpeta → Plantilla**, elegí Edición, Navegador, VS Code o Multimedia y revisá las tres
teclas antes de crear la carpeta. Para guardar una acción frecuente, marcá la estrella junto a su
nombre y buscala en **Favoritos**.

La [guía de compilación](personal/HOST.md) incluye la prueba aislada de arrastre en WebView2.

**Servicios opcionales de 2.7.** El host consulta Open-Meteo solo cuando pedís el clima. Envía la
ciudad indicada y usa las coordenadas de la primera coincidencia. Conserva esa consulta en memoria
diez minutos. El espectro usa WASAPI y NAudio para analizar la salida predeterminada de Windows.
Solo transmite 16 niveles, sin guardar audio ni acceder al micrófono. Requiere el nuevo host.

**Mezcla → Widgets (2.7).** Tocá **Ampliar** y mové el deslizador para ajustar la escala del 100 %
al 180 %. **Reducir** devuelve el tamaño compacto. Los tamaños y hasta 50 tareas se conservan en la
app Android. En el navegador duran hasta cerrar el panel. Tocá una tarea para marcarla o
desmarcarla. La cruz elimina y permite deshacer el último borrado. El panel multimedia muestra la
carátula si el reproductor la ofrece y pide confirmación antes de cambiar la reproducción. En
**Clima**, verificá la ciudad y el país del resultado. En **Espectro de audio**, tocá **Activar
espectro**. Cambiar de pestaña o esconder el panel detiene el muestreo.

**Reposo en Android 2.7.** En **Atenuar panel**, elegí el intervalo y luego **Modo nocturno**. Podés
dejar la atenuación habitual, mostrar un reloj o alternar fecha, batería y transporte cada 15
segundos. El primer toque despierta el tablero. Se conservan el brillo del sistema y las
preferencias de reposo.

**Biblioteca y reproductor de 2.7.** En el Estudio, abrí **Biblioteca de diseños** y probá
Productividad, Desarrollo, Streaming, Multimedia, Juegos, Hogar o GentleVanguard. Cada perfil cambia
la apariencia y el indicador de la selección. Revisá la vista previa antes de aplicar. En **Mezcla →
Widgets → Multimedia** elegí **YouTube Music Desktop** para controlar solo esa integración. Si falta
la conexión, los controles quedan desactivados.

**Actualización a 2.7.1.** Podés actualizar Windows desde 2.5, 2.6 o 2.7.0. Para volver atrás, elegí
**Ayuda → Salir de GV Deck** y ejecutá el mismo instalador con `/RESTORE`. Esto solo restaura
Windows. La APK general actualiza la aplicación habitual de Android.

**Reloj y temporizador de 2.7.** En **Mezcla → Historial y dial**, elegí de 1 a 50 minutos y tocá
**Iniciar**. Podés pausar, continuar, reiniciar y ampliar la cuenta. Al volver al panel se recalcula
el tiempo. El aviso es visual y se pierde si cerrás la sesión. El modo nocturno atenúa el panel sin
cambiar el brillo del teléfono. La rotación cambia el gráfico cada 15 segundos y se detiene al tocar
otro control.

**Sensores de 2.7.** En el Estudio también podés elegir **GPU**, **Temperatura de GPU** y **Otros
discos · máximo**. La carga corresponde al motor gráfico más ocupado. La temperatura es la mayor que
informan los adaptadores compatibles. Otros discos muestra la ocupación más alta de los volúmenes
fijos adicionales. Las lecturas pueden tardar dos actualizaciones. Si falta una medición, aparece
una raya. Los gráficos no guardan datos en disco.

**Gráficos de 2.7.** En **Vivo**, tocá CPU, RAM, GPU, disco o red para ampliar el gráfico. Desde
**Mezcla → Historial y dial**, elegí **Sistema**, **Red**, **GPU y discos** o **Temperatura**. Las
teclas pueden mostrar el espacio ocupado del disco del sistema y el tráfico de entrada o salida.

## Instalación

Abrí la página de descargas. En **Assets** elegí el archivo de tu plataforma. Para usar la
aplicación no necesitás clonar el código.

| Equipo   | Archivo y requisitos                                                                                                         |
| -------- | ---------------------------------------------------------------------------------------------------------------------------- |
| PC       | Instalador para Windows x64. Necesitás Microsoft Edge WebView2. Cerrá el editor antes de actualizar y respaldá los perfiles. |
| Teléfono | APK para Android 10 o posterior. Para escanear el QR, permití el acceso a la cámara cuando la aplicación lo solicite.        |

Antes de actualizar, comprobá la [compatibilidad del instalador](CHANGELOG.md). Cerrá el programa
desde **Ayuda → Salir de GV Deck**. Usá `/RESTORE` con el mismo instalador para recuperar la versión
respaldada.

## Primeros pasos

Dejá el editor abierto en la PC. Podés minimizarlo. Elegí una de las dos conexiones.

### Vincular por Wi-Fi

1. Conectá ambos equipos a la misma red Wi-Fi privada.
2. En Windows, elegí **Vincular teléfono**. Solo si Wi-Fi está desactivado, usá **Configurar
   Wi-Fi**, salí desde Ayuda y volvé a abrir GV Deck.
3. En la PC, abrí **Vincular teléfono**. Elegí **Ver QR Wi-Fi**. En Android, tocá **Escanear QR** y
   comprobá que la dirección coincida antes de aceptar. El código vence y solo sirve una vez. No lo
   compartas.

En Windows 2.7.1, **Vincular teléfono → Firewall** permite comprobar el permiso sin desactivar
Wi-Fi. Consultá [alcance, requisitos y reversión](personal/distribution/uso.md#firewall-y-dhcp).

### Usar un cable USB

Usá un cable de datos y ADB. Activá la depuración USB únicamente para una PC de confianza. Autorizá
esa PC en el teléfono. En Windows pulsá **Conectar USB**. Cuando aparezca **Túnel USB creado**, abrí
**Ayuda → Vincular por QR USB** en Windows y escaneá el código desde Android. Elegí **USB** en el
teléfono. **Reconectar USB** se habilita tras la conexión manual y dura hasta que cierres el editor.

También podés usar **Vincular teléfono → Conectar USB** y, si Android pide vincular, **Ver QR USB**.
Abrir el asistente no cambia tus ajustes ni genera códigos.

### Comprobar el primer botón

En **Vivo**, verificá que el transporte coincida con el que elegiste. En Windows, asigná a una tecla
la acción de abrir la calculadora. Desde el tablero, tocá la tecla de la calculadora y comprobá que
se abra en la PC. Para repetir la acción sin el aviso, revisá
[cómo autorizar una tecla](#ejecución-con-un-toque).

## Recorrido visual

### La misma botonera en los dos equipos

En **Home** hay quince teclas distribuidas en tres filas de cinco. Buscá Chrome en la primera fila o
YouTube en la segunda. Ocupan la misma posición en ambas pantallas. Abrí cada imagen para ampliarla.

| Windows · Editor principal                                                                                                              | Android · Tablero en el Samsung                                                                                                                     |
| --------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| [![Pantalla principal de GV Deck con la carpeta Home en Windows](docs/screenshots/home-windows.png)](docs/screenshots/home-windows.png) | [![Tablero Home en Android con una foto distribuida entre las quince teclas](docs/screenshots/home-android.png)](docs/screenshots/home-android.png) |
| Asigná acciones, elegí el perfil y organizá las carpetas.                                                                               | Tocá un icono para usar la acción. El mosaico y el relieve se aplican en el teléfono.                                                               |

Las capturas muestran un perfil personalizado. Una instalación nueva empieza con tu propia
configuración.

### Ventanas y escritorios

![Botonera Escritorios en Android con los controles de ventanas y escritorios](docs/screenshots/board-android.png)

**Win + Tab** abre la vista de tareas. **Alt + Tab** vuelve a la ventana más reciente. Si querés
recorrer tres o más ventanas, elegí **Sistema → Ventana siguiente** y **Ventana anterior**. El
recorrido conserva el orden de las ventanas del escritorio actual. **Cerrar** muestra el título y
pide confirmación. Las posiciones vacías conservan la matriz configurada en Windows.

### Windows · Editá una botonera

![Estudio visual de Windows con Escritorios y el tema Cobre](docs/screenshots/studio-windows.png)

En Android elegí **Diseño → Enviar captura y diseño**. Abrí **Diseño** en la PC y elegí **Todas las
botoneras**, **Esta botonera** o una tecla de la simulación. Probá una foto como mosaico o elegí un
color sólido. **Publicar al móvil** pone el diseño a disposición del teléfono. Si la sincronización
está apagada, en Android tocá **Traer de Windows → Aplicar**.

### Personalizar · Combiná un tema con un acabado

En ambas plataformas podés previsualizar combinaciones sin modificar las acciones. Consultá los
ejemplos de [Boreal en el Samsung](docs/screenshots/store-android.png) y
[Órbita en Windows](docs/screenshots/store-windows.png).

## Macros y controles de audio

En Android, abrí **Macros → + Paso** para combinar hasta seis teclas autorizadas. Probá la secuencia
con una ventana de prueba en primer plano. **Detener** cancela los pasos que faltan. Las acciones
que ya se ejecutaron se mantienen.

En **Vivo → Mezcla** ajustá el volumen de una aplicación. Si hay varias salidas, verificá cuál está
activa en Windows antes de mover el control.

## Personalizar y sincronizar

Abrí **Diseño → Personalizar** en Windows o en el tablero de Android. Elegí un tema y un acabado
para los iconos. **Probar en el panel** modifica la simulación del alcance seleccionado. Confirmá
con **Aplicar** en Android o **Publicar al móvil** en Windows. Las excepciones por tecla y carpeta
siguen teniendo prioridad.

- **Biblioteca** guarda tus combinaciones en archivos privados `.gvstyle`. Pueden incluir fotos y
  asociaciones de aplicaciones. Guardá una copia antes de probar otro diseño.
- **Relieve**, **Neón** y **Pulso** usan los logos actuales. Ajustá el halo RGB y la animación al
  tocar desde **Iconos y logos**. El ajuste de movimiento reducido del panel desactiva la animación.
- En **Automatizaciones**, escribí el proceso de Windows, por ejemplo `code.exe`, elegí una botonera
  y tocá **Asociar → Volver**. Aplicá o publicá. El móvil consulta la aplicación activa
  aproximadamente cada cinco segundos y recupera la botonera anterior al salir. Tocá la asociación
  para quitarla. No se ejecutan acciones al cambiar de perfil.

### Compartir el diseño con la PC

- En Android usá **Enviar captura y diseño** una vez y abrí **Diseño** en Windows. En Android elegí
  **Sincronizar → Activar**. Con el tablero en primer plano, las siguientes publicaciones de Windows
  se reciben por Wi-Fi o USB cada cuatro segundos aproximadamente. Al aplicar en Android se envían
  los estilos, fotos del diseño, perfiles, nombres, distribución e iconos a la PC vinculada. La
  captura requiere un envío manual. Para detenerlo tocá **Auto · Sí → Desactivar**.
- Editá desde un equipo por vez. Si hay cambios locales abiertos, guardalos antes de cambiar de
  dispositivo. Sin conexión, aplicá nuevamente al recuperar el vínculo. Las autorizaciones de
  ejecución se mantienen en el teléfono.

El catálogo de temas viene incluido y funciona sin conexión externa. El administrador de extensiones
de Windows incluye 32 iconos Lucide y 57 de Tabler. El catálogo externo es opcional.

Para mostrar u ocultar la marca en el tablero, abrí **Diseño → Mostrar título GentleVanguard** en
Android y tocá **Aplicar**. Consultá
[fondos, mosaicos y capas](personal/docs/uso.md#estudio-visual).

## Ejecución con un toque

En el tablero de Android mantené pulsado **Ajustes** o elegí **Un toque** cuando aparezca
**¿Ejecutar en la PC?**. Revisá la lista de todas las botoneras antes de tocar **Activar**. La
autorización no ejecuta nada. Tocá la tecla para usarla. El rayo indica acceso directo.

El rayo está oculto de forma predeterminada. Para cambiarlo, mantené pulsado **Ajustes → Mostrar
rayo en teclas autorizadas** y tocá **Listo**. La visibilidad del rayo es independiente del permiso.
Usá **Revocar** únicamente si querés volver a pedir confirmación.

- Para elegir una sola tecla, mantenela pulsada y marcá **Un toque sin confirmar**.
- Para volver a pedir permiso, desmarcá esa tecla o mantené pulsado **Ajustes → Revocar**.
- El permiso queda en ese teléfono para la PC y las acciones revisadas. Una tecla nueva o modificada
  pide confirmación. **Cerrar ventana** siempre pide verificar el título.
- Los widgets de inicio, los enlaces y los controles de **Vivo** mantienen sus propias reglas.

## Ayuda

- **El editor está iniciando.** Puede tardar hasta dos minutos en verificar el servidor de la PC. Si
  indica que la identidad no coincide, cerrá el editor y revisá los registros antes de reintentar.
- **El QR no funciona.** Pedí otro código. Si cambió una IP, tocá **Buscar** en Android. Comprobá
  que la red permita la comunicación entre dispositivos y que el firewall permita TCP 8294 en la red
  privada. No abras el puerto a Internet.
- **Querés cambiar el tablero.** Consultá la [guía de uso](personal/docs/uso.md) y los
  [perfiles por aplicación](personal/docs/contexto.md).

### Verificar la descarga

En PowerShell, ejecutá este comando e ingresá la ruta del archivo descargado sin comillas.

```powershell
Get-FileHash -LiteralPath (Read-Host 'Ruta del instalador descargado') -Algorithm SHA256
```

Compará todos los caracteres con `SHA256SUMS.txt` de esa misma versión. Si difieren, detené la
instalación. El instalador de Windows actual no tiene firma Authenticode. La suma permite comprobar
el archivo, pero no identifica al editor ante Windows.

## Documentación y código

La distribución incluye el servidor para Windows y el cliente para Android. El **Estudio portátil**
abre perfiles JSON y diseños .gvstyle en un navegador y descarga el diseño sin enviar datos a una
PC. Abrí el HTML con JavaScript habilitado. Para editar teclas individuales, cargá primero tu
perfil. El [editor experimental de perfiles](personal/portable/README.md) permite reordenar teclas y
guardar una copia local. El control de escritorio en Linux y macOS y el cliente para iPhone y iPad
siguen pendientes.

- [Uso diario y diagnóstico](personal/README.md) ·
  [Pruebas de acciones](personal/validation/README.md)

- [Funciones disponibles](personal/docs/funcional.md) y
  [referencia técnica](personal/docs/tecnico.md)
- [Compilar Windows](personal/HOST.md) y [compilar Android](personal/android/README.md)

## Licencia

Conservá la [licencia Apache 2.0](LICENSE) y los [avisos de terceros](NOTICE) al redistribuir el
código. La licencia no otorga derechos sobre marcas ni recursos de identidad de terceros.

## Diagnóstico de Wi-Fi en Windows 2.7.1

- En **Vincular teléfono → Firewall**, GV Deck avisa si un bloqueo puede impedir la conexión.
- Si hay un permiso compatible, tocá **Buscar** en Android para probar la conexión.

[Ver la guía de uso](personal/docs/uso.md)
