# Validación de los botones locales

Desde la raíz del repositorio, en PowerShell con .NET SDK 10.0.405 disponible en PATH, ejecutar el
siguiente bloque. El perfil se lee en memoria desde el directorio habitual de GV Deck. No se guarda
una copia en el repositorio.

```powershell
$previous = $env:GVDECK_VALIDATE_LOCAL
try {
  $env:GVDECK_VALIDATE_LOCAL = '1'
  dotnet test host/tests/MacroDeckHost.Tests.UnitTests -c Release -p:BuildChannel=Production -p:Version=3.1.2 --filter FullyQualifiedName~GvDeckProfileTests
  if ($LASTEXITCODE -ne 0) { throw 'Revisar las pruebas del perfil' }
} finally {
  $env:GVDECK_VALIDATE_LOCAL = $previous
}
```

Se esperan 25 pruebas aprobadas, sin omisiones. Sin activación explícita se omite la lectura local.
El conjunto supone un perfil con dos carpetas y 25 botones distintos, cada uno con una acción de
pulsación corta. Si se cambia la estructura, revisar las expectativas antes de modificar la prueba.

Cada caso entrega la configuración del botón a FlowExecutor y usa las definiciones reales de las
acciones. Se sustituyen el teclado, el audio y la apertura de aplicaciones y sitios con servicios en
memoria. El registro solo contiene las acciones previstas, entre ellas el recorrido de ventanas. La
prueba comprueba la orden recibida por cada servicio. También comprueba que los ejecutables y los
directorios de trabajo existan, y que la URL use HTTP o HTTPS. Quedan fuera el gesto desde Android,
la disponibilidad del sitio, el arranque de los programas y el efecto real en Windows.
