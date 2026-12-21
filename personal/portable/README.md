# GV Deck · Editor portátil de perfiles

## Control web · 2.5

En **Tablero** elegí una carpeta y confirmá cada pulsación. La vista usa las dimensiones de Windows
y muestra títulos e iconos disponibles. No admite gestos largos, cierre de ventanas, teclas sin
identificar ni carpetas vacías. Abrí **Secuencia** para encadenar volúmenes, condiciones y esperas.

Para conservar el origen al instalar el sitio desde un navegador compatible, configurá
**GV_PANEL_PORT** con un puerto local libre entre 1024 y 65535. Al iniciar desde el icono, pegá el
enlace temporal de la terminal. La app requiere conexión y un enlace vigente. Sin esa variable se
elige un puerto aleatorio. El manifiesto no incluye el enlace privado.

Servicios opcionales de lectura en el equipo que ejecuta Node

- **OBS Studio** con WebSocket 5 local en 4455. Definí **GV_OBS** en 1 y proporcioná
  **GV_OBS_PASSWORD** en el entorno del proceso para consultar el estado de grabación.
- **Home Assistant** requiere **GV_HA_ORIGIN** (origen HTTPS con certificado válido),
  **GV_HA_ENTITY** (por ejemplo, sensor.temperatura) y **GV_HA_TOKEN** en el entorno. Usá una cuenta
  de permisos mínimos. Mantené los secretos fuera del código y del historial.
- **Spotify y Discord** usan las sesiones de audio y el foco de Windows. No requieren permisos de
  cuenta. No hay control directo de listas ni canales de voz.

### Cómo conectar

Desde Windows, Linux o macOS con **Node.js 24** y el código de esta versión, abrí una terminal
privada en la raíz del repositorio y ejecutá lo siguiente.

```sh
node personal/portable/control.ts
```

1. En GV Deck de Windows pulsá **Vincular teléfono** para generar un QR nuevo. Cada cliente necesita
   su propio código.
2. Usá un lector local de confianza para copiar el texto completo del QR Wi-Fi. Pegalo en la entrada
   de la terminal. El cliente acepta direcciones IPv4 privadas y verifica el certificado del QR. El
   QR USB apunta al bucle local y necesita que el servidor sea accesible en esa ruta.
3. Abrí el enlace temporal solo en el mismo equipo que ejecuta Node. El mezclador permite ver CPU,
   RAM y batería y cambiar el volumen general o el de una sesión de audio. El enlace es privado. No
   lo compartas ni lo guardes.
4. Elegí **Cerrar** o terminá el proceso. Al cerrar la pestaña, el proceso puede seguir activo hasta
   que caduque el acceso, con un máximo de 15 minutos. No se persisten credenciales de sesión.
   Windows puede conservar el registro del dispositivo. Para volver a usarlo generá otro QR.

El servidor de control sigue en Windows. El cliente local solo escucha en 127.0.0.1 y no expone
acciones del perfil. En Android, **Vivo → Mezcla** usa la vinculación existente. La página
independiente requiere Node y un navegador en el mismo equipo. No hay cliente nativo para iOS.

## Edición de perfiles

La versión 2.3 permite organizar una copia local de un perfil JSON en una matriz de botones. El
editor usa Avalonia y .NET 10. Funciona sin iniciar un servidor ni ejecutar las acciones.

1. Elegí **Abrir perfil**. En Windows, los perfiles están en `%APPDATA%\GVDeck\data\profiles`.
2. Seleccioná una carpeta y una tecla. Tocá una posición vacía para moverla u otra tecla para
   intercambiarlas. La selección se cancela al pulsar de nuevo la misma tecla.
3. Usá **Deshacer** para revertir el último movimiento. Para abrir otro perfil, deshacé o guardá los
   cambios. Al cerrar se pierden las modificaciones sin guardar.
4. Elegí **Guardar copia** y escribí un nombre nuevo fuera del directorio activo. El archivo
   conserva acciones y rutas privadas. No lo publiques ni lo copies sobre un perfil activo.

## Compilación y prueba

Desde la raíz de GV Deck con el SDK .NET 10, usá una carpeta de salida nueva.

```sh
dotnet publish personal/portable -c Release -r linux-x64 --self-contained true -o ./out-linux
./out-linux/GVDeck.Viewer --demo
./out-linux/GVDeck.Viewer --check perfil.json
./out-linux/GVDeck.Viewer --swap perfil.json copia.json 0 14 2
```

La demostración se cierra a los tres segundos. El control de lectura informa carpetas y teclas. El
último comando mueve la tecla 14 a la posición 2 de la carpeta 0, contando desde cero por filas. Si
hay una tecla de destino, se intercambian. El archivo de salida debe ser nuevo. Se admiten hasta 128
carpetas y matrices de 32 × 32, con una posición única por tecla.

En Ubuntu 26.04 x64 bajo WSLg se probaron el inicio gráfico, la lectura, el movimiento y el rechazo
de sobrescritura. El entorno de prueba necesitó ICU y bibliotecas de X11, incluidas libICE y libSM.
Para compilar para Apple Silicon usá `osx-arm64`. Falta verificar la ejecución en macOS. Esta
herramienta todavía no permite controlar el escritorio desde el teléfono.

## Estudio portátil en el navegador

Descargá el HTML de la release y abrilo en un navegador con JavaScript. Para generarlo con Node 24,
ejecutá `node personal/portable/web.ts GV-Deck-Estudio.html` desde la raíz. Usá un nombre nuevo.

1. Elegí **Abrir perfil** para leer una copia del JSON de Windows y usar los identificadores reales.
   El ejemplo inicial solo sirve para ensayar el diseño general.
2. Usá **Biblioteca → Abrir diseño** para cargar un .gvstyle. Editá el tema, los efectos y las
   reglas.
3. Elegí **Descargar diseño**. En Android importalo desde **Diseño → Biblioteca** y pulsá
   **Aplicar**. El archivo puede contener fotos personales. El perfil original queda intacto.

El Estudio funciona localmente y no envía órdenes al servidor. Probado con Chromium y WebKit en
Windows. Falta verificar Safari en macOS y iOS. Algunos visores de archivos móviles bloquean los
scripts en HTML. Esta edición no incluye una app nativa para iPhone.

## Acceso HTTPS opcional desde otra pantalla

Por defecto el panel solo escucha en el equipo que ejecuta Node 24. Para usar Safari en iOS u otro
navegador en la misma red de confianza, configurá **GV_PANEL_IP** con una IPv4 privada de esa
máquina y **GV_PANEL_PORT** con un puerto estable entre 1024 y 65535. Indicá en **GV_PANEL_CERT** y
**GV_PANEL_KEY** las rutas del certificado PEM y de su clave privada. El certificado debe incluir
esa IP y ser de confianza para el dispositivo. No desactives las verificaciones del navegador ni
expongas el puerto a Internet. El panel no cambia el firewall.

Generá un QR en Windows y vinculá el cliente Node. Abrí el enlace temporal únicamente en tu
dispositivo. En Safari elegí Compartir y Agregar a inicio. En Chromium usá Instalar si el navegador
lo ofrece. Cada sesión necesita un enlace vigente. El acceso directo guarda solo el origen. No hay
control sin conexión. La clave TLS, la contraseña de OBS y el token de Home Assistant se quedan en
el equipo que corre Node.

## Controles opcionales

- Con **GV_OBS=1**, **GV_OBS_PASSWORD** y **GV_OBS_SCENE** podés seleccionar únicamente la escena
  indicada. El cambio afecta la salida en directo. Probá primero sin emitir.
- Con Home Assistant, configurá una entidad **light** en **GV_HA_ENTITY** y activá
  **GV_HA_LIGHT_CONTROL=1** para encender o apagar solo esa luz. Usá HTTPS y permisos mínimos.
- Cada control requiere confirmación. Si la respuesta falla, verificá el estado antes de volver a
  pulsar. Retirá las variables de control y reiniciá Node para volver a solo lectura.
