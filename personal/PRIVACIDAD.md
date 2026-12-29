# Privacidad en GV Deck 2.7.1

## En tu PC y tu teléfono

Los perfiles, las acciones, las preferencias y las claves de vinculación permiten controlar la PC.
El teléfono conserva datos como la vinculación, el orden del tablero y sus estilos. No compartas
perfiles, respaldos, QR, enlaces temporales, registros sin revisar ni capturas que los muestren.

Al vincular por Wi-Fi o USB, los dispositivos intercambian el tablero, acciones y estados. En Vivo
se pueden consultar CPU, memoria y otros indicadores. El espectro opcional analiza la salida de
audio de Windows y transmite 16 niveles. Esa función no graba el audio ni usa el micrófono. La
cámara se usa para leer el QR. Vinculá solo dispositivos de confianza. Antes de habilitar USB,
comprobá qué equipo solicita depuración. El permiso de firewall requiere confirmación por separado.

## Servicios y conexiones externas

- **Clima**. Al pedirlo se envía la ciudad a [Open-Meteo](https://open-meteo.com/en/terms). Se usan
  las coordenadas del resultado. La consulta se conserva en memoria diez minutos. Para evitar el
  envío, no solicites el clima.
- **Actualizaciones**. La búsqueda manual o al inicio consulta
  [GitHub](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement)
  mediante GitHub CLI. La consulta al inicio está desactivada de fábrica. Podés desactivarla en
  Ayuda → Actualizaciones. Las credenciales de GitHub CLI permanecen en la PC. La descarga y la
  instalación requieren confirmación.
- **Integraciones y acciones**. Los servicios, plugins, enlaces, imágenes remotas y comandos que
  elijas pueden transmitir información a sus destinos. Revisá los permisos y condiciones de cada
  proveedor antes de habilitarlos. Quitá las integraciones que no uses.
- **Plataforma**. Windows y WebView2 tienen sus propias opciones de diagnóstico y actualización.
  Consultá la [privacidad de Microsoft](https://privacy.microsoft.com/privacystatement). Android y
  los servicios de tu dispositivo se rigen por sus propias opciones de privacidad.

Las solicitudes de red pueden revelar al destinatario la dirección IP y otros datos técnicos. La
conservación de esos registros depende del proveedor. Para dejar de compartir el tablero, revocá la
vinculación y cerrá el programa. Retirar Windows conserva los datos locales para poder recuperarlos.
Consultá la [guía de datos y recuperación](UPGRADE.md). Para consultas, usá el
[repositorio de GV Deck](https://github.com/EmmanuelOrtiz87/GV-Deck) sin publicar datos personales.
