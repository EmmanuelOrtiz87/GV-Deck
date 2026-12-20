# Visor de perfiles de GV Deck

El visor de Avalonia abre archivos JSON de perfiles desde el disco. Requiere .NET 10. Tras extraer
el ZIP, ejecutá `dotnet GVDeck.Viewer.dll` en la carpeta y elegí **Abrir perfil**. En Windows los
perfiles están en `%APPDATA%\GVDeck\data\profiles`. El archivo puede contener acciones y rutas
privadas. Usalo localmente.

El selector cambia de carpeta. Las celdas muestran la etiqueta o el identificador de acción cuando
falta el texto. El visor no activa ni modifica el perfil, no abre un servidor y no necesita
credenciales. Admite hasta 128 carpetas y grillas de hasta 32 por 32 con posiciones únicas.

Para validar la lectura sin iniciar la interfaz, usá `dotnet GVDeck.Viewer.dll --check perfil.json`.
Devuelve la cantidad de carpetas y teclas. La compilación y el perfil personal se probaron en
Windows. Quedan pendientes las pruebas de escritorio en Linux y macOS.

## Compatibilidad experimental

Se compiló el visor para Linux x64 y macOS arm64 con .NET 10. En Ubuntu bajo WSL, la variante
autocontenida leyó con `--check` un perfil de prueba de dos carpetas y una tecla. El entorno carecía
de ICU y la prueba usó `DOTNET_SYSTEM_GLOBALIZATION_INVARIANT=1` solo para ese proceso. Para evaluar
la interfaz y los idiomas, prepará un escritorio con ICU. Falta ejecutar el visor en macOS. Estas
pruebas se limitan al lector de perfiles.
