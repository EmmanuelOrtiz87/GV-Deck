# Validación de los botones locales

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
