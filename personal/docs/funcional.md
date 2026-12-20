# GV Deck 2.1 · Alcance funcional

La [guía actual](uso.md) explica Personalizar, la biblioteca de diseños, los efectos de iconos, los
perfiles por aplicación y la sincronización opcional. Consultá
[Un toque](../../README.md#ejecución-con-un-toque) para autorizar acciones. Los apartados por
versión describen el comportamiento histórico.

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

## Versión 1.6

El APK general admite un equipo vinculado por QR sin recompilar. Al olvidar la PC se borra la sesión
del teléfono. Para retirar el acceso desde la PC, revocá el dispositivo en el editor.

## Versión 1.3

El tablero nativo admite hasta 24 diseños por proceso y conserva la función original de cada tecla.
Las reglas de carpeta de Windows se siguen administrando desde el editor. El widget de estado
muestra la última lectura recibida y permite ocultarla por separado.

## Versión 1.2

El panel nativo admite indicadores por tecla y cuatro plantillas de tema, densidad y movimiento.

## Versión 1.1

La pantalla Vivo muestra CPU, RAM, batería, volumen, multimedia y aplicación activa cuando Windows
provee el dato. El editor visual cambia el tablero nativo del teléfono y conserva las macros de
Windows. NFC es experimental y no requiere una etiqueta para el resto de funciones.

## Versión 1.0

El panel nativo admite gestos entre carpetas, temas, ajuste de columnas y efectos. Solo los seis
accesos conocidos admiten ejecución directa opcional. Las demás acciones requieren confirmación. El
panel Clásico mantiene la vinculación y las funciones avanzadas. Los cambios visuales se guardan en
Android. La actualización conserva los perfiles de Windows.

## Alcance de 0.9

El panel Android opcional presenta botones de pulsación corta y carpetas con controles nativos. Los
tamaños modifican el espacio ocupado dentro de la celda. La personalización vive en el Samsung. Los
widgets de una y dos teclas usan los seis accesos de confianza. Los demás botones siguen disponibles
en el tablero. La [activación automática](contexto.md) se vincula a un dispositivo. El editor
permite consultar el historial de la sesión y programar respaldos con el servicio de Windows.

GV Deck permite manejar una PC con Windows desde un panel en Android. La PC guarda los perfiles y
ejecuta las acciones. El teléfono muestra el panel y permite navegar entre carpetas, pulsar botones
y adaptar la pantalla. Para empezar, consultá la [guía de uso](uso.md).

## Qué hace cada equipo

| Función      | Windows                                                                            | Android                                                                                                                   |
| ------------ | ---------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| Inicio       | Abre el editor y el servidor local. Minimizar mantiene el servicio activo.         | Recupera la última dirección guardada.                                                                                    |
| Conexión     | Muestra dispositivos en línea y disponibilidad de Wi-Fi y USB.                     | Permite elegir Wi-Fi, USB, búsqueda local o ingreso manual.                                                               |
| Vinculación  | Muestra un código temporal y un QR si está activo HTTPS.                           | Permite escanear el QR de esta PC o ingresar los dígitos.                                                                 |
| Panel        | Administra perfiles, carpetas, botones, iconos y acciones.                         | Muestra el perfil asignado a la conexión. El gesto horizontal en una zona libre cambia de carpeta dentro del mismo nivel. |
| Acciones     | Procesa las órdenes, por ejemplo atajos de teclado, audio, programas y sitios web. | Envía la pulsación elegida. La aplicación de destino puede requerir foco o permisos en Windows.                           |
| Preferencias | Mantiene los datos del perfil en la PC.                                            | Conserva brillo de la ventana, pantalla completa y opción de mantenerla encendida. Muestra batería y estado de carga.     |
| Asistencia   | **Ayuda** abre la guía local. La barra indica si el servidor responde.             | Ante un fallo de conexión, muestra una causa posible y ofrece volver a intentar.                                          |

## Elegir una conexión

**Wi-Fi** permite usar el teléfono sin cable dentro de la red configurada. Requiere HTTPS, un
certificado válido para la dirección de la PC y que la instalación permita la IP del teléfono. La
búsqueda sirve para completar una dirección. Encontrar un equipo no garantiza que su certificado sea
válido ni que acepte la conexión.

**USB** permite seguir trabajando si cambia la red. Requiere un cable de datos, ADB en Windows y
depuración USB autorizada en Android. La PC dirige el tráfico del teléfono al servidor local. El
aviso de túnel creado confirma la redirección. El recuento de dispositivos indica si hay una
conexión activa.

Cada vía guarda una sesión independiente. Al cambiar de Wi-Fi a USB puede hacer falta otro código y
revisar el perfil asignado. Si cerrás GV Deck en Windows, el teléfono pierde acceso al panel hasta
que vuelvas a abrir el servidor.

## Recuperación y navegación

El panel recupera una conexión interrumpida con el mismo servidor. Windows también puede restablecer
el túnel USB para el teléfono elegido durante esa sesión. Para conectar otra PC, elegí su dirección
en Android y vinculala por separado. Guardar un destino no instala certificados.

Los deslizamientos horizontales cambian de carpeta y los verticales recorren perfiles en orden, sin
volver al principio al llegar al final. Con dos dedos en horizontal también podés recorrer perfiles.
Iniciá los gestos en espacio libre. En ajustes nativos, el gesto horizontal sobre Conexión
selecciona un destino antes de abrirlo.

## Controles opcionales del teléfono

**Controles desde la PC** comienza desactivado. Su alcance se limita a la conexión Wi-Fi configurada
con el panel de GV Deck en primer plano.

- La PC puede consultar el porcentaje de batería, el estado de carga, la orientación y el brillo de
  la ventana.
- Puede solicitar un cambio de brillo de GV Deck, un cambio de orientación o una vibración breve. El
  resultado depende del hardware y de las restricciones de Android.
- Para retirar el permiso, desmarcá la casilla. El brillo global del teléfono queda bajo el control
  de Android.

## Accesos y automatizaciones

En 0.8, Estudio incluye un inspector para seleccionar, editar y copiar botones en Windows. Pulso
ofrece superficies de tecla y acceso al volumen de la PC en ajustes. Luz es la opción clara. El
rediseño conserva la distribución de cada carpeta y las asignaciones del widget.

En 0.7.2 las seis teclas originales del widget de inicio ejecutan la acción verificada con un toque
sobre el teléfono desbloqueado. El panel permanece fuera de la vista. Las asignaciones manuales,
scripts y enlaces externos mantienen la confirmación.

En 0.7, seis posiciones compartidas entre el widget y los enlaces de acción permiten solicitar una
pulsación corta o un script independiente sin parámetros. El panel vuelve a consultar el catálogo y
valida la selección. El destino es la PC Wi-Fi configurada. Un cambio de perfil o una acción movida
puede requerir reasignación. La guía de uso detalla la configuración, los efectos visuales y el
encendido por red.

### Enlaces de conexión

El mosaico de ajustes rápidos abre la configuración. El acceso directo del lanzador solicita
confirmación para volver a la última conexión guardada. Ambos dependen de que el dispositivo admita
esas funciones.

Una etiqueta NFC con registro URI NDEF o una automatización Android con acción VIEW puede usar dos
enlaces locales.

| Enlace              | Resultado                                                                                                    |
| ------------------- | ------------------------------------------------------------------------------------------------------------ |
| `gvdeck://settings` | Abre la configuración de GV Deck.                                                                            |
| `gvdeck://open`     | Solicita confirmación para abrir la dirección guardada. Sin una dirección previa, presenta la configuración. |

Estos enlaces no aceptan una dirección de red nueva ni ejecutan botones o programas. Para una
automatización explícita, el paquete es `app.gentlevanguard.deck`.

## Datos y continuidad

La copia inicial conserva un perfil, dos carpetas y 22 botones con sus iconos. Los cambios
posteriores en cada instalación son independientes. Las cuentas y las credenciales de integraciones
pueden requerir una nueva vinculación. Para volver al sistema anterior, cerrá GV Deck en Windows y
usá la conexión anterior de Companion, si sigue disponible.

**Borrar sesión local** quita las preferencias y los datos de sesión de la aplicación Android. Esta
operación no elimina los perfiles de Windows ni equivale a revocar el acceso de todos los
dispositivos registrados en el servidor.

## Alcance de las pruebas

Las [22 pruebas de acciones](../validation/README.md) comprueban qué órdenes genera el perfil
inicial. Usan sustitutos para el teclado, el audio y la apertura de programas y sitios. También
revisan las rutas y los directorios de trabajo. No ejecutan esas acciones sobre el escritorio real.

Para validar la experiencia completa, comprobá por separado la vinculación por cada medio, la
navegación, la recepción de una acción segura en la aplicación correcta y la recuperación tras
desconectar el cable o cerrar el servidor. Verificá los controles opcionales con la casilla activada
y desactivada. Este alcance no acredita equivalencia con todas las funciones de Companion.

## Novedades de 0.6

El ícono Panel identifica la app en Windows y Android. El widget permite elegir Wi-Fi, USB o el
último destino con confirmación. El servicio opcional mantiene un panel en segundo plano mientras
Android conserve la actividad. No abre ventanas sobre otras apps. Consultá la
[comparativa](comparativa.md) para ver las diferencias con Companion.
