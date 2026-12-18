# GV Deck personal

## Uso diario

1. Abrí **GV Deck** desde Inicio o el escritorio de Windows. El editor debe quedar abierto mientras uses el panel. Podés minimizarlo.
2. Conectá el teléfono por USB a tu PC autorizada y elegí **Conectar USB** en el editor. Volvé a usar ese botón si reconectás el cable.
3. Abrí **GV Deck** en Android con la dirección `127.0.0.1:8293` y elegí **Abrir panel**. El enlace HTTP viaja por USB. Si pide código, elegí **Vincular teléfono** en Windows e introducí el código temporal en Android.
4. Deslizá horizontalmente sobre el espacio libre por encima o debajo de los botones para cambiar entre carpetas del mismo nivel. Hacia la izquierda avanza, hacia la derecha vuelve. Atrás abre la configuración de la aplicación.

La sesión de Windows, el perfil y la cuenta están en `%APPDATA%\GVDeck`. El inicio usa una conexión privada distinta del puerto del panel. No compartas ese puerto ni los archivos de claves. Para volver a Macro Deck, cerrá el editor GV Deck y abrí Companion con su conexión anterior. Las ediciones posteriores en cada producto son independientes.

## Qué se comprobó

- Servidor x64 y cliente web compilados juntos, editor WinForms, conexión USB real a Android 17 y APK firmado. La cuenta de GV Deck es independiente.
- Un perfil, dos carpetas, 22 acciones y sus iconos. La comparación verifica los archivos de los perfiles, paquetes de iconos, fuentes, datos de integración, scripts y automatizaciones. Excluye la caché regenerable. No se dispararon atajos ni aplicaciones para probarlos.
- El cliente Android usa WebView, pantalla completa, búsqueda mDNS y opción de mantener la pantalla encendida. El host se limita a la PC por defecto. La red Wi-Fi y las acciones exclusivas de Companion sobre el teléfono no están validadas. No se copiaron licencias, cuentas, emparejamientos ni credenciales al host nuevo.

## Mantenimiento

- Desde esta raíz, `node personal/migrate.ts verify` compara el origen con la copia actual. Tras editar un perfil es esperable que diverjan. El modo `init` es solo para la primera instalación con los programas cerrados. Crea una instantánea privada en `%LOCALAPPDATA%\GVDeckSnapshots` y rechaza un destino existente. No sincroniza cambios.
- Ejecutá `node --test personal/migrate.test.ts` para validar el rechazo de sobrescrituras con datos de prueba.
- Conservá de forma privada la carpeta `personal/android/signing` para firmar futuras actualizaciones. La firma y los archivos de usuario quedan fuera de Git.
- [Compilar Windows](HOST.md) · [Compilar Android](android/README.md)
