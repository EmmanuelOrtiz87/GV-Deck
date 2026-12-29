# GV Deck · Guía de uso

## Paneles de 2.7

**Windows 2.7.1.** Esta actualización incluye las correcciones de audio y firewall. Conservá la
aplicación de Android y la vinculación existentes.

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

En el Estudio, seleccioná **Indicador de la tecla** y elegí **Disco del sistema**, **Red · entrada**
o **Red · salida**. Para conservar el indicador definido en el teléfono, dejá **Usar ajuste local**.
El valor **Ocultar** sigue ocultando el indicador.

El disco muestra el porcentaje ocupado del volumen de Windows. La red suma el tráfico de las
interfaces Ethernet y Wi-Fi activas en megabits por segundo, incluido el tráfico local. Después de
un cambio de conexión hacen falta dos lecturas. Una raya indica que falta una medición.

Los gráficos guardan hasta 30 lecturas en memoria. El panel Vivo descarta datos sin actualizar
después de 12 segundos y el mezclador después de 16. La escala de red se adapta al tráfico visible.
Para recibir las nuevas mediciones se necesita también el host de 2.7.

## Configuración en Windows

### Crear una carpeta con tres teclas

En una grilla editable, elegí **Nueva carpeta → Plantilla**. Revisá los atajos y, si querés, escribí
otro nombre. **Crear** usa tres celdas libres de la nueva carpeta y respeta las teclas fijadas. Si
no hay espacio suficiente, no se guarda ninguna tecla. **Cancelar** descarta la vista previa. **Sin
plantilla** conserva la creación habitual.

- **Edición** copia, pega y deshace. Revisá qué ventana está activa antes de pulsar.
- **Navegador** enfoca la dirección, abre una pestaña y recupera la última cerrada.
- **VS Code** busca archivos, abre la paleta de comandos y busca texto en el proyecto.
- **Multimedia** retrocede, alterna reproducción y pausa o avanza una pista.

Los tres botones son independientes. Necesitan la integración de teclado disponible y usan los
atajos predeterminados de Windows. La plantilla no concede permisos ni inicia aplicaciones.

### Guardar acciones frecuentes

Marcá la estrella de una acción y abrí **Favoritos**. Buscá por nombre, categoría, descripción o
identificador de integración. Volvé a pulsar la estrella para quitarla. La lista se guarda en el
editor local y es común a sus perfiles. Para ver las demás acciones, elegí todas las fuentes.

En **Vincular teléfono → Usar navegador** podés consultar los requisitos del paquete web opcional.

### Crear un botón desde el Explorador

Si no aparece un icono, comprobá el nombre y la ruta. Podés crear la tecla solo con el nombre.

1. Abrí una botonera editable en la grilla de Windows. Arrastrá un único archivo `.exe` de un disco
   local a una celda libre. Si el escritorio contiene un acceso directo, usá **Abrir la ubicación
   del archivo** para buscar el ejecutable original.
2. Verificá la ruta, la fila y la columna. El nombre sale del archivo sin su extensión. Si el
   programa tiene un icono compatible, GV Deck lo incorpora. Si falla la extracción, podés
   personalizar el botón después.
3. Elegí **Crear botón** para guardar una tecla de 1 × 1 o **Cancelar** para salir sin cambios. La
   aplicación solo se abre al usar la tecla. **Iniciar o enfocar** recupera la ventana si ya está
   abierta.

Si la carpeta cambia o la celda se ocupa durante la revisión, repetí el arrastre en una celda libre.
Los scripts, accesos directos, archivos de red y lotes quedan fuera de esta opción.

### Vincular teléfono

El asistente muestra el estado del servidor y las opciones para Android. Abrirlo no genera un
código, no inicia una conexión USB y no modifica el firewall. Si ya ves el tablero, conservá el
vínculo actual.

- **Por cable.** Conectá un cable de datos, desbloqueá el teléfono y autorizá la depuración USB solo
  en tu PC. Elegí **Conectar USB**. Podés cancelar el intento. Cuando se verifique el túnel, tocá
  **USB** en Android. Si pide vinculación, elegí **Ver QR USB**. Para pausar la reconexión
  automática, desmarcá **Reconectar USB** en la barra principal.
- **Por Wi-Fi.** Conectá ambos equipos a la misma red privada. Si ya vinculaste la PC, tocá
  **Buscar** en Android. Para la primera vinculación, elegí **Ver QR Wi-Fi** y comprobá la dirección
  antes de aceptar. Usá **Configurar Wi-Fi** solo para cambiar el acceso inalámbrico. El cambio
  requiere volver a abrir GV Deck.

Si la dirección cambia o vence el código, cerrá el QR y pedí otro del mismo tipo. Un túnel preparado
todavía requiere abrir el panel en el teléfono.

### Firewall y DHCP

En Windows 2.7.1, con Wi-Fi activado, abrí **Vincular teléfono → Firewall**. La comprobación lee el
perfil del adaptador inalámbrico y busca una regla de entrada para GVDeckHost.exe en la ruta actual,
TCP 8294. Si hace falta una regla, revisá el alcance y aceptá solo en una red de confianza. Windows
pedirá autorización de administrador. El asistente conserva las reglas anteriores, incluidas las que
pudieran ser más amplias.

- **Privada.** Windows actualiza LocalSubnet cuando cambia la red. La regla se aplica a las redes
  Wi-Fi privadas. Conservá DHCP en ambos equipos.
- **Pública.** Solo para una red doméstica de confianza clasificada como pública. El permiso se
  limita a la subred IPv4 actual para origen y destino, con prefijos /24 a /30. Alcanza también
  otras redes públicas inalámbricas con la misma numeración. Si cambia la subred, volvé a revisar el
  permiso. En redes compartidas usá USB.
- **Dominio, varias direcciones Wi-Fi o red sin identificar.** El asistente evita crear reglas.
  Consultá al administrador o usá USB. Los equipos deben poder comunicarse entre sí.

Si cambia la dirección de la PC, tocá **Buscar** en Android. La vinculación sigue siendo
obligatoria. Una regla existente no garantiza que el router permita el descubrimiento o que no haya
bloqueos. Para revertir el permiso, abrí el firewall avanzado de Windows y deshabilitá solo la regla
nueva **GV Deck Wi-Fi DHCP 8294** tras verificar ruta, perfil y alcance. Desactivar Wi-Fi en el
editor detiene el acceso inalámbrico al reiniciar y conserva los permisos de Windows.

Si rechazás el aviso de administrador, el asistente no agrega el permiso. Si aparece una advertencia
de bloqueo, consultá al administrador antes de cambiar reglas o usá USB.

Después de actualizar, comprobá que Windows muestre **1 dispositivo conectado** si usás un solo
teléfono. Abrí una carpeta en Android y verificá que los valores de CPU y memoria cambien en
**Vivo**. Minimizá la app y volvé a Home. Si falta el tablero, probá **Buscar** antes de volver a
vincular el teléfono.

### Buscar y conectar

- **Buscar una acción.** En el selector, escribí palabras del nombre y la categoría en cualquier
  orden. Podés omitir las tildes. Si faltan resultados, revisá la categoría seleccionada.
- **Conectar USB.** Si falla el intento manual, seguí la indicación de Windows. Durante la
  reconexión automática, dejá el puntero sobre el estado de conexión para ver la sugerencia. Si hay
  varios teléfonos, dejá conectado por USB solo el que querés usar.

## Novedades de GV Deck 2.5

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
  Node 24 y un QR nuevo. Consultá personal/portable/README.md. El Estudio sin conexión sigue
  separado.

## Novedades de GV Deck 2.2

- **Reconexión automática.** En Ajustes, activá «Reconectar el tablero» y «Alternar Wi-Fi y USB al
  perder conexión». La vía elegida se mantiene mientras responda. Para USB hace falta el túnel de
  Windows. Para Wi-Fi usá una red local de confianza. Ambas vías requieren la misma PC vinculada. Si
  vence la sesión o cambia el certificado, revisá el vínculo. Los comandos no se reenvían.
- **Vivo → Controles.** El volumen de la salida predeterminada de Windows cambia al soltar la barra.
  El brillo solo afecta a GV Deck. Llevá el brillo a cero para seguir el ajuste del sistema.
- **Diseño → Automatizaciones.** Elegí el proceso, la botonera y, si querés, un brillo y un efecto
  temporales. Tocá «Asociar», volvé y aplicá o publicá el diseño. Al salir de la aplicación se
  recuperan los ajustes anteriores. La regla se evalúa con el tablero visible y no ejecuta teclas.

## Panel y conexión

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

- En Windows, asigná **Sistema → Ventana siguiente** y **Ventana anterior**. Cada pulsación avanza o
  retrocede en un orden estable. Se incluyen ventanas visibles con título del escritorio actual,
  incluidas las minimizadas. Se excluyen herramientas flotantes, ventanas ocultas, deshabilitadas y
  de otros escritorios. Windows puede impedir activar una ventana. Conservá **Win + Tab** para ver
  los demás escritorios. Los atajos Alt + Tab existentes siguen enviando el atajo de Windows hasta
  que los reemplaces.
- El rayo identifica las teclas autorizadas para ejecutar sin el aviso de la PC. En Android, mantené
  pulsado **Ajustes**, activá o desactivá **Mostrar rayo en teclas autorizadas** y tocá **Listo**.
  Se guarda al cambiarlo. Por defecto está oculto. **Revocar** retira permisos.
- Para evitar toques accidentales, mantené pulsada una tecla y elegí **Pedir doble toque**. Tocá dos
  veces en medio segundo. Esto conserva la autorización de la acción y la comprobación del título
  para cerrar. La pulsación larga sigue abriendo el editor.
- **Diseño** ofrece dieciséis temas locales. Seleccioná una tecla, tocá **Copiar estilo**, elegí
  otra y tocá **Pegar estilo**. En Windows también podés arrastrar el estilo entre teclas. Las
  acciones permanecen en su lugar. **Deshacer** y **Rehacer** conservan hasta 16 pasos en la sesión.
- En el Estudio de Windows, el selector indica cuándo se recibió el diseño de cada móvil. Publicá
  los cambios antes de cambiar de dispositivo. La fecha corresponde al último envío del tablero y no
  garantiza que la conexión siga activa.

## Temas y biblioteca

Abrí **Diseño → Personalizar** en Windows o en el tablero de Android. Elegí uno de los dieciséis
temas y un acabado para los iconos. **Probar en el panel** modifica la simulación del alcance
seleccionado. Confirmá con **Aplicar** en Android o **Publicar al móvil** en Windows. Las
excepciones por tecla y carpeta siguen teniendo prioridad.

- **Biblioteca** guarda tus combinaciones en archivos privados `.gvstyle`. Pueden incluir fotos y
  asociaciones de aplicaciones. Guardá una copia antes de probar otro diseño.
- **Relieve**, **Neón** y **Pulso** usan los logos actuales. Ajustá el halo RGB y la animación al
  tocar desde **Iconos y logos**. El ajuste de movimiento reducido del panel desactiva la animación.
- En **Automatizaciones**, escribí el proceso de Windows, por ejemplo `code.exe`, elegí una botonera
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

El catálogo de temas viene incluido y funciona sin conexión externa. El administrador de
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
5. En la PC elegí **Publicar al móvil**. En Android tocá **Traer de Windows → Aplicar**. La
   recepción automática es opcional. **Biblioteca → Guardar como** crea un archivo `.gvstyle` de
   hasta 8 MB con imágenes y estilos del Estudio. Guardalo antes de reemplazar un diseño. **Abrir
   diseño** recupera ese archivo. Los ajustes de tecla y carpeta se asocian a sus identificadores.
   La biblioteca no copia acciones ni capturas. Mantené privados los archivos. La PC guarda el
   último intercambio por dispositivo en `%LOCALAPPDATA%\GVDeck\Studio`.

El catálogo de extensiones se administra en Windows. Lucide y Tabler son paquetes locales de iconos.
Usá **Explorar extensiones en línea** para abrir el catálogo opcional o **Solo recursos locales**
para volver. El relieve de los logos no requiere descargar paquetes.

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

En **Vincular teléfono**, usá **Configurar Wi-Fi** para activar o desactivar el acceso inalámbrico y
**Firewall** para revisar el permiso de entrada TCP 8294. En modo solo USB, el QR sirve
exclusivamente para el túnel local. Android Platform Tools se detecta en la ubicación habitual del
SDK de Windows o mediante ANDROID_HOME. La depuración USB requiere autorización en el teléfono.

En **Store** elegí Lucide (32 iconos) o Tabler (57 iconos). Ambos paquetes están incluidos y se
importan sin Internet. Consultá las licencias disponibles en la misma sección. El catálogo remoto es
opcional. Los complementos de otros fabricantes requieren integración propia.

El instalador de Windows incluye .NET y el servidor. Para usar USB, instalá Android Platform Tools y
autorizá la PC en el teléfono.

En Store podés instalar el paquete local de Lucide o importar iconos compatibles de otros catálogos.
Las extensiones de otros fabricantes requieren una integración propia.

Abrí Vivo para comprobar el transporte y la respuesta de la PC. Activá Controles desde la PC solo si
querés que Windows pueda ajustar la pantalla del teléfono mientras el panel esté visible.

En 1.9, vinculá el Samsung u otro Android con el QR de Windows. Wi-Fi descubre la PC en la red local
y USB usa el túnel de ADB. Ambos verifican el certificado por HTTPS.

## Conexión en 1.9

Si Android rechaza un QR de Wi-Fi, comprobá que indique la dirección de la PC en tu red privada. En
el teléfono, `127.0.0.1` corresponde al propio teléfono. Volvé a generar el QR desde Windows.

Abrí GV Deck en Windows y elegí **Vincular teléfono**. En Android usá **Escanear QR** para asociar
la PC. El vínculo es local. No necesitás una cuenta.

- **Wi-Fi** busca la PC por mDNS en la misma red inalámbrica. Usá **Buscar** si cambia la dirección.
  Si el router aísla clientes o filtra multicast, probá un QR nuevo o USB.
- **USB** requiere depuración USB autorizada en esta PC y el túnel ADB de Windows en TCP 8294. Ambos
  modos usan el panel nativo y HTTPS. Si se renueva el certificado de la PC, repetí la vinculación.
- **Vivo** muestra el transporte y los datos de la PC. En **Diagnóstico** revisá el estado. Para
  compartir batería y habilitar los ajustes de pantalla desde Windows, activá **Controles desde la
  PC** y mantené el panel visible y el teléfono desbloqueado.
- En **Store** podés instalar 32 iconos Lucide y 57 de Tabler sin Internet. Los enlaces externos
  requieren descargar e importar paquetes de iconos compatibles. No instalan plugins de otros
  fabricantes.

Las indicaciones anteriores a 1.9 sobre Clásico, IP fija o USB en 8293 corresponden a versiones
históricas.

## Comprobar si el panel está listo

Antes de usar un atajo durante una presentación, probalo con la PC despierta. Asigná a un botón la
apertura de la calculadora, compartí el diseño desde Windows y aplicalo en Android. Tocá el botón en
el teléfono y comprobá que la calculadora se abra en la PC.

Si cambió la red, conectá ambos dispositivos a la misma red de confianza y tocá **Buscar**.

## Vinculación por Wi-Fi

1. Conectá la PC y el teléfono a la misma red Wi-Fi privada.
2. En Windows, abrí **Vincular teléfono**. Si Wi-Fi está desactivado, usá **Configurar Wi-Fi**,
   elegí Ayuda → Salir de GV Deck y volvé a abrirlo.
3. Volvé a **Vincular teléfono**. Elegí **Ver QR Wi-Fi**. En el APK general tocá **Escanear QR** y
   confirmá la dirección que muestra tu PC. Se abre el panel nativo. Si el código venció, generá
   otro.
4. Si cambia una IP, esperá la reconexión o tocá Buscar. Revisá que la red permita la comunicación
   entre dispositivos y que Windows permita GV Deck en la red privada por TCP 8294.

El APK general no incluye datos de tu PC. Podés usar el panel nativo por USB con ADB. **Reconectar
USB** se habilita después de conectar el teléfono por cable y solo durante esa sesión.

## Versión 1.3

**Ajustes → Agregar widget de PC.** Aceptá la ubicación en Android, elegí Mostrar y tocá el widget
para abrir Vivo. El contador indica la antigüedad de la última lectura de CPU y RAM. Ocultar vuelve
a proteger los datos.

**Diseño → Diseño por aplicación.** Elegí tema, columnas y movimiento antes de entrar. Revisá el
proceso sugerido o escribí un nombre como chrome.exe. Tocá Vincular. Cuando otra app ocupe el primer
plano se recupera el diseño general, salvo que tenga su propia regla. Para quitar una regla, tocá su
nombre y confirmá. Guardar bajo una regla activa modifica solo ese diseño. Para cambiar de carpeta
usá [Activación automática](contexto.md).

**Mantené pulsada una tecla.** Probá los bordes, las insignias, el ancho y la animación Ascenso en
la muestra. Cancelar conserva el diseño previo.

## Versión 1.2

**Teclas con datos de la PC.** En Panel nativo · Wi-Fi, mantené pulsada una tecla. En Indicador
elegí CPU, RAM, batería de la PC o volumen. Confirmá para ver el valor sobre el botón. Elegí Ninguno
para quitarlo. El color naranja avisa cuando CPU o RAM alcanzan el 85 % o cuando la batería baja al
20 %. Un guion significa que falta la lectura.

**Probá un diseño.** Tocá Diseño y elegí Pulso, Aqua, Ocaso o Luz. Ajustá las columnas o el
movimiento y revisá la muestra antes de guardar. Cancelar conserva tu diseño. Después de guardar un
cambio, Anterior permite recuperar el conjunto previo. El orden y las opciones de cada tecla se
conservan.

## Versión 1.1

**Ordená sin ejecutar.** En **Panel nativo · Wi-Fi**, entrá en **Diseño → Ordenar**. Arrastrá una
tecla sobre otra o tocá las dos para intercambiarlas. Guardá o cancelá. Fuera del modo de orden,
mantené pulsada una tecla para cambiar su ancho, degradado, opacidad o animación.

**Consultá tu PC.** Entrá en **Vivo** y tocá un indicador para ampliarlo. Volvé a tocarlo para
recuperar el conjunto. Un guion indica que no hay lectura disponible.

**Revisá la conexión.** Abrí **Diagnóstico**. El tiempo en milisegundos incluye la consulta HTTPS
completa al servidor. USB indica si responde el puerto local del túnel. Wake-on-LAN registra el
resultado del envío, sin garantizar que la computadora haya despertado. NFC es experimental. El
teléfono muestra el estado del adaptador y la fecha de la última lectura compatible. No necesitás
activarlo para usar el panel.

**Actualizá desde Windows.** Abrí **Ayuda → Actualizaciones de GV Deck**. Usá GitHub CLI con una
cuenta con acceso a GitHub. Podés activar la búsqueda al iniciar. Guardá tus cambios antes de
confirmar una instalación. Para Android, conectá por USB un solo teléfono autorizado. Consultá las
notas de tu versión y la [guía de recuperación en Windows](../UPGRADE.md).

## Versión 1.0

En **Conexión**, elegí **Panel nativo · Wi-Fi**. Deslizá hacia la izquierda para ir a la carpeta
siguiente y hacia la derecha para volver. Abrí **Diseño** y probá Pulso, Aqua, Ocaso o Luz. Elegí
columnas automáticas o de 3 a 6 según el ancho y previsualizá la animación.

Mantené pulsado un acceso verificado para habilitar **Un toque sin confirmar**. El rayo indica
ejecución directa. Para volver a pedir confirmación, desmarcá esa opción. Si Windows cambia la
acción, el acceso pierde la autorización directa. Ante una respuesta incierta, verificá la PC antes
de repetir. Si la sesión venció, volvé a vincular desde Ajustes.

## Novedades de 0.9

**Panel nativo en el Samsung.** Desde el tablero, usá Atrás. En Conexión, desplazate hasta **Panel
nativo · Wi-Fi**. Tocá el nombre de la carpeta para cambiarla. Mantené pulsada una tecla para elegir
su tamaño, fondo y onda de color. Aceptá para guardar o restablecé el estilo de esa tecla. Un toque
corto solicita confirmación para ejecutar en la PC. El panel nativo admite los botones de pulsación
corta.

**Widgets.** Mantené pulsada una zona libre del inicio de Android y elegí Widgets → GV Deck. Para 1
× 1 seleccioná una acción. Para 2 × 1 elegí primero la izquierda y después la derecha. Solo se
ofrecen las seis acciones verificadas de un toque. El widget 2 × 3 existente conserva sus accesos.

**Windows.** Abrí Ayuda → Activación automática para configurar cambios de carpeta o perfil según el
programa activo. En Ayuda → Estado, copias e historial podés consultar la sesión, actualizar los
datos o reconectar por USB si está disponible. Si no hay un horario, el botón Copia diaria permite
programar las 20:00 con confirmación. Revisá almacenamiento, retención y clave de recuperación en
Configuración antes de activarlo. Para restaurar, elegí la copia desde Configuración, verificá la
fecha y guardá los cambios pendientes antes de confirmar.

La X deja GV Deck en la bandeja de Windows. Doble clic en su icono para volver. Ayuda → Salir de GV
Deck desconecta el teléfono. Si ya vinculaste el equipo, abrí GV Deck en Android y tocá **Abrir
panel** para usar la última dirección guardada.

## Diseño y controles de 0.8

- **Windows.** Junto al perfil elegí Estudio, Luz o el tema del sistema. En modo edición, desplegá
  Carpetas y elegí la fila y la columna en el inspector. También podés seleccionar con Ctrl + clic.
  Revisá el ícono y el tamaño antes de copiar o editar. El clic habitual en edición sigue abriendo
  el editor del botón.
- **Android.** Desde el tablero, usá Atrás para ver los ajustes nativos. Pulso, Luz y Sistema
  cambian estos ajustes y los widgets del inicio. En el tablero, el engranaje abre los ajustes del
  panel. En Pantalla elegí el modo oscuro para Pulso o el claro para Luz. La preferencia del panel
  es independiente de la portada y puede seguir a la PC.
- **Volumen de la PC.** Abrí los ajustes del tablero con la sesión conectada. Si hay una salida
  disponible, el deslizador muestra su volumen. Al soltarlo se envía el porcentaje elegido. No
  modifica el micrófono ni el silencio. Ante un error, volvé a abrir los ajustes para consultar el
  valor actual.
- **Actualización.** Si aparece la interfaz anterior en el teléfono, volvé a conectar por Wi-Fi para
  renovar la caché. Conservá la sesión. El instalador de Windows es para una instalación nueva y
  evita sobrescribir el programa existente.

## Efectos al pulsar

En el panel, tocá el engranaje y bajá hasta **Pantalla → Efecto al pulsar**. Elegí **Prisma** para
un destello multicolor, **Onda** para un anillo, **Halo** para iluminar el borde o **No** para
apagarlo. **Probar** muestra el efecto sin ejecutar una macro. La vibración se ajusta por separado.
Cada conexión guarda su elección. El modo de movimiento reducido del sistema desactiva la animación.

## Acciones rápidas y widget

En el Samsung, el widget de la segunda página controla aplicaciones de Windows. Para colocarlo desde
el lanzador de Samsung, poné el teléfono en vertical.

| Fila     | Izquierda    | Centro     | Derecha      |
| -------- | ------------ | ---------- | ------------ |
| Superior | 1 · WhatsApp | 2 · Codex  | 3 · OpenCode |
| Inferior | 4 · YouTube  | 5 · Chrome | 6 · Explorer |

Con el teléfono desbloqueado, tocá cualquiera de los seis íconos originales. GV Deck muestra
brevemente el nombre y envía la acción por Wi-Fi. La aceptación de la solicitud no garantiza que la
aplicación haya terminado de abrirse. Si no hay respuesta, comprobá Windows antes de repetir. Si el
lanzador abre el panel en vez del acceso, abrí GV Deck una vez y volvé al inicio para actualizar las
teclas.

Si editás el botón en Windows, incluso su aspecto, se invalida la firma de esa configuración.
Reasignalo para usarlo con confirmación o regenerá el APK personal tras revisar el cambio.

### Cambiar una asignación

1. En ajustes de Android de GV Deck, tocá **Acciones rápidas** y elegí una de las seis posiciones.
2. Tocá **Asignar botón o script**. La app abre la conexión Wi-Fi de esta PC. Elegí la carpeta, la
   fila y la columna contando desde 1, o un script sin parámetros. Poné un nombre breve y aceptá.
3. Volvé con Atrás y elegí **Acciones rápidas → Agregar widget al inicio**. Si el lanzador lo
   requiere, buscá **GV Deck · 2 × 3** en Widgets. Todas las copias comparten los seis accesos.
4. Las asignaciones manuales requieren confirmación. Tocá la tecla reasignada. Revisá el nombre y la
   ubicación antes de pulsar **Ejecutar**. Si cambiaste la macro en Windows, revisá también qué
   hace. **Quitar del widget** borra la asignación local.

Para Tasker o MacroDroid, elegí **Copiar enlace** en la posición y configurá una acción de abrir URI
o enviar intent con acción `android.intent.action.VIEW`, paquete `app.gentlevanguard.deck` y datos
`gvdeck://action/1` a `gvdeck://action/6`. El enlace sigue la posición si la reasignás. Android
puede exigir abrir la app desde una notificación. También admite etiquetas NDEF con estas URI. El
teléfono debe estar desbloqueado. Siempre se pide confirmación. Si no llega respuesta, verificá el
resultado en Windows antes de repetir.

## Encender la PC

En la misma red Wi-Fi, tocá **Encender PC → Enviar**. Esperá el arranque y abrí **Wi-Fi**. La señal
enviada solo confirma el envío. La placa, el firmware, el estado de energía y la red deben admitir
la activación. En redes inalámbricas se requiere Wake on Wireless LAN. La PC también debe iniciar GV
Deck.

## Primera conexión por Wi-Fi

Para usar la cámara, pulsá **Vincular teléfono** en Windows y **Ver QR Wi-Fi**. En la pantalla
inicial de GV Deck en Android tocá **Escanear QR**, autorizá la cámara, apuntá al código temporal y
confirmá la dirección. Usá únicamente el QR de tu propia pantalla. Si ya ves tus botones, conservá
la sesión. El QR de diagnóstico solo verifica la cámara.

### Alternativa manual

1. Conectá el teléfono y la PC a la misma red de confianza. En la barra superior de Windows, buscá
   la dirección de Wi-Fi con el puerto 8294.
2. En Android, tocá **Wi-Fi**. Si el botón no aparece, escribí la dirección de la barra con el
   prefijo **https://** y tocá **Abrir panel**.
3. Si aparece la pantalla de ingreso, pulsá **Vincular teléfono** en Windows y **Ver QR Wi-Fi**.
   Escribí los seis dígitos en **Pairing code** y tocá **Sign in** en el teléfono.
4. Esperá a que aparezcan tus botones. En Windows, verificá que la barra indique un dispositivo
   conectado. El estado puede tardar unos segundos en actualizarse.

El código sirve una sola vez. El contador muestra cuánto tiempo queda. Si vence, cerrá el cuadro y
volvé a pulsar **Vincular teléfono**. No compartas el código ni capturas donde se vea.

## Conexión por cable

1. Usá un cable de datos. Desbloqueá el teléfono y activá la depuración USB en las opciones de
   desarrollador. Autorizá únicamente tu PC.
2. En Windows, pulsá **Conectar USB**. Esperá el aviso **Túnel USB creado**.
3. En Android, tocá **USB**. El destino del túnel es **https://127.0.0.1:8294**.
4. Si te pide un código, elegí **Ayuda → Vincular por QR USB** o **Ver QR USB** en el asistente. USB
   y Wi-Fi comparten el vínculo con la misma PC.

Una vez conectado, marcá **Reconectar** debajo de **Conectar USB** para recuperar el túnel si se
corta. Solo funciona con ese teléfono durante esta sesión de Windows. Desmarcar la casilla pausa los
intentos y conserva la conexión. Al reiniciar GV Deck, volvé a conectar manualmente. Podés
desactivar la depuración USB cuando dejes de usar este modo.

## Reconectar y cambiar de destino

- Si se interrumpe la conexión, dejá abierto el panel. Al volver el servidor, Android intenta
  recuperar la sesión. Esperá a que vuelvan los botones antes de pulsar. Si caducó la sesión, usá el
  código de vinculación.
- **Reintentar al abrir** cubre las fallas de red al cargar la página inicial. **Ajustes** cancela
  el intento. Una vez cargado el cliente, su propia reconexión funciona de forma independiente.
- Para ir directo al panel de la PC configurada al abrir la app desde el lanzador, activá **Abrir
  Wi-Fi al iniciar**. Con **Atrás** volvés a los ajustes.
- Para elegir otro destino, deslizá horizontalmente sobre el título **Conexión**. Revisá la
  dirección y pulsá **Abrir panel**. Para guardar una dirección, escribí una URL HTTPS privada con
  puerto, tocá **Conexión** y elegí **Guardar HTTPS**. Se conservan las seis más recientes además de
  Wi-Fi y USB. Solo usá servidores de confianza.
- Al cambiar entre USB y Wi-Fi, Windows puede contar las dos sesiones durante 15 segundos más el
  tiempo de actualización de la barra. La reconexión mantiene la identidad de la PC aunque cambie su
  IP.

## Usar y editar el panel

- Para probar la navegación sin ejecutar acciones, deslizá el dedo sobre una franja libre arriba o
  abajo de los botones. Hacia la izquierda avanzás a la carpeta siguiente del mismo nivel y hacia la
  derecha volvés. Hacia arriba avanzás al siguiente perfil y hacia abajo volvés al anterior. También
  podés cambiar de perfil con dos dedos en horizontal. Evitá los botones. Si hay un único perfil,
  aparece un aviso. Podés desactivar ambos gestos en **Ajustes → Pantalla → Gestos de navegación**
  dentro del panel de cada conexión.
- Antes de probar un atajo de teclado, poné en primer plano la aplicación correcta en Windows. Las
  pulsaciones pueden modificar lo que estés editando.
- Para cambiar una acción, abrí el perfil en el editor de Windows, elegí la carpeta y el botón,
  revisá su acción y guardá los cambios. Comprobá el resultado en el teléfono.
- Para volver a la configuración de Android, usá **Atrás**. Si las barras están ocultas, deslizá
  desde el borde de la pantalla para mostrarlas.

## Pantalla y accesos rápidos

**Brillo de GV Deck** afecta solo a esta aplicación. Llevá el deslizador al extremo izquierdo para
volver al brillo del sistema. **Mantener pantalla encendida** evita que la pantalla se apague
mientras el panel está abierto. Desactivá **Pantalla completa** si preferís ver las barras de
Android. Volvé a abrir el panel para aplicar estas opciones.

En Android 13 o posterior, tocá **Agregar mosaico de ajustes rápidos** y confirmá en el sistema.
También podés agregar **GV Deck** desde la edición de ajustes rápidos de Android. Para usar la
última conexión, mantené presionado el icono de la app, elegí **Abrir panel** y confirmá la
dirección.

Los accesos directos del icono incluyen **Wi-Fi**, **USB**, **Abrir panel** y **Ajustes**. Las
etiquetas NFC pueden usar gvdeck://wifi, gvdeck://usb, gvdeck://open o gvdeck://settings. Los
enlaces de conexión piden confirmación y no ejecutan acciones.

## Controles desde la PC

Activá **Controles desde la PC** en Android y abrí el panel por la conexión Wi-Fi configurada. Dejá
GV Deck visible y el teléfono desbloqueado. En Windows, pulsá **Pantalla** para consultar batería,
carga, orientación y brillo de la ventana, ajustar ese brillo, cambiar la orientación y solicitar
una vibración breve. Para dejar de compartir esos datos y recibir órdenes, desmarcá la opción. El
panel funciona sin activarla. Si después de actualizar Windows no detecta el teléfono en
**Pantalla**, usá Atrás en Android y volvé a abrir **Wi-Fi**.

## Si algo falla

**La PC dice “Servidor activo · Sin dispositivos”.** El servidor está listo. Abrí el panel en el
teléfono y completá la vinculación si se solicita. Si el texto de la barra aparece cortado, mantené
el puntero sobre él.

**No puedo vincular.** Esperá a que termine el inicio de Windows. Si el botón sigue inactivo o no
hay código disponible, revisá el mensaje de la barra y reiniciá GV Deck en la PC. Esto interrumpe
las conexiones activas.

**Wi-Fi inactivo o búsqueda sin resultados.** Compará la IP de la PC con la que figura en Android.
Si Windows muestra una dirección válida, probá ingresarla manualmente con HTTPS y el puerto 8294. La
búsqueda depende de que la red permita detectar equipos. Si la red bloquea el descubrimiento, usá
USB o escaneá un QR nuevo.

**El certificado no se puede verificar.** No ignores el aviso. Si renovaste el certificado, volvé a
vincular la PC mediante el QR que muestra GV Deck en Windows. No desactives el firewall.

**USB no conecta.** “Puerto USB disponible” indica que la PC está preparada. Revisá el cable, la
autorización de depuración y que haya un solo teléfono conectado por USB. Si Windows menciona
ANDROID_HOME, revisá la instalación del SDK y de ADB en la PC. Repetí **Conectar USB** y tocá
**Reintentar** en Android.

**El panel aparece, pero un botón no responde.** Comprobá qué perfil está asignado a esa conexión,
la aplicación que tiene el foco y la ruta del programa. Si falla una integración, revisá sus
credenciales dentro de GV Deck.

**Necesito volver a vincular desde cero.** Usá **Borrar sesión local** y confirmá solo si querés
quitar las sesiones y preferencias de GV Deck de ese teléfono. Tendrás que volver a vincular cada
conexión. Tus perfiles en Windows se conservan.

## Aspecto y accesos de la versión 0.5

El ícono Panel identifica la aplicación en ambos equipos. En el editor, el cian señala la acción
principal y el violeta destaca los controles secundarios. Las preferencias personalizadas y los
iconos del perfil se conservan. El mosaico de ajustes rápidos abre la configuración del teléfono.
Para volver al panel, tocá **Wi-Fi** o **USB** según la conexión que estés usando.

## Novedades de 0.6

En Android elegí **Giro del panel** y **Tema de ajustes**. Para atenuar el panel elegí un intervalo
y un nivel de brillo. El primer toque recupera la imagen sin pulsar botones. En **Ajustes →
Pantalla** del panel podés probar la vibración. Para agregar el widget mantené presionada una zona
libre del inicio de Android y buscá GV Deck en Widgets.

Para conservar la conexión al cambiar de app, activá **Conexión en segundo plano**, permití las
notificaciones y abrí Wi-Fi de esta PC o USB. Tocá la notificación para volver o **Detener** para
cerrar el panel. Para desactivar esta función en futuras conexiones apagá el interruptor. Android
puede cerrar la actividad para recuperar recursos.

## GV Deck 1.4 · Diseño y actividad

En Windows abrí **Diseño**, elegí Desarrollo, Productividad, Reuniones o Entretenimiento y ajustá
tema, columnas y movimiento. La muestra usa símbolos ilustrativos. **Compartir con Android** deja el
último diseño disponible para los teléfonos vinculados a esa PC.

En el panel nativo abrí **Diseño → Traer de Windows**. Revisá la vista previa. **Aplicar** aplica el
diseño a la regla de aplicación activa o al panel base si no hay regla. **Cancelar** conserva tu
configuración. También podés elegir cualquiera de los cuatro perfiles en el teléfono. El ancho
limita las columnas y los efectos particulares de cada tecla se conservan. Los perfiles son visuales
y no cambian acciones.

En **Ajustes → Conexión → Actualización del widget de PC**, elegí 15, 30 o 60 minutos para consultar
la PC por Wi-Fi con batería suficiente. Android puede demorar la lectura. La edad del dato figura
junto al valor. Ocultá todas las lecturas para suspender la tarea o elegí **Solo con el panel** para
desactivarla.

En **Vivo → Multimedia** podés controlar el reproductor conectado. La disponibilidad de carátulas y
otros destinos depende del proveedor. Confirmá el cambio de destino antes de transferir la
reproducción.

## Si Windows bloquea la conexión

Abrí **Vincular teléfono → Firewall** para revisar los posibles bloqueos. Aunque haya un permiso,
una regla de bloqueo puede tener prioridad. Consultá al administrador o usá USB. Para comprobar la
conexión inalámbrica, tocá **Buscar** en Android.
