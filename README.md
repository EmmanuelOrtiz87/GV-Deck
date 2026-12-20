# GV Deck 2.1

Convertí tu teléfono Android en un panel de atajos para Windows. Configurá acciones en la PC y
controlá aplicaciones, audio, ventanas y escritorios desde el teléfono por Wi-Fi o USB. La
vinculación es local. Funciona sin cuenta y sin instalar Macro Deck.

[**Descargar para Windows y Android**](https://github.com/EmmanuelOrtiz87/GV-Deck/releases/latest) ·
[Instalación](#instalación) · [Primeros pasos](#primeros-pasos) ·
[Guía de uso](personal/docs/uso.md)

## Recorrido visual

### Android · Controlá la ventana activa

![Panel nativo de Android con el tema Boreal, tres filas y cinco columnas](docs/screenshots/board-android.png)

La botonera **Escritorios** reúne los controles de ventanas y escritorios virtuales. El rayo marca
las teclas que autorizaste para usar con un toque. **Cerrar** te muestra el título de la ventana
antes de actuar. Las posiciones vacías conservan la matriz configurada en Windows.

### Windows · Editá una botonera

![Estudio visual de Windows con Escritorios y el tema Cobre](docs/screenshots/studio-windows.png)

En Android elegí **Diseño → Enviar captura y diseño**. Abrí **Diseño** en la PC y elegí **Todas las
botoneras**, **Esta botonera** o una tecla de la simulación. Probá una foto como mosaico o elegí un
color sólido. **Publicar al móvil** pone el diseño a disposición del teléfono. Si la sincronización
está apagada, en Android tocá **Traer de Windows → Aplicar**.

### GV Store · Combiná un tema con un acabado

| Android                                                                          | Windows                                                                       |
| -------------------------------------------------------------------------------- | ----------------------------------------------------------------------------- |
| ![Boreal y Neón seleccionados en el Samsung](docs/screenshots/store-android.png) | ![Órbita y Neón seleccionados en Windows](docs/screenshots/store-windows.png) |

En ambas plataformas podés previsualizar combinaciones sin modificar las acciones. Las capturas
muestran la aplicación en uso con diseños de demostración.

## Novedades de GV Deck 2.1

Abrí **Diseño → GV Store** en Windows o en el tablero de Android. Elegí uno de los seis temas y un
acabado para los iconos. **Probar en el panel** modifica la simulación del alcance seleccionado.
Confirmá con **Aplicar** en Android o **Publicar al móvil** en Windows. Las excepciones por tecla y
carpeta siguen teniendo prioridad.

- **Biblioteca** guarda tus combinaciones en archivos privados `.gvstyle`. Pueden incluir fotos y
  asociaciones de aplicaciones. Guardá una copia antes de probar otro diseño.
- **Relieve**, **Neón** y **Pulso** usan los logos actuales. Ajustá el halo RGB y la animación al
  tocar desde **Iconos y logos**. El ajuste de movimiento reducido del panel desactiva la animación.
- En **Perfiles por app**, escribí el proceso de Windows, por ejemplo `code.exe`, elegí una botonera
  y tocá **Asociar → Volver**. Aplicá o publicá. El móvil consulta la aplicación activa
  aproximadamente cada cinco segundos y recupera la botonera anterior al salir. Tocá la asociación
  para quitarla. No se ejecutan acciones al cambiar de perfil.
- Para empezar, en Android usá **Enviar captura y diseño** una vez y abrí **Diseño** en Windows. En
  Android elegí **Sincronizar → Activar**. Con el tablero en primer plano, las siguientes
  publicaciones de Windows se reciben por Wi-Fi o USB cada cuatro segundos aproximadamente. Al
  aplicar en Android se envían los estilos, fotos del diseño, perfiles, nombres, distribución e
  iconos a la PC vinculada. La captura requiere un envío manual. Para detenerlo tocá **Auto · Sí →
  Desactivar**.
- Editá desde un equipo por vez. Si hay cambios locales abiertos, guardalos antes de cambiar de
  dispositivo. Sin conexión, aplicá nuevamente al recuperar el vínculo. Las autorizaciones de
  ejecución se mantienen en el teléfono.

El catálogo visual de GV Store viene incluido y funciona sin conexión externa. El administrador de
extensiones, Lucide, Tabler y el catálogo externo opcional siguen en Windows.

## Ejecución con un toque

En el tablero de Android mantené pulsado **Ajustes** o elegí **Un toque** cuando aparezca
**¿Ejecutar en la PC?**. Revisá la lista de todas las botoneras antes de tocar **Activar**. La
autorización no ejecuta nada. Tocá la tecla para usarla. El rayo indica acceso directo.

- Para elegir una sola tecla, mantenela pulsada y marcá **Un toque sin confirmar**.
- Para volver a pedir permiso, desmarcá esa tecla o mantené pulsado **Ajustes → Revocar**.
- El permiso queda en ese teléfono para la PC y las acciones revisadas. Una tecla nueva o modificada
  pide confirmación. **Cerrar ventana** siempre pide verificar el título.
- Los widgets de inicio, los enlaces y los controles de **Vivo** mantienen sus propias reglas.

## Instalación

Abrí la versión publicada con una cuenta que tenga acceso al repositorio. En **Assets** elegí el
archivo de tu plataforma. Para usar la aplicación no necesitás clonar el código.

| Equipo   | Archivo y requisitos                                                                                                         |
| -------- | ---------------------------------------------------------------------------------------------------------------------------- |
| PC       | Instalador para Windows x64. Necesitás Microsoft Edge WebView2. Cerrá el editor antes de actualizar y respaldá los perfiles. |
| Teléfono | APK para Android 10 o posterior. Para escanear el QR, permití el acceso a la cámara cuando la aplicación lo solicite.        |

Si venís de una edición anterior, revisá las notas de la versión que vas a instalar. La
[guía de compilación](personal/HOST.md) detalla los requisitos. La versión 2.1 admite
actualizaciones de Windows desde 1.6.0 hasta 2.0.0. Cerrá GV Deck desde **Ayuda → Salir de GV
Deck**. Usá `/RESTORE` con el mismo instalador para recuperar la versión respaldada.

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
