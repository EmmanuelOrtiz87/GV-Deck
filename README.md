# GV Deck

![GentleVanguard · GV Deck · Atajos de Windows desde tu teléfono](cover.png)

**Controlá tu PC desde Android.** Convertí el teléfono en una botonera para abrir aplicaciones,
manejar el audio y organizar ventanas y escritorios. Configurá los atajos en Windows y usalos por
Wi-Fi o USB. La conexión es local y funciona sin cuenta ni instalación de Macro Deck.

[**Descargar GV Deck**](https://github.com/EmmanuelOrtiz87/GV-Deck/releases/latest) ·
[Instalación](#instalación) · [Primeros pasos](#primeros-pasos) ·
[Recorrido visual](#recorrido-visual) · [Guía de uso](personal/docs/uso.md) · [Ayuda](#ayuda)

**Versión estable 2.5.0** · Windows x64 · Android 10 o posterior · [Licencia Apache 2.0](LICENSE)

## Qué podés hacer

| Si querés…                               | Empezá por…                                                                                           |
| ---------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| Trabajar con varias ventanas             | Agregá minimizar, maximizar y cerrar al panel. Antes de cerrar, verificá el título en el teléfono.    |
| Cambiar de herramientas al abrir una app | En **Diseño → Automatizaciones**, asociá una botonera al programa. Al salir, recuperás la anterior.   |
| Personalizar el panel                    | Elegí un tema, repartí una foto entre las teclas o combiná colores y logos en relieve.                |
| Consultar el estado de la PC             | Abrí **Vivo** para ver CPU, memoria y conexión. En Android también podés agregar un widget de inicio. |

## Instalación

Abrí la versión publicada con una cuenta que tenga acceso al repositorio. En **Assets** elegí el
archivo de tu plataforma. Para usar la aplicación no necesitás clonar el código.

| Equipo   | Archivo y requisitos                                                                                                         |
| -------- | ---------------------------------------------------------------------------------------------------------------------------- |
| PC       | Instalador para Windows x64. Necesitás Microsoft Edge WebView2. Cerrá el editor antes de actualizar y respaldá los perfiles. |
| Teléfono | APK para Android 10 o posterior. Para escanear el QR, permití el acceso a la cámara cuando la aplicación lo solicite.        |

Si venís de una edición anterior, revisá las notas de la versión que vas a instalar. La
[guía de compilación](personal/HOST.md) detalla los requisitos. La versión 2.5 admite
actualizaciones de Windows desde 1.6.0 hasta 2.4.0. Cerrá GV Deck desde **Ayuda → Salir de GV
Deck**. Usá `/RESTORE` con el mismo instalador para recuperar la versión respaldada.

## Primeros pasos

Dejá el editor abierto en la PC. Podés minimizarlo. Elegí una de las dos conexiones.

### Vincular por Wi-Fi

1. Conectá ambos equipos a la misma red Wi-Fi privada.
2. En Windows, elegí **Vincular teléfono → Configurar Wi-Fi**. Si activás Wi-Fi por primera vez,
   salí desde Ayuda y volvé a abrir GV Deck.
3. En la PC, elegí **Vincular teléfono**. En Android, tocá **Escanear QR** y comprobá que la
   dirección coincida antes de aceptar. El código vence y solo sirve una vez. No lo compartas.

### Usar un cable USB

Usá un cable de datos y ADB. Activá la depuración USB únicamente para una PC de confianza. Autorizá
esa PC en el teléfono. En Windows pulsá **Conectar USB**. Cuando aparezca **Túnel USB creado**, abrí
**Ayuda → Vincular por QR USB** en Windows y escaneá el código desde Android. Elegí **USB** en el
teléfono. **Reconectar USB** se habilita tras la conexión manual y dura hasta que cierres el editor.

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

Las capturas muestran un perfil personalizado de la serie 2.2. Una instalación nueva empieza con tu
propia configuración.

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

## Novedades de GV Deck 2.5

[Roadmap y criterios para decidir la próxima versión](personal/docs/roadmap.md)

- **Macros en Android.** En el tablero, abrí **Macros → + Paso**. Elegí hasta seis teclas de la
  botonera actual con «Un toque» autorizado. Podés combinar atajos, aplicaciones, sitios y controles
  del sistema. **Guardar** conserva una secuencia por PC y botonera. Para borrarla, quitá todos los
  pasos y guardá. **Ejecutar** espera la aceptación de Windows y deja un segundo entre pasos. No
  espera a que una aplicación termine de arrancar. Revisá qué ventana recibirá el teclado.
  **Detener** cancela los próximos pasos. Cerrar ventana mantiene su confirmación independiente.
- **Grilla.** En el Estudio de Windows o Android, elegí una tecla y abrí **Posición y tamaño**.
  Elegí fila, columna, ancho y alto. Intercambiá teclas del mismo tamaño o agrandá una sobre celdas
  libres. Usá **Colocar tecla** y después **Aplicar** o **Publicar al móvil**. El diseño se usa en
  la vista que respeta la matriz de Windows. El perfil original de Windows se conserva.
- **Biblioteca.** Elegí Concentración, Estudio de audio, Directo o Lectura. Importá un PNG, JPEG o
  WebP de hasta 6 MB como icono o prepará una regla visual para OBS, Spotify o Discord. Guardá el
  diseño como .gvstyle. Las macros ejecutables y los permisos quedan en el dispositivo.
- **Mezcla.** Cuando Spotify, Discord u OBS tienen una sola sesión de audio, podés atenuarla y
  restaurarla durante la sesión del panel. Restaurá el volumen antes de cerrar.
- **Control web.** El cliente Node 24 admite acceso HTTPS opcional desde otro equipo y controles
  limitados de escena en OBS y luz en Home Assistant. Las variables de configuración se explican en
  el README incluido en el ZIP web. El servidor de acciones sigue siendo Windows.

## Novedades de GV Deck 2.4

Usá Windows 2.4 para ver nombres e iconos en el navegador. En Android entrá en **Vivo → Mezcla**.
Abrí **Historial y dial** para ver hasta 30 lecturas de CPU y RAM. Tocá **Ampliar** o arrastrá el
dial verticalmente. Los botones de Spotify, Discord y OBS muestran el foco o la presencia de una
sesión de audio de Windows. Si hay una sesión, podés saltar a su volumen. El indicador de audio no
distingue una llamada de una canción.

En **Secuencia**, elegí espera, condición, volumen y salida por cada paso. Agregá hasta seis pasos y
confirmá con **Ejecutar**. Si falla la conexión, desaparece la salida, se incumple una condición o
salís del panel, se cancelan los próximos pasos. **Detener** conserva el volumen ya aplicado. Las
secuencias duran hasta cerrar el panel. Usá un nivel bajo para la primera prueba.

En el cliente web, **Tablero** permite elegir una botonera y confirmar pulsaciones cortas. Se
bloquean el cierre de ventanas y las teclas que no se pueden identificar. Las carpetas sin teclas,
los gestos largos y los diseños personalizados siguen disponibles en sus clientes originales según
el perfil. OBS y Home Assistant admiten consultas opcionales de solo lectura desde el cliente web.

## Novedades de GV Deck 2.3

- En **Diseño → Widgets en vivo**, elegí una tecla, una botonera o todo el perfil. Podés ver CPU,
  RAM, batería, volumen, reproducción, aplicación activa o conexión. La vista previa usa ejemplos.
  En Android, el guion indica un dato ausente.
- **Personalizar** incluye 16 temas y los acabados Flotante y Péndulo. En **Iconos y logos** elegí
  Quieto para detener la animación.
- En **Automatizaciones** elegí una aplicación de Windows, una condición y la espera inicial. Podés
  sumar un cambio de botonera tras 5, 15 o 60 segundos. La condición se comprueba mientras el
  tablero está visible. Al cambiar de aplicación o dejar de cumplirse se cancela la secuencia y se
  recupera la vista anterior. Los tiempos dependen del muestreo. Las reglas solo cambian la
  presentación.
- En Android abrí **Vivo → Mezcla**. Ajustá el volumen general o una sesión de la salida
  predeterminada de Windows. Los cambios se envían al soltar. Si una aplicación desaparece,
  actualizá la lista. El sonido del sistema queda excluido.
- El cliente web experimental permite ver indicadores y mezclar audio desde un navegador local con
  Node 24 y un QR nuevo. Consultá la [guía del control web](personal/portable/README.md). El Estudio
  sin conexión sigue separado.

## Novedades de la versión 2.2

- **Reconexión automática.** En Ajustes, activá «Reconectar el tablero» y «Alternar Wi-Fi y USB al
  perder conexión». La vía elegida se mantiene mientras responda. Para USB hace falta el túnel de
  Windows. Para Wi-Fi usá una red local de confianza. Ambas vías requieren la misma PC vinculada. Si
  vence la sesión o cambia el certificado, revisá el vínculo. Los comandos no se reenvían.
- **Vivo → Controles.** El volumen de la salida predeterminada de Windows cambia al soltar la barra.
  El brillo solo afecta a GV Deck. Llevá el brillo a cero para seguir el ajuste del sistema.
- **Diseño → Automatizaciones.** Elegí el proceso, la botonera y, si querés, un brillo y un efecto
  temporales. Tocá «Asociar», volvé y aplicá o publicá el diseño. Al salir de la aplicación se
  recuperan los ajustes anteriores. La regla se evalúa con el tablero visible y no ejecuta teclas.

### Ventanas y personalización

- Para volver a una app abierta, elegí «Iniciar o enfocar». GV Deck busca su ventana en el
  escritorio actual y la restaura si está minimizada. Al abrir una app puede esperar hasta cinco
  segundos. Windows puede bloquear el cambio de foco, por ejemplo si la app tiene permisos elevados.
  Ocultar el rayo conserva «Un toque». La acción se ejecuta cuando tocás la tecla.

En Diseño, elegí el alcance en «Aplicar a» y buscá «Efecto al pulsar». Elegí onda de luz, rebote,
ambos o sin efecto. «Según el diseño» conserva los ajustes anteriores. «Probar efecto» reproduce la
animación sin enviar una orden a Windows. «Heredar» quita la excepción del alcance actual. El
movimiento reducido tiene prioridad en Android.

«Personalizar» reúne temas y acabados. Para recuperar un diseño de Android, elegí «Biblioteca →
Abrir diseño», seleccioná el archivo .gvstyle y revisá la vista previa. Tocá «Aplicar» en Android o
«Publicar al móvil» en Windows. El archivo puede incluir fotos y asociaciones por app. Las acciones,
los permisos y la conexión se conservan por separado.

En **Diseño**, copiá y pegá estilos entre teclas. En Windows también podés arrastrar el estilo. El
historial permite deshacer y rehacer hasta 16 pasos. Personalizar incluye dieciséis temas. En
Android, mantené pulsada una tecla para elegir si requiere doble toque. Consultá la
[guía de uso](personal/docs/uso.md) antes de cambiar tu perfil.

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

Desde la versión 2.2 el rayo está oculto de forma predeterminada. Para cambiarlo, mantené pulsado
**Ajustes → Mostrar rayo en teclas autorizadas** y tocá **Listo**. La visibilidad del rayo es
independiente del permiso. Usá **Revocar** únicamente si querés volver a pedir confirmación.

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

La distribución 2.5 incluye el servidor para Windows y el cliente para Android. El **Estudio
portátil** de la release abre perfiles JSON y diseños .gvstyle en un navegador y descarga el diseño
sin enviar datos a una PC. Abrí el HTML con JavaScript habilitado. Para editar teclas individuales,
cargá primero tu perfil. El [editor experimental de perfiles](personal/portable/README.md) permite
reordenar teclas y guardar una copia local. El control de escritorio en Linux y macOS y el cliente
para iPhone y iPad siguen pendientes.

- [Uso diario y diagnóstico](personal/README.md) ·
  [Pruebas de acciones](personal/validation/README.md)

- [Funciones disponibles](personal/docs/funcional.md) y
  [referencia técnica](personal/docs/tecnico.md)
- [Compilar Windows](personal/HOST.md) y [compilar Android](personal/android/README.md)

## Licencia y procedencia

GV Deck deriva de Macro Deck 3.1.2. Conserva la [licencia Apache 2.0](LICENSE) y los
[avisos del proyecto original](NOTICE). La licencia del código no incluye la marca ni los recursos
de identidad de Macro Deck. Usá los instaladores de GV Deck para seguir esta guía.
