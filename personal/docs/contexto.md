# Cambiar de perfil según la aplicación activa en Windows

Si querés ver tus herramientas de trabajo al entrar en un editor y recuperar el tablero anterior al
salir, usá **Activación automática**. La regla abre una carpeta en el dispositivo que elijas. Esa
carpeta puede pertenecer a otro perfil. Si creás dos carpetas de ejemplo, podés probarlo dentro del
perfil actual con **Inicio** y **Trabajo**.

## Configuración

1. Abrí la aplicación de Windows que querés detectar. Conectá el teléfono a GV Deck y dejá el
   tablero en pantalla.
2. En **Deck**, seleccioná el perfil de destino. En **Carpetas**, hacé clic derecho en la carpeta
   que querés mostrar y elegí **Activación automática… → Agregar regla**.
3. En **Aplicación**, buscá el programa en ejecución y elegilo de la lista. Si lo ingresás a mano en
   Windows, usá la ruta completa del archivo .exe. Una pestaña del navegador comparte aplicación con
   las demás.
4. En **Dispositivo**, elegí la sesión del teléfono que usás. Si Wi-Fi y USB aparecen como
   dispositivos distintos, agregá una regla para cada uno que quieras usar.
5. Marcá **Volver a la carpeta anterior cuando la aplicación pierda el foco** si querés que el
   cambio sea temporal. Esta casilla viene desmarcada.
6. Pulsá **Guardar**. La regla se guarda activa. Cambiá a otra ventana y volvé al programa elegido.

## Comprobación y reversión

Partí de **Inicio** con una regla hacia **Trabajo**. Al pasar al programa elegido, el teléfono
debería mostrar **Trabajo**. Al volver a otra ventana debería recuperar **Inicio** si activaste el
retorno. Para esta comprobación alcanza con mirar el panel. No hace falta pulsar teclas del tablero.

Si navegás manualmente, GV Deck respeta esa selección y cancela el retorno pendiente. Para pausar la
regla, volvé al menú de la carpeta de destino y apagá su interruptor. También podés editarla o
quitarla. Si la aplicación cambió de ubicación, volvé a elegirla de la lista. Evitá asignar la misma
aplicación a dos carpetas para el mismo dispositivo.

La detección usa la ventana activa de la sesión interactiva de Windows y la conexión de GV Deck.
Funciona sin instalar complementos ni habilitar accesibilidad en Android. El widget mantiene sus
accesos independientes.
