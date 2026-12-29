# GV Deck · Code signing policy

## Estado de la versión 2.7.1

El instalador de Windows se ofrece sin firma Authenticode. No existe una firma ni un patrocinio de
SignPath Foundation para esta versión. Los metadatos del archivo y SHA-256 ayudan a detectar errores
de distribución, pero no acreditan por sí solos la identidad de quien publica. Android mantiene su
firma APK v3 independiente. Conservá la app instalada si el sistema rechaza la actualización.

## Responsables y controles

[EmmanuelOrtiz87](https://github.com/EmmanuelOrtiz87) es el autor, revisor de aportes externos y
aprobador de cada solicitud de firma. Estas funciones recaen en la misma persona. Todo aporte
externo requiere revisión, incluidos los scripts de compilación, las dependencias y los cambios en
la automatización. El acceso a GitHub y a cualquier servicio de firma requiere segundo factor.

Para solicitar una firma, el responsable debe verificar la procedencia del código y la compilación,
revisar los resultados de las pruebas y autorizar manualmente esa versión. El alcance propuesto se
limita al instalador de GV Deck. La [configuración de artefactos](desktop/signpath.xml) restringe
nombre, empresa y versiones. No autoriza firmar componentes de terceros por separado.

Una vez firmado un archivo, se verificarán su firma, su certificado y sus metadatos y se repetirán
las pruebas del instalador. Se regenerarán las sumas, el ZIP y el inventario antes de publicar. Ante
una anomalía, suspendé la instalación y reportala en el repositorio sin adjuntar secretos, perfiles
ni códigos de vinculación. El responsable investigará el origen y colaborará con el proveedor.

Consultá la [política de privacidad](PRIVACIDAD.md), los [avisos](../NOTICE) y las
[condiciones de SignPath Foundation](https://signpath.org/terms).
