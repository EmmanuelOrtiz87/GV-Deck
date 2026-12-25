<!-- gv-app-reference v1 -->

# GV Deck · Referencia de la aplicación

Edición independiente.

[Abrir el manual de la aplicación](../README.md)

## Último ajuste registrado

- Android · 2 (`AndroidManifest.xml`, `build.ts`)
- Aplicación de escritorio · 7 (`ConnectionWizard.cs`, `CreateFolderRequest.cs`, …)
- Documentación · 7 (`HOST.md`, `README.md`, …)
- Interfaz y recursos · 3 (`action-picker.component.html`, `guia.html`, …)
- Otros componentes · 9 (`Installer.nsi`, `action-picker.component.scss`, …)
- Pruebas · 4
- Escenario de prueba · `discards a canceled preview and excludes custom views`
- Escenario de prueba · `does not write into a switched or locked profile`
- Escenario de prueba · `previews without writing and submits the selected template once`
- Declaración afectada · `ActionPickerComponent`
- Declaración afectada · `CreateFolderRequest`
- Declaración afectada · `CreateFolderRequestMessageHandler`
- Declaración afectada · `FolderLoad`
- Declaración afectada · `FolderNavigationComponent`

Árbol de referencia · 78219c6ee1b2fd63

## Temas del manual

- `Ayuda`
- `Documentación y código`
- `Ejecución con un toque`
- `Instalación`
- `Licencia`
- `Macros y controles de audio`
- `Personalizar y sincronizar`
- `Primeros pasos`
- `Qué podés hacer`
- `Recorrido visual`

## Tareas de Make

- `make help`
- `make install`
- `make dev`
- `make dev-ui`
- `make dev-app`
- `make host`
- `make host-web-client`
- `make desktop-ui`
- `make web-client`
- `make dev-reset`
- `make ci`
- `make test`
- `make build-host`
- `make test-host`
- `make test-conformance`
- `make test-platform`
- `make test-packages`
- `make test-notices`
- `make test-ui`
- `make test-ui-scripts`
- `make test-runtime`
- `make test-web-client`
- `make test-desktop-ui`
- `make build-ui`
- `make test-bootstrapper`
- `make test-e2e`
- `make test-e2e-smoke`
- `make docs`

## Puntos de entrada

- `MacroDeck.slnx`
- `Makefile`

## Comportamientos cubiertos por pruebas

Son escenarios declarados. El resultado se comprueba al ejecutar las pruebas.

- `#281 regression guard: the row is a treeitem with no draggable attribute`
- `--quit quits the running app and leaves no host or plugin behind`
- `--quit with no running app exits without starting one`
- `A3: authenticated + reconnecting + installing shows the preparing-update message`
- `A8: the message updates reactively as the phase moves from installing to failed`
- `Back after the profile it came from was deleted stays on the current profile`
- `Change Profile switches to the grid and start folder of the target profile`
- `Ctrl+Shift+C with several widgets selected copies neither a style nor the widgets`
- `Ctrl+Shift+V without a copied style changes nothing and pastes no widgets`
- `Ctrl+Shift+X still cuts the selection`
- `D2 companion: the identical comparison with == still requires the right operand`
- `D3: a state operator with an empty left operand is still meaningless`
- `D5: a variable left operand with isNotEmpty and a blank right is complete and valid`
- `Delete opens a confirmation naming the number of selected widgets`
- `Delete then confirm issues ONE batch delete request listing all ids, not N requests`

Se muestran 15 de 6676 entradas.

## Documentos relacionados

- [README](README.md)
- [assets/images/README](assets/images/README.md)
- [src/content/docs/cli/build](src/content/docs/cli/build.md)
- [src/content/docs/cli/ci](src/content/docs/cli/ci.md)
- [src/content/docs/cli/icon-pack](src/content/docs/cli/icon-pack.md)
- [src/content/docs/cli/index](src/content/docs/cli/index.md)
- [src/content/docs/cli/inspect](src/content/docs/cli/inspect.md)
- [src/content/docs/cli/merge](src/content/docs/cli/merge.md)
- [src/content/docs/cli/new](src/content/docs/cli/new.md)
- [src/content/docs/cli/pack](src/content/docs/cli/pack.md)
- [src/content/docs/cli/preview](src/content/docs/cli/preview.md)
- [src/content/docs/cli/run](src/content/docs/cli/run.md)
- [src/content/docs/cli/signing](src/content/docs/cli/signing.md)
- [src/content/docs/cli/test](src/content/docs/cli/test.md)
- [src/content/docs/cli/validate](src/content/docs/cli/validate.md)
- [src/content/docs/creator-portal/conformance](src/content/docs/creator-portal/conformance.md)
- [src/content/docs/creator-portal/index](src/content/docs/creator-portal/index.md)
- [src/content/docs/creator-portal/projects](src/content/docs/creator-portal/projects.md)
- [src/content/docs/creator-portal/public-api](src/content/docs/creator-portal/public-api.md)
- [src/content/docs/creator-portal/publish-icon-pack](src/content/docs/creator-portal/publish-icon-pack.md)
- [src/content/docs/creator-portal/publish-plugin](src/content/docs/creator-portal/publish-plugin.md)
- [src/content/docs/creator-portal/release-workflow](src/content/docs/creator-portal/release-workflow.md)
- [src/content/docs/creator-portal/review](src/content/docs/creator-portal/review.md)
- [src/content/docs/creator-portal/testers](src/content/docs/creator-portal/testers.md)
- [src/content/docs/features/actions](src/content/docs/features/actions.md)
- [src/content/docs/features/android-devices](src/content/docs/features/android-devices.md)
- [src/content/docs/features/batteries](src/content/docs/features/batteries.md)
- [src/content/docs/features/button-icons](src/content/docs/features/button-icons.md)
- [src/content/docs/features/button-labels](src/content/docs/features/button-labels.md)
- [src/content/docs/features/button-states](src/content/docs/features/button-states.md)
- [src/content/docs/features/calendars](src/content/docs/features/calendars.md)
- [src/content/docs/features/companion-devices](src/content/docs/features/companion-devices.md)
- [src/content/docs/features/deck](src/content/docs/features/deck.md)
- [src/content/docs/features/devices](src/content/docs/features/devices.md)
- [src/content/docs/features/email-inboxes](src/content/docs/features/email-inboxes.md)
- [src/content/docs/features/events](src/content/docs/features/events.md)
- [src/content/docs/features/index](src/content/docs/features/index.md)
- [src/content/docs/features/integration-issues](src/content/docs/features/integration-issues.md)
- [src/content/docs/features/integration-storage](src/content/docs/features/integration-storage.md)
- [src/content/docs/features/layouts](src/content/docs/features/layouts.md)

Se muestran 40 de 155 entradas.
