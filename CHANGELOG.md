# Historial de GV Deck

## Windows 2.7.1 · Validación local del 28 de diciembre de 2026

- Se comprobó la actualización desde 2.7.0 y la recuperación de la versión anterior. La
  actualización conserva los perfiles y la vinculación con Android.
- El instalador muestra GV Deck y la versión 2.7.1.0 en las propiedades de Windows. Estos datos no
  acreditan la identidad del editor. El instalador sigue sin firma Authenticode.

- El asistente permite revisar el firewall con Wi-Fi activo. Reconoce reglas compatibles con DHCP de
  la instalación actual y pide confirmación antes de agregar una. La versión publicada 2.7.0 todavía
  usa el diálogo anterior.
- El asistente advierte si un bloqueo puede impedir el acceso por Wi-Fi, incluso cuando ya hay un
  permiso compatible. Conserva las reglas de Windows.

## GV Deck 2.7.0 para Windows y 2.7.1 para Android

- Windows incorpora el asistente USB y Wi-Fi, la búsqueda por categoría y el arrastre de
  aplicaciones con vista previa y confirmación. Estas mejoras se prepararon durante el ciclo 2.6.
- Vivo reúne gráficos, tareas, clima opcional, multimedia y espectro de la salida de Windows. La
  revisión de audio aísla el acceso al volumen mientras está activa la captura.
- Android conserva tareas y tamaños. Desde 2.7.1, al volver de los ajustes de red recupera la
  carpeta de la sesión sin repetir pulsaciones. El espectro se detiene al salir de Widgets o
  bloquear.
- Consultá la [guía de actualización](personal/UPGRADE.md) y el
  [estado de las pruebas](personal/docs/roadmap.md). Android requiere una actualización con la misma
  firma para conservar la vinculación.

## GV Deck 2.5.0

En Windows se admiten actualizaciones desde 1.6.0 hasta 2.4.0. Antes de instalar, cerrá GV Deck
desde **Ayuda → Salir de GV Deck** y guardá una copia de tus perfiles.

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
