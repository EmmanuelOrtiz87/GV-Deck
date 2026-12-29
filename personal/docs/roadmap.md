# GV Deck · Plan de versiones 2.5 a 3.0

Actualizado el 28 de diciembre de 2026. Windows 2.7.1 se verificó localmente con Android 2.7.1.

## Windows 2.7.1

- [x] Probar instalación interactiva, actualización desde 2.7.0, reversión y reinstalación en VM.
- [x] Comprobar la cancelación y la aceptación de UAC al solicitar la regla de firewall.
- [x] Renovar DHCP dentro y fuera de la subred con WiFiCx en la VM. Verificar el bloqueo en perfil
      público y la reutilización del permiso privado sin duplicarlo.
- [x] Verificar la reconexión por Wi-Fi real con Android, las carpetas, Vivo y el regreso a Home.
- [ ] Si reaparece el tiempo de espera al ejecutar con otra cuenta, identificar la causa. Los cuatro
      intentos posteriores funcionaron.

La prueba de autonomía previa a la actualización registró tres puntos porcentuales de batería por
hora en Home y tres en Vivo. Falta repetir la medición con Windows 2.7.1. El cambio de IP se ensayó
en la VM. La prueba física conservó la red habitual.

### Migración anterior de Windows 2.5 a 2.7.0

- [x] Actualizar desde 2.5 conservando la vinculación, las dos carpetas y los 25 botones. Probar los
      15 controles de Home y los 10 de Escritorios con destinos reales.
- [x] Recuperar Escritorios después de interrumpir Wi-Fi durante diez segundos en Android 2.7.1.
- [x] Comprobar lecturas simultáneas durante 20 segundos de espectro y detenerlo manualmente.
      Bloquear el teléfono y verificar el retorno de métricas sin reactivar la captura.
- [x] Ensayar la reversión de Windows sobre una copia y comparar los 944 archivos restaurados.

## Qué queremos simplificar

Al abrir GV Deck por primera vez, la persona debería poder conectar el teléfono, preparar una tecla
y comprobar su resultado sin recorrer varios menús. Quien ya tiene una botonera debe encontrarla
intacta. El plan organiza el trabajo en cuatro áreas que pueden compartir el editor actual.

| Área             | Tarea principal                                          | Medida de éxito                             |
| ---------------- | -------------------------------------------------------- | ------------------------------------------- |
| Tableros         | Crear, ordenar y usar teclas y carpetas                  | Tiempo hasta la primera acción correcta     |
| Paneles          | Consultar información sin tocar la pantalla              | Datos vigentes y consumo en reposo          |
| Automatizaciones | Coordinar acciones y reaccionar a eventos                | Pasos completados una sola vez y en orden   |
| Biblioteca       | Encontrar y reutilizar acciones, diseños e integraciones | Búsquedas resueltas y tiempo de preparación |

## 2.5.x · Continuidad

Corregir primero pérdidas de diseño, permisos omitidos, acciones duplicadas y revinculaciones
innecesarias. Conservar editor, perfiles, carpetas, reglas por aplicación, macros, accesos Android,
Wake-on-LAN, audio por sesión, historial, copias, kits visuales y cliente web. El laboratorio usa
sus propios datos y puertos. Nunca usar el perfil personal como caso de prueba.

## 2.6 · Menos pasos para configurar el tablero

| Orden | Entrega                                              | Criterio de aceptación                                                                                                                                                            |
| ----- | ---------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1     | Diagnóstico USB y convivencia con otras herramientas | Identificar desconexión, autorización, ambigüedad y puerto ocupado. Conservar túneles ajenos y cancelar sin alertas.                                                              |
| 2     | Buscador del catálogo                                | Encontrar acciones por palabras de la etiqueta y categoría sin exigir tildes ni orden. Respetar filtros, permisos y acciones exclusivas de bucles.                                |
| 3     | Creación rápida en Windows                           | Soltar un ejecutable local en una celda libre propone nombre, icono e **Iniciar o enfocar**. Cancelar deja la grilla intacta. Nunca ejecutar durante la edición.                  |
| 4     | Conexión guiada                                      | Mostrar USB, QR Wi-Fi y navegador con requisitos, estado y siguiente paso. Recuperar solo el equipo autorizado, con opción de pausa.                                              |
| 5     | Plantillas iniciales y catálogo unificado            | Buscar favoritos y acciones de aplicaciones, teclado, ventanas, sistema, audio e integraciones. Previsualizar una plantilla y crear una carpeta nueva sin alterar las existentes. |

### Avance de la versión

- [x] Reunir USB y Wi-Fi en **Vincular teléfono** con indicaciones por estado, cancelación y código
      a pedido. Conservar los accesos directos. Verificar el diálogo con conexiones simuladas.
- [x] Incorporar **Favoritos** al catálogo y buscar también en la descripción y el identificador de
      integración. Conservar las restricciones de cada acción.
- [x] Previsualizar y crear Edición, Navegador, VS Code y Multimedia en una carpeta nueva. Verificar
      que se respetan las teclas fijadas y que una grilla insuficiente queda intacta.
- [x] Explicar la conexión web en el asistente y probar el cliente en Chromium y WebKit con datos
      simulados. El paquete web se inicia por separado.
- [x] Probar instalación, actualización desde 2.5 y reversión con archivos sintéticos en NSIS.
- [x] Actualizar una instalación completa de laboratorio de 2.5. Comparar todos los archivos con una
      instalación limpia de 2.6 y comprobar que la reversión recupera el contenido anterior. Repetir
      según [la guía de compilación](../HOST.md).
- [x] Compilar Android 2.6 en modo `--verify-only` con recursos genéricos y sin firma.
- [x] Generar los candidatos de escritorio, Android, Estudio y control web por separado del
      desarrollo de 2.7. Verificar que el APK general 2.6 utiliza la misma firma que el APK 2.5.
- [ ] Validar el recorrido con Android físico. Comprobar la edición de los atajos y su efecto en
      Windows.

- [x] En Windows, mostrar orientación al conectar por USB y al consultar el estado durante la
      reconexión. Probar con ADB simulado, incluidos los puertos 8294 y 8765.
- [x] En el selector de acciones, combinar palabras de la categoría y del nombre. Por ejemplo,
      «aplicacion sistema» encuentra «Abrir aplicación» dentro de «Sistema». Pruebas en español,
      inglés y portugués con filtros de categoría y restricciones de bucle.
- [x] Crear un botón desde un ejecutable local con nombre e icono automáticos, confirmación y
      protección de celdas ocupadas. Probar el paso de un archivo real por WebView2 en aislamiento.
- [x] Simular el arrastre de archivos reales con y sin icono mediante WebView2. Verificar nombre,
      destino, confirmación y cancelación en el diálogo aislado.
- [ ] Probar el gesto desde el Explorador en el editor empaquetado, con y sin icono. Comprobar que
      Android recibe la tecla y que una segunda pulsación recupera la ventana abierta.
- [ ] Probar en Android real con GV solo y con Xerife abierto. Comprobar que siguen disponibles
      ambos túneles después de desconectar el cable, reconectar y cambiar de transporte.
- [ ] Medir la creación del primer botón y la vinculación frente a 2.5, en el mismo equipo.

En la creación rápida, ampliar por etapas a accesos directos con destino verificable, carpetas,
documentos, sitios, imágenes y lotes con vista previa. Ante una celda ocupada, ofrecer otra o
cancelar. Si falla la extracción de iconos, permitir elegir uno local. Revisar comandos y argumentos
antes de guardar. Ningún archivo arrastrado obtiene permisos de ejecución automática.

## 2.7 · Paneles que siguen siendo útiles en reposo

### Primer bloque en desarrollo

- [x] Medir la ocupación del volumen de Windows y las tasas agregadas de entrada y salida de
      Ethernet y Wi-Fi a pedido. Descartar intervalos inválidos y reinicios de contadores.
- [x] Graficar hasta 30 lecturas en Vivo y en el mezclador. Mantener el historial en memoria.
      Integrar los tres indicadores nuevos en el Estudio y las teclas de Android, sin reasignar los
      valores de diseños anteriores.
- [x] Volver a abrir Android tras cerrarlo desde Recientes y comprobar la escala y una tarea
      marcada.

### Sensores y widgets

- [x] Incorporar la carga del motor de GPU más ocupado, la temperatura máxima que informa WDDM y la
      ocupación máxima de los otros volúmenes fijos. Mostrar una raya si falta la lectura.
- [ ] Contrastar la temperatura con un adaptador compatible y el máximo de discos con varios
      volúmenes físicos. Evaluar sensores de CPU cuando el fabricante identifique el origen.
- [x] Agregar al mezclador un reloj local y una cuenta regresiva ampliable con pausa y reinicio.
- [x] Atenuar el panel y rotar sus gráficos cada 15 segundos a pedido. Frenar al interactuar.
- [x] Ampliar cada widget y ajustar su escala en el panel compartido por Android y Control Web.
- [x] Mostrar título, artista y carátula de un reproductor conectado. Confirmar cada control.
- [x] Consultar el clima por ciudad con Open-Meteo, guardar tareas en Android y visualizar 16 bandas
      de la salida de Windows a pedido.
- [ ] Verificar en Android físico el consumo con audio real, el retorno desde segundo plano y la
      carátula de un reproductor vinculado. Las sesiones generales de Windows quedan fuera del
      selector. Probar además la reproducción de YouTube y evaluar un panel dedicado.
- [x] Agregar reloj y rotación de fecha, batería y transporte al reposo nativo. Conservar la
      atenuación anterior de forma predeterminada y consumir el primer toque.
- [x] Probar el espectro en Windows con silencio y un tono de 1 kHz por la salida WASAPI. Verificar
      por separado la señal sintética y el recorrido por el dispositivo de audio.
- [x] Siete plantillas visuales en el Estudio con indicadores de ejemplo y sin credenciales. Probar
      que se conserva la geometría de la tecla y se puede deshacer.
- [x] Seleccionar YouTube Music Desktop en el panel multimedia. Si el proveedor no está disponible,
      impedir que se envíe el comando al reproductor activo. La reproducción de video en el panel
      sigue pendiente.
- Validar el cliente web en teléfonos antiguos. Mantener confirmación para acciones sensibles y
  estudiar permisos revocables por dispositivo para las de bajo riesgo.

**Salida.** Comparar batería, memoria y tráfico con 2.5 durante una jornada. Comprobar orientación,
suspensión, pérdida de red y retorno sin acciones duplicadas. Probar OBS y Home Assistant en equipos
reales antes de ampliar permisos en 2.8.

## 2.8 · Automatización e integraciones

- Admitir macros con nombre, edición de pasos, condiciones, eventos, variables, cancelación visible
  y esperas por estado con tiempo máximo. Conservar las secuencias anteriores. Si OBS no arranca,
  detener el flujo antes de modificar el audio o iniciar una grabación.
- Ampliar escenas de OBS y luces de Home Assistant. Evaluar Spotify y Discord cuando el mezclador de
  Windows resulte insuficiente. Incorporar métricas sociales solo con consentimiento revocable.
- Ofrecer un panel de desarrollo con estado de Command Center, pruebas, Git y sesiones de IA según
  las fuentes disponibles. Omitir mensajes, claves y títulos de ventanas.
- Importar páginas de Xerife como carpetas nuevas. Mostrar equivalencias y omisiones antes de
  confirmar. Excluir credenciales, ajustes de conexión, comandos y permisos. Las macros compartidas
  llegan inactivas y se autorizan localmente por tecla.

**Salida.** Ensayar interrupción, reintento y revocación con datos sintéticos. Comparar perfiles
antes y después de una importación cancelada. Probar la recuperación ante un archivo incompleto.

## 3.0 · Varios equipos y audio remoto

- Vincular varias PC y teléfonos con perfiles independientes, destino visible y revocación por
  dispositivo. Verificar que una orden nunca llegue a otro equipo.
- Evaluar el teléfono como altavoz. Medir latencia y cortes por USB y Wi-Fi. Exigir consentimiento
  para capturar audio, señal visible durante la transmisión y restauración del volumen al terminar.
- Definir una biblioteca extensible de integraciones con permisos mínimos, compatibilidad de
  versiones y desinstalación limpia. Mantener una experiencia coherente en Windows, Android y web.
- Si el uso web en otro sistema supera dos sesiones semanales y hay un bloqueo reproducible, evaluar
  Linux en hardware real. Para macOS e iOS contemplar firma, permisos y Safari en equipos físicos
  antes de comprometer soporte.

## Validación y reversión de cada versión

1. Preparar en laboratorio un perfil sintético 5 × 3 con dos carpetas, teclas ampliadas, reglas,
   iconos y acciones autorizadas y restringidas. Conservar una copia inicial verificable.
2. Probar instalación limpia y actualización desde 2.5. Comparar identificadores, orden, tamaños,
   diseños, permisos y acciones. Ensayar restauración con una copia separada.
3. En diez jornadas registrar tiempo de preparación, repeticiones y minutos ahorrados. Hacer cinco
   cambios USB → Wi-Fi y cinco en sentido inverso. Anotar solo resultados y transporte.
4. Comparar el mismo recorrido antes y después. Si se pierde una acción, se duplica, cambia un
   permiso o se altera un perfil sin consentimiento, detener la entrega y volver al último artefacto
   verificado. Probar la reversión antes de distribuir.
5. Revisar el balance mensual de tiempo ahorrado y mantenimiento. Si una mejora agrega trabajo,
   simplificar el recorrido antes de extenderla.

## Referencias de producto

[Demostración de Xerife](https://www.youtube.com/watch?v=VEIT8F3DUa4) para la conexión y los
paneles, [Touch Portal](https://www.touch-portal.com/) para automatizaciones,
[PhoneBox](https://github.com/ersinkoc/phonebox) para telemetría y desarrollo,
[Stream Deck Mobile](https://www.elgato.com/us/en/s/stream-deck-mobile) para el catálogo y
[Nookdeck](https://github.com/howznguyen/nookdeck) para el acceso web.
