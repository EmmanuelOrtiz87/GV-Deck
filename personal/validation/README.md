# Validación de GV Deck

## Windows 2.7.1

Usá una cuenta de laboratorio y perfiles de prueba. Compará los archivos de perfiles antes y después
de actualizar. Probá la instalación inicial, la actualización desde 2.7.0 y la reversión con
`/RESTORE`. Verificá el arranque desde la cuenta de destino con su perfil cargado y sin otra
instancia abierta.

En una VM aislada con Wi-Fi virtual, cancelá UAC y comprobá que no haya una regla nueva. Aceptá la
segunda solicitud en el perfil privado y verificá el alcance inalámbrico TCP 8294. Renová la
concesión dentro de la subred y luego en otra subred. Comprobá que se reutilice el permiso privado.
Verificá también la advertencia ante un bloqueo público. La
[guía de uso](../docs/uso.md#firewall-y-dhcp) describe la comprobación adicional en el teléfono.

## Prueba histórica de los botones locales

Consultá los [comandos de verificación](../docs/tecnico.md#verificación-reproducible) y ejecutá la
prueba del perfil desde la raíz de GV Deck. El perfil se lee en memoria. No guardes una copia en el
proyecto.

Activá `GVDECK_VALIDATE_LOCAL` solo para esa prueba. En PowerShell, usá una terminal nueva y cerrala
al terminar para descartar el cambio de entorno.

Se esperan 25 pruebas aprobadas, sin omisiones. Sin activación explícita se omite la lectura local.
El conjunto supone un perfil con dos carpetas y 25 botones distintos, cada uno con una acción de
pulsación corta. Si se cambia la estructura, revisar las expectativas antes de modificar la prueba.

Cada caso entrega la configuración del botón a FlowExecutor y usa las definiciones reales de las
acciones. Se sustituyen el teclado, el audio y la apertura de aplicaciones y sitios con servicios en
memoria. El registro solo contiene las acciones previstas, entre ellas el recorrido de ventanas. La
prueba comprueba la orden recibida por cada servicio. También comprueba que los ejecutables y los
directorios de trabajo existan, y que la URL use HTTP o HTTPS. Quedan fuera el gesto desde Android,
la disponibilidad del sitio, el arranque de los programas y el efecto real en Windows.
