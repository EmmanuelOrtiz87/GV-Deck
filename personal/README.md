# GV Deck 1.5

Usá el panel clásico por USB con ADB o una conexión HTTPS de confianza. La compilación de
distribución omite la red, los certificados y los accesos personales del equipo de compilación. Para
usar QR, Vivo y el panel nativo por Wi-Fi, configurá tu PC y compilá localmente con
`node personal/android/build.ts --personal`. Conservá tu clave de firma para futuras
actualizaciones.

[Guía de uso](docs/uso.md) · [Alcance funcional](docs/funcional.md) ·
[Referencia técnica](docs/tecnico.md)

En **1.5**, entrá en **Panel nativo · Wi-Fi** y tocá **Diseño** para elegir tema, columnas y
animación. Mantené pulsada una tecla para personalizarla. Los seis accesos verificados permiten
activar **Un toque sin confirmar** por separado. En Windows, abrí **Ayuda → Estado, copias e
historial** para consultar la conexión y programar respaldos. La
[guía de activación automática](docs/contexto.md) explica el cambio de carpeta según la aplicación
activa.

Tocá **Vivo** para consultar la PC. Para actualizar, usá **Ayuda → Actualizaciones de GV Deck** en
Windows. La [guía de recuperación](UPGRADE.md) explica cómo volver a 1.4.

## Uso diario

1. Abrí **GV Deck** desde Inicio o el escritorio de Windows. El editor debe quedar abierto mientras
   uses el panel. Podés minimizarlo.
2. Para Wi-Fi, tocá **Wi-Fi** en Android. En la primera conexión, restaurá la ventana de GV Deck en
   Windows y pulsá **Vincular teléfono**. Escribí los seis dígitos en **Pairing code** y tocá **Sign
   in**. El código caduca a los 15 minutos y se consume al usarlo.
3. Para USB, conectá el cable a tu PC autorizada y elegí **Conectar USB** en el editor. Luego tocá
   **USB** en el teléfono. Marcá **Reconectar** para recuperar el túnel durante la sesión de
   Windows. Cada conexión guarda su propia sesión.
4. Deslizá horizontalmente sobre el espacio libre por encima o debajo de los botones para cambiar
   entre carpetas del mismo nivel. Hacia la izquierda avanza, hacia la derecha vuelve. El gesto
   vertical recorre perfiles. Atrás abre la configuración de la aplicación.

La sesión de Windows, el perfil y la cuenta están en `%APPDATA%\GVDeck`. El inicio usa una conexión
privada distinta del puerto del panel. No compartas ese puerto ni los archivos de claves. Para
volver a Macro Deck, cerrá el editor GV Deck y abrí Companion con su conexión anterior. Las
ediciones posteriores en cada producto son independientes.

## Qué se comprobó

- Servidor x64 y cliente web compilados juntos, editor WinForms, conexión USB real a Android 17 y
  APK firmado. La cuenta de GV Deck es independiente.
- Un perfil, dos carpetas, 22 acciones y sus iconos. [Las 22 pruebas](validation/README.md) ejecutan
  el motor de flujos y comparan las órdenes sin enviar pulsaciones ni ejecutar programas en Windows.
  Se verifican rutas, argumentos y directorios de trabajo.
- Se verificó una conexión HTTPS desde el teléfono con emparejamiento independiente de USB. El APK
  incluye [controles nativos](android/README.md) de batería, brillo, pantalla, mosaico, NFC y
  enlaces. La representación del panel usa WebView. El menú **Pantalla** requiere activar
  **Controles desde la PC** en Android. Si cambia la red, revisá la
  [configuración de Wi-Fi](HOST.md).

## Mantenimiento

- Desde esta raíz, `node personal/migrate.ts verify` compara el origen con la copia actual. Tras
  editar un perfil es esperable que diverjan. El modo `init` es solo para la primera instalación con
  los programas cerrados. Crea una instantánea privada en `%LOCALAPPDATA%\GVDeckSnapshots` y rechaza
  un destino existente. No sincroniza cambios.
- Ejecutá `node --test personal/migrate.test.ts` para validar el rechazo de sobrescrituras con datos
  de prueba.
- Conservá de forma privada la carpeta `personal/android/signing` para firmar futuras
  actualizaciones. La firma y los archivos de usuario quedan fuera de Git.
- [Compilar Windows](HOST.md) · [Compilar Android](android/README.md)
