# GV Deck 2.0.0

## Diseño clásico

En Android, abrí **Diseño → Diseño clásico** para elegir **Fondo del panel** o **Aurora**. Mantené
pulsada una tecla para elegir **Imagen del botón**. Cada imagen se aplica al seleccionarla y se
quita con **Quitar**. Guardá primero los demás ajustes. La app conserva una copia local reducida y
centrada. Las imágenes quedan fuera de la copia de Windows. El interruptor **Botones 3D** se aplica
con **Guardar**.

En Windows, **Vista móvil** muestra las proporciones del tablero y bloquea la interacción con la
grilla. Los fondos locales y el orden personalizado de Android solo se ven en el teléfono. **Ayuda →
Activación automática** permite asociar aplicaciones con perfiles. El catálogo local del Store
ofrece Lucide y Tabler. **Explorar extensiones en línea** abre el registro externo.

Usá **Vincular teléfono** para Wi-Fi o **Ayuda → Vincular por QR USB** con el túnel conectado. El
cliente Android 2.0 recibe desde Windows los iconos y las etiquetas de la carpeta activa. **Cerrar**
exige la confirmación del título en el teléfono dentro de 15 segundos. Si cambió la ventana o venció
el plazo, repetí la operación. Usá las dos aplicaciones 2.0 para esta función.

## Historial

## Comparación en 1.9.1

| Área            | GV Deck                                                                      | Diferencia o límite                                                                             |
| --------------- | ---------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------- |
| Identidad       | Vinculación local por código de un uso, certificado y sesión por dispositivo | Sin registro en Connect ni sincronización de cuentas                                            |
| Wi-Fi y USB     | mDNS, HTTPS y túnel ADB, con QR distintos                                    | Una red que bloquee multicast puede exigir Buscar o un nuevo QR                                 |
| Control         | Teclas, volumen, aplicaciones, escritorio virtual y ventanas activas         | Las acciones nuevas de ventana son de Windows. Cerrar respeta los diálogos de guardado          |
| Panel           | Android nativo, temas, relieve opcional, gestos y widgets                    | Los gestos, las automatizaciones y los plugins heredados no tienen paridad completa certificada |
| Recursos        | 89 iconos incluidos, paquetes compatibles y catálogo remoto opcional         | Importar un paquete de iconos de Elgato o Touch Portal no ejecuta sus plugins                   |
| Actualizaciones | Paquetes GV Deck y revisión manual del código abierto original               | La licencia de Companion y los servicios comerciales de terceros son independientes             |
| Plataformas     | Windows x64 con WebView2 y Android 10 o posterior                            | Linux, macOS e iOS quedan sin soporte certificado                                               |
| Verificación    | Pruebas automatizadas del perfil, instalador y vínculo de laboratorio        | Segundo teléfono físico, reasignación DHCP y NFC físico requieren otra prueba                   |

## Propuesta original de 1.9.1

1. Mostrar el nombre de la ventana de destino y cancelar si cambia el foco antes de confirmar.
2. Enviar iconos y etiquetas desde el servidor con caché por huella. El APK personal todavía incluye
   iconos al compilar.
3. Separar las acciones por capacidades. En Linux hacen falta adaptadores para X11 y los permisos de
   Wayland. En macOS se requieren Accesibilidad y una interfaz que reemplace WinForms y WebView2.
4. Probar el cliente web en Safari con un certificado confiable antes de desarrollar un cliente iOS
   con Bonjour y Keychain. El túnel ADB es exclusivo de Android.

Las secciones siguientes describen versiones anteriores.

## Versión 1.1

La aplicación suma indicadores del equipo, diagnóstico, orden local y efectos por tecla, además de
actualización privada desde Windows. NFC sigue en fase experimental sin validación física. Estas
pruebas no certifican equivalencia completa con Companion.

## Versión 1.0

El panel nativo se conecta directamente al servidor por HTTPS. Incluye cuatro temas, gestos y
ejecución directa opcional en seis acciones. Para vincular, renovar la sesión o usar otros tipos de
pulsación, usá Clásico. Las pruebas con códigos QR y etiquetas simuladas no acreditan la lectura
física por NFC ni el despertar de un equipo suspendido.

## Avance de 0.9

GV Deck suma un tablero Android opcional con controles nativos, estilo por tecla, widgets
configurables de uno y dos accesos y consulta de actividad en Windows. El tablero clásico continúa
disponible para gestos y funciones avanzadas. La autenticación y el transporte del nuevo panel
todavía dependen de WebView. Las pruebas de navegación contextual usan perfiles de ensayo.

## Actualización de la comparación

La edición 0.8 incorpora Estudio, Pulso, Luz y control de volumen. La comparación con Companion
sigue referida a la versión examinada, sin presuponer equivalencia con versiones posteriores.

En 0.7.2 se probaron los seis accesos directos desde el inicio de Samsung, con aceptación de Windows
y retorno a la pantalla de inicio. Los enlaces externos conservan la confirmación.

En 0.7.1 se comprobó el widget de dos filas y tres columnas, las seis confirmaciones y la apertura
de Codex hasta la confirmación desde el inicio de Samsung.

En 0.7 se agregaron la lectura QR de vinculación por Wi-Fi, el envío Wake-on-LAN, las acciones
rápidas, los enlaces con confirmación y los efectos Onda, Prisma y Halo. En el Samsung se
verificaron la lectura de diagnóstico, el envío con la PC encendida, el catálogo de 22 botones, la
confirmación cancelada y la vista previa Prisma. La generación y decodificación del QR de
vinculación se probaron con datos ficticios.

Quedan fuera de estas pruebas el despertar físico, el canje real del QR, los disparadores desde
aplicaciones de terceros y las etiquetas físicas. Todavía hay diferencias en equipos simultáneos,
automatizaciones sin intervención, scripts con parámetros, escritura NFC y control de otras
aplicaciones.

## Línea de base de 0.6

Comparación del 18 de diciembre de 2026. El objetivo es conservar el uso diario del perfil de 22
acciones y detectar diferencias antes de retirar la aplicación anterior.

## Qué se comparó

REA identificó en el Samsung los paquetes instalados app.macrodeck.companion 26.4.6 y
app.gentlevanguard.deck 0.5.0. Android registra en Companion componentes para cinco mosaicos de
scripts, tres de encendido, widgets de equipo y scripts, arranque, accesibilidad y NFC. La
declaración de un componente no demuestra que esté habilitado, configurado o incluido en la licencia
de esa cuenta.

El comportamiento esperado procede de la
[guía de Companion del motor 3.1.2](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/index.mdx).
La
[guía de licencia](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/license.md)
describe una prueba de siete días y una compra única. La instalación por sí sola no acredita una
renovación ni una compra. Ninguna prueba cambia la licencia.

## Capacidades

| Función                   | Companion                                                                        | GV Deck 0.6                                                                                    | Evidencia y límite                                                                                                                                         |
| ------------------------- | -------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Panel y macros            | Perfiles, carpetas, botones y widgets                                            | Disponibles                                                                                    | Samsung con 15 + 7 botones en 0.5. Los 22 flujos se probaron con efectos simulados.                                                                        |
| Wi-Fi y USB               | Equipos guardados, elección automática de dirección y USB                        | HTTPS anclado a la PC y USB por ADB. Reintento al abrir y opción de reconexión USB en Windows  | Probado en 0.5 con un segundo servidor vacío. No hay selección automática entre varias redes de un equipo.                                                 |
| Varios equipos            | Conexiones simultáneas y cambio con tres dedos                                   | Hasta seis favoritos HTTPS adicionales. Un panel activo                                        | Cambiar de destino libera el WebView anterior.                                                                                                             |
| Gestos                    | Horizontal entre carpetas, vertical entre padre e hija, dos dedos entre perfiles | Horizontal entre carpetas hermanas. Vertical o dos dedos en horizontal entre perfiles          | Pruebas del panel. Solo se inicia en espacio libre para proteger los botones.                                                                              |
| Vibración de botones      | Efecto del sistema o duración fija                                               | Duración opcional de 20 a 200 ms por conexión                                                  | Depende de la API de vibración del WebView. Se puede probar sin ejecutar una acción.                                                                       |
| Pantalla                  | Tema, giro, brillo, atenuación y pantalla activa                                 | Tema de ajustes, giro separado para inicio y panel, atenuación visual y primer toque protegido | GV Deck oscurece la vista. No modifica el brillo global. Falta giro específico por equipo.                                                                 |
| Accesos de Android        | Widgets de equipo y de scripts, mosaicos, accesos y automatización               | Widget de última conexión, Wi-Fi y USB con confirmación. Mosaico de ajustes y cuatro accesos   | El widget 2 × 3 ejecuta seis accesos verificados y admite scripts sin parámetros con confirmación. No se instala automáticamente en la pantalla de inicio. |
| NFC                       | Configuración de etiquetas para acciones y scripts                               | Cuatro destinos fijos para abrir la app o una conexión                                         | Intenciones simuladas en Android. Sin escritura, ejecución de scripts ni prueba de radio.                                                                  |
| Mensajes, bloqueo y video | Avisos, diálogos, política del equipo bloqueado y video en widgets               | Implementados en el cliente web                                                                | Revisión de notification-feed.ts, host-lock.ts, shell.ts y video-stream-view.ts. Falta validación física completa.                                         |
| Control del teléfono      | Incluye acceso remoto, captura y acciones de pantalla con permisos               | Canal opcional en primer plano para brillo, giro, vibración y batería                          | Sin captura del teléfono, accesibilidad ni superposición sobre otras apps.                                                                                 |
| Inicio y energía          | Arranque con Android, conexión en segundo plano y Wake-on-LAN del equipo         | Apertura Wi-Fi y servicio opcional con notificación y botón Detener                            | Sin inicio tras reinicio ni encendido del host desde Android.                                                                                              |
| Conexión y automatización | Cámara para QR, enlaces de scripts, Tasker y MacroDroid                          | Código manual, búsqueda local y enlaces de conexión                                            | Sin lector QR ni ejecución externa de scripts.                                                                                                             |
| Idiomas                   | Catálogo ampliado de Companion                                                   | Español, portugués e inglés en controles nativos. El panel usa el catálogo del servidor        | La cobertura lingüística es parcial.                                                                                                                       |

## Prioridad para decidir la migración

1. Probar los ajustes nuevos y la reconexión con el perfil habitual. Comprobar las macros de forma
   controlada en aplicaciones de prueba antes de depender exclusivamente del fork.
2. Si se usan scripts desde fuera del panel, priorizar el selector de scripts y una confirmación con
   el equipo desbloqueado. Separar esa autorización de los enlaces de conexión.
3. Evaluar por separado las conexiones simultáneas, el encendido del equipo y el consumo de batería.
   No habilitar accesibilidad o captura por defecto.

Fuentes de contraste adicionales:
[Android](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/android.md),
[ajustes](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/settings.md),
[panel](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/deck.md)
y
[automatización](https://github.com/Macro-Deck-App/Macro-Deck/blob/v3.1.2/docs/src/content/docs/guide/companion-app/automation.md).

## Ajustes observados

En el Samsung, Companion mostraba siete días de prueba. No se consultó la facturación. Estaban
activos el tema del sistema, giro automático del inicio, panel horizontal, gestos, vibración del
sistema, pantalla activa durante el panel, detección USB, búsqueda de equipos, conexión al abrir
para la PC guardada, segundo plano y superposición. Estaban desactivados la duración fija, la
atenuación, el inicio al reiniciar Android, la batería sin restricciones, el apagado de pantalla, la
accesibilidad, la captura, la lectura del nombre de Wi-Fi y la automatización. GV Deck conserva sus
preferencias propias de apertura y no pide superposición.

## Pruebas en el Samsung con 0.6

- Se abrió el panel Wi-Fi con el perfil original. Tras 41 segundos en Inicio, Windows seguía
  mostrando un dispositivo conectado y Android mantenía el servicio con su notificación. Al pulsar
  **Detener** desapareció el servicio y Windows dejó de mostrar dispositivos después del margen de
  presencia. La prueba no cubre una noche en reposo ni el cierre forzado por Android.
- Con la atenuación de 30 segundos, el primer toque en el engranaje recuperó la imagen y el segundo
  abrió los ajustes. Se restauró **Nunca**.
- Se verificaron el registro del widget, las cuatro rutas NDEF simuladas y el rechazo de una
  desconocida. También se comprobó el acceso por USB a una segunda instancia temporal sin perfiles
  personales.
- Las 22 acciones pasaron con efectos simulados. Las 10 pruebas del transporte USB y las 736 del
  panel pasaron, incluida la visualización inicial del selector de vibración.
