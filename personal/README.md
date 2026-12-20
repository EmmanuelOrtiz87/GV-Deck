# GV Deck · Uso diario y diagnóstico

[Instalar y vincular por QR](../README.md#primeros-pasos) · [Guía de uso](docs/uso.md) ·
[Controles de Android](android/README.md) · [Referencia técnica](docs/tecnico.md)

## Antes de usar el panel

Abrí GV Deck en Windows y dejalo activo. Podés minimizarlo. En Android abrí **Vivo** y comprobá el
transporte. Volvé al tablero y probá una tecla con una acción que puedas observar.

| Síntoma                           | Qué revisar                                                                                                                                                    |
| --------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Cambió la IP de la PC             | En la misma red privada, esperá la reconexión o tocá **Buscar**. El descubrimiento usa mDNS. Si el router aísla los equipos, probá USB.                        |
| El teléfono carga pero no conecta | Usá un cable de datos y autorizá la depuración solo en una PC de confianza. Elegí **Conectar USB** en Windows. **Reconectar USB** dura hasta cerrar el editor. |
| El código venció                  | Generá otro QR para el transporte elegido. Si cambió el certificado, comprobá la identidad del equipo antes de volver a vincular.                              |
| La PC muestra un diseño anterior  | En Android tocá **Diseño → Enviar captura y diseño**. La captura se actualiza manualmente incluso con la sincronización activa.                                |
| Una tecla vuelve a pedir permiso  | Revisá si cambió la acción. Consultá [Un toque](../README.md#ejecución-con-un-toque) antes de habilitarla.                                                     |

## Botoneras y perfiles

En **Diseño → Perfiles por app** asociá un proceso con una botonera. Si necesitás las reglas del
editor por dispositivo, consultá [Activación automática](docs/contexto.md). Probá una regla por vez.
Para personalizar el tablero, seguí la [guía del Estudio visual](docs/uso.md#estudio-visual).

## Respaldo y pruebas

En **Ayuda → Estado, copias e historial** revisá los respaldos. Mantené privados los perfiles, las
claves y los archivos de diseño. Una exportación `.gvstyle` conserva estilos e imágenes. Para
recuperar acciones, conservá también el perfil de Windows.

En 2.1 se comprobó la sincronización en ambos sentidos y el cambio de botonera por aplicación con un
Samsung por Wi-Fi y USB. Las [pruebas de flujos](validation/README.md) comparan órdenes sin ejecutar
los programas. No sustituyen una prueba física de cada acción en la PC de destino.

## Mantenimiento

- Desde la raíz de GV-Deck, `node personal/migrate.ts verify` compara el origen con la copia actual.
  Tras editar un perfil es esperable que diverjan. El modo `init` es solo para la primera
  instalación con los programas cerrados. Crea una instantánea privada en
  `%LOCALAPPDATA%\GVDeckSnapshots` y rechaza un destino existente. No sincroniza cambios.
- Ejecutá `node --test personal/migrate.test.ts` para validar el rechazo de sobrescrituras con datos
  de prueba.
- Conservá de forma privada la carpeta `personal/android/signing` para firmar futuras
  actualizaciones. La firma y los archivos de usuario quedan fuera de Git.
- [Compilar Windows](HOST.md) · [Compilar Android](android/README.md)
