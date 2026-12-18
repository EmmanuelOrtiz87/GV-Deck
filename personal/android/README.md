# GV Deck para Android

Cliente personal para Android 10 o posterior. Usa Android System WebView y el panel web del servidor. Muestra el perfil que el servidor asigne a este dispositivo. Companion y GV Deck tienen sesiones distintas.

## Conexión

- Por USB, la dirección inicial es `127.0.0.1:8293`. Requiere una redirección ADB activa al puerto HTTP del servidor. Conectá el cable y usá **Conectar USB** en GV Deck para Windows. El botón reserva el puerto 8293 sin sustituir otras redirecciones. Al terminar, `adb reverse --remove tcp:8293` quita esa redirección.
- Por Wi-Fi, ingresá la IPv4 privada y el puerto o buscá equipos por mDNS. Verificá la dirección del equipo antes de aceptar. La búsqueda detecta anuncios HTTP de `_macrodeck._tcp` y puede fallar en redes con aislamiento de clientes.
- HTTP carece de cifrado. Preferí USB o HTTPS con un certificado de confianza para la IP. La app acepta puertos explícitos. Por defecto usa 8193 para HTTP y 8194 para HTTPS.
- Tocá **Abrir panel** y seguí el emparejamiento del servidor. Atrás vuelve al inicio. Para cambiar de servidor en la misma IP, borrá la sesión local antes de conectarte. Las cookies del navegador pueden compartirse entre puertos del mismo equipo.

## Compilación

Con Node 24, JDK 21, Android SDK Platform 34 y Build Tools 34.0.0 en ANDROID_HOME, ejecutá `node build.ts` desde esta carpeta. El proceso valida direcciones con pruebas JVM, genera el APK, verifica su firma y lo deja en `out/GV-Deck.apk`.

Guardá una copia privada y cifrada de `signing/` antes de retirar el worktree. Contiene la clave personal y su contraseña en archivos separados, excluidos de Git. Sin la misma firma Android exige desinstalar para cambiar de clave. Distribuí únicamente el APK.

## Alcance

Incluye pantalla completa, opción para mantener la pantalla encendida, idioma según el sistema (es/en/pt), última dirección y búsqueda mDNS. El servidor conserva la configuración del panel. No hay puente JavaScript nativo. Los filtros de navegación y recursos de WebView no equivalen a un firewall de red. Usá un servidor de confianza.

No implementa el motor nativo propietario, acciones de batería o brillo, NFC, intents, mosaicos de ajustes rápidos ni gestos propios de Companion. Verificá los controles en un equipo físico antes de cambiar de cliente.
