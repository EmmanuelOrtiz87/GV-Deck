# GV Deck

## Versión 2.0.0

## Ejecución con un toque

En el tablero de Android mantené pulsado **Ajustes** o elegí **Un toque** cuando aparezca
**¿Ejecutar en la PC?**. Revisá la lista de todas las botoneras antes de tocar **Activar**. La
autorización no ejecuta nada. Tocá la tecla para usarla. El rayo indica acceso directo.

- Para elegir una sola tecla, mantenela pulsada y marcá **Un toque sin confirmar**.
- Para volver a pedir permiso, desmarcá esa tecla o mantené pulsado **Ajustes → Revocar**.
- El permiso queda en ese teléfono para la PC y las acciones revisadas. Una tecla nueva o modificada
  pide confirmación. **Cerrar ventana** siempre pide verificar el título.
- Los widgets de inicio, los enlaces y los controles de **Vivo** mantienen sus propias reglas.

## Estudio visual

En Android abrí el tablero y tocá **Diseño ▾**. La primera opción del panel derecho es **Mostrar
título GentleVanguard**. Marcala y tocá **Aplicar**. La marca de Ajustes es independiente. Para
cambiar de Vista Windows a Personalizada, abrí **Diseño clásico**.

1. Elegí **Todas las botoneras** o seleccioná una carpeta y **Esta botonera**. Tocá una tecla en la
   simulación para editarla sola. La prioridad es tecla, carpeta y por último general.
2. **Detrás de las teclas** controla los espacios y la cabecera. **Teclas** reparte una foto entre
   las posiciones o colorea sus caras. Usá **Negro**, el selector de color o **Foto**. Para una sola
   tecla también podés elegir una imagen o un color. **Heredar** elimina ese fondo del alcance
   elegido. **Restablecer este alcance** quita sus demás ajustes del Estudio. Al quitar todas las
   capas vuelven los fondos clásicos. Los huecos no ejecutan acciones.
3. **Relieve 3D** usa la silueta de cada logo. Ajustá tamaño y opacidad, el acabado, la luz RGB y el
   destello. Para el mosaico ajustá foto completa, zoom y desplazamiento. Tocá **Aplicar**.
4. En Android volvé a abrir **Diseño → Enviar captura y diseño**. Viajan el tablero visible, los
   nombres e iconos disponibles y los estilos del Estudio a la PC vinculada por Wi-Fi o USB.
   **Diseño** en Windows muestra el último envío. Si ya estaba abierto, cerralo y volvé a abrirlo.
   Elegí el móvil. **Ver captura** muestra el último tablero fotografiado, no una transmisión en
   vivo. La simulación aproxima el resultado con la matriz de Windows. Los ajustes clásicos locales,
   los indicadores y el orden personalizado se ven en la captura.
5. En la PC elegí **Publicar al móvil**. En Android tocá **Traer de Windows → Aplicar**. Los cambios
   no se envían solos. **Biblioteca → Guardar como** crea un archivo `.gvstyle` de hasta 8 MB con
   imágenes y estilos del Estudio. Guardalo antes de reemplazar un diseño. **Abrir diseño** recupera
   ese archivo. Los ajustes de tecla y carpeta se asocian a sus identificadores. La biblioteca no
   copia acciones ni capturas. Mantené privados los archivos. La PC guarda el último intercambio por
   dispositivo en `%LOCALAPPDATA%\GVDeck\Studio`.

El Store se administra en Windows. Lucide y Tabler son paquetes locales de iconos. Usá **Explorar
extensiones en línea** para abrir el catálogo opcional o **Solo recursos locales** para volver. El
relieve de los logos no requiere descargar paquetes.

El visor portátil abre perfiles JSON en modo de lectura con .NET 10. Extraé el ZIP y ejecutá
`dotnet GVDeck.Viewer.dll` en esa carpeta. Elegí **Abrir perfil** y seleccioná una carpeta del
tablero. Los archivos del perfil pueden contener rutas privadas.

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

## Novedades de 1.9.1

En Android abrí **Diseño → Botones 3D** y tocá **Guardar**. El efecto usa un borde iluminado y una
base que se hunde al tocarla. Podés volver al estilo plano. La preferencia es local y se conserva al
cambiar de tema.

En Windows, en el grupo Sistema, agregá **Minimizar ventana activa**, **Maximizar ventana activa** o
**Cerrar ventana activa** a un botón. En el perfil personal ya están en Escritorios. Confirmá en el
teléfono mientras la ventana deseada tiene el foco. Cerrar solicita el cierre normal y respeta el
aviso de guardado de cada programa. El escritorio y la barra de tareas están excluidos.

En **Vincular teléfono → Configurar Wi-Fi** podés autorizar una regla de firewall para redes
privadas, solo en la subred local y en Wi-Fi por TCP 8294. Si ya tenés una regla, conservála. El
modo solo USB emite un QR exclusivo para el túnel local. Actualizá ambos equipos antes de usarlo.
Android Platform Tools se detecta en la ubicación habitual del SDK de Windows o mediante
ANDROID_HOME. La depuración USB requiere autorización en el teléfono.

En **Store** elegí Lucide (32 iconos) o Tabler (57 iconos). Ambos paquetes están incluidos y se
importan sin Internet. Consultá las licencias disponibles en la misma sección. El catálogo remoto es
opcional. Los complementos de otros fabricantes requieren integración propia.

El QR de Wi-Fi debe apuntar a la dirección de la PC en tu red privada. Si el teléfono lo rechaza,
comprobá la red y generá otro desde **Vincular teléfono**.

El instalador de Windows 2.0 incluye .NET y funciona sin instalar Macro Deck. Para usar USB, instalá
Android Platform Tools y autorizá la PC en el teléfono.

En Store podés instalar el paquete local de Lucide o importar iconos compatibles de otros catálogos.
Las extensiones de otros fabricantes requieren una integración propia.

Abrí Vivo para comprobar el transporte y la respuesta de la PC. Activá Controles desde la PC solo si
querés que Windows pueda ajustar la pantalla del teléfono mientras el panel esté visible.

En 1.9, vinculá el Samsung u otro Android con el QR de Windows. Wi-Fi descubre la PC en la red local
y USB usa el túnel de ADB. Ambos verifican el certificado por HTTPS.

![GV Deck](cover.png)

Convertí el teléfono en un panel de atajos para Windows. Mientras grabás una presentación, por
ejemplo, podés abrir una aplicación o silenciar el audio sin salir de la ventana que estás
mostrando. El editor de Windows define las acciones y el teléfono muestra los botones.

[**Descargar GV Deck**](https://github.com/EmmanuelOrtiz87/GV-Deck/releases/latest) ·
[Instalación](#instalación) · [Primeros pasos](#primeros-pasos) · [Ayuda](#ayuda)

Vinculá Windows y Android por Wi-Fi y comprobá el primer atajo desde el teléfono.
[Guía de uso y conexión](personal/docs/uso.md).

## Instalación

Abrí la versión publicada con una cuenta que tenga acceso al repositorio. En **Assets** elegí el
archivo de tu plataforma. Para usar la aplicación no necesitás clonar el código.

| Equipo   | Archivo y requisitos                                                                                                         |
| -------- | ---------------------------------------------------------------------------------------------------------------------------- |
| PC       | Instalador para Windows x64. Necesitás Microsoft Edge WebView2. Cerrá el editor antes de actualizar y respaldá los perfiles. |
| Teléfono | APK para Android 10 o posterior. Para escanear el QR, permití el acceso a la cámara cuando la aplicación lo solicite.        |

Si venís de una edición anterior, revisá las notas de la versión que vas a instalar. La
[guía de actualización y recuperación](personal/UPGRADE.md) describe el paso de 1.5.0 a 1.6.0.

## Primeros pasos

### Vincular por Wi-Fi

1. Conectá ambos equipos a la misma red Wi-Fi privada.
2. En Windows, elegí **Vincular teléfono → Configurar Wi-Fi**. Si activás Wi-Fi por primera vez,
   salí desde Ayuda y volvé a abrir GV Deck.
3. En la PC, elegí **Vincular teléfono**. En Android, tocá **Escanear QR** y comprobá que la
   dirección coincida antes de aceptar. El código vence y solo sirve una vez. No lo compartas.
4. En el editor, elegí un perfil y asigná a un botón una acción fácil de comprobar, por ejemplo
   abrir la calculadora. Probá el botón desde el teléfono.

### Usar un cable USB

Usá un cable de datos y ADB. Activá la depuración USB únicamente para una PC de confianza. Autorizá
esa PC en el teléfono. En Windows pulsá **Conectar USB**. Cuando aparezca **Túnel USB creado**,
elegí USB en Android e ingresá el código de vinculación si te lo pide. **Reconectar USB** se
habilita tras la conexión manual y dura hasta que cierres el editor.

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

- [Funciones disponibles](personal/docs/funcional.md) y
  [referencia técnica](personal/docs/tecnico.md)
- [Compilar Windows](personal/HOST.md) y [compilar Android](personal/android/README.md)
- [Preparar y probar la vinculación](personal/README.md)

GV Deck deriva de Macro Deck 3.1.2. Conserva la [licencia Apache 2.0](LICENSE) y los
[avisos del proyecto original](NOTICE). La licencia del código no incluye la marca ni los recursos
de identidad de Macro Deck. Usá los instaladores de GV Deck para seguir esta guía.
