# GV Deck · Editor portátil de perfiles

La beta 2.2 permite organizar una copia local de un perfil JSON en una matriz de botones. El editor
usa Avalonia y .NET 10. Funciona sin iniciar un servidor ni ejecutar las acciones.

1. Elegí **Abrir perfil**. En Windows, los perfiles están en `%APPDATA%\GVDeck\data\profiles`.
2. Seleccioná una carpeta y una tecla. Tocá una posición vacía para moverla u otra tecla para
   intercambiarlas. La selección se cancela al pulsar de nuevo la misma tecla.
3. Usá **Deshacer** para revertir el último movimiento. Para abrir otro perfil, deshacé o guardá los
   cambios. Al cerrar se pierden las modificaciones sin guardar.
4. Elegí **Guardar copia** y escribí un nombre nuevo fuera del directorio activo. El archivo
   conserva acciones y rutas privadas. No lo publiques ni lo copies sobre un perfil activo.

## Compilación y prueba

Desde la raíz de GV Deck con el SDK .NET 10, usá una carpeta de salida nueva.

```sh
dotnet publish personal/portable -c Release -r linux-x64 --self-contained true -o ./out-linux
./out-linux/GVDeck.Viewer --demo
./out-linux/GVDeck.Viewer --check perfil.json
./out-linux/GVDeck.Viewer --swap perfil.json copia.json 0 14 2
```

La demostración se cierra a los tres segundos. El control de lectura informa carpetas y teclas. El
último comando mueve la tecla 14 a la posición 2 de la carpeta 0, contando desde cero por filas. Si
hay una tecla de destino, se intercambian. El archivo de salida debe ser nuevo. Se admiten hasta 128
carpetas y matrices de 32 × 32, con una posición única por tecla.

En Ubuntu 26.04 x64 bajo WSLg se probaron el inicio gráfico, la lectura, el movimiento y el rechazo
de sobrescritura. El entorno de prueba necesitó ICU y bibliotecas de X11, incluidas libICE y libSM.
Para compilar para Apple Silicon usá `osx-arm64`. Falta verificar la ejecución en macOS. Esta
herramienta todavía no permite controlar el escritorio desde el teléfono.
