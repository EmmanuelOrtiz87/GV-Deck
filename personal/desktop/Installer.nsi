Unicode True
RequestExecutionLevel user
CRCCheck force
!include "MUI2.nsh"
!include "x64.nsh"
!include "FileFunc.nsh"
Name "GV Deck 2.7.1"
VIProductVersion "2.7.1.0"
VIFileVersion "2.7.1.0"
VIAddVersionKey /LANG=1034 "ProductName" "GV Deck"
VIAddVersionKey /LANG=1034 "ProductVersion" "2.7.1.0"
VIAddVersionKey /LANG=1034 "FileVersion" "2.7.1.0"
VIAddVersionKey /LANG=1034 "CompanyName" "GentleVanguard"
VIAddVersionKey /LANG=1034 "FileDescription" "Instalador de GV Deck para Windows x64"
VIAddVersionKey /LANG=1034 "OriginalFilename" "GV-Deck-2.7.1-Windows-x64.exe"
VIAddVersionKey /LANG=1034 "LegalCopyright" "Copyright (c) 2026 GV Deck contributors"
OutFile "${OUTPUT}"
!ifndef FIXTURE
    !define ROOT "$LOCALAPPDATA\GV Deck"
    !define LOCK "Local\GVDeckDesktop"
    !define MENU "$SMPROGRAMS"
    !define DESK "$DESKTOP"
!else
    !define ROOT "${FIXTURE}\test"
    !define LOCK "Local\GVDeckTest-${FIXTURE_ID}"
    !define MENU "${FIXTURE}\menu"
    !define DESK "${FIXTURE}\desktop"
!endif
!define PREVIOUS "${ROOT}\previous-before-271"
!define STAGE "${ROOT}\staging-271"
!define SAVED "${ROOT}\reverted-271"
!define V16 0x00010006
!define V27 0x00020007
SetCompressor zlib
!ifdef FIXTURE
    SetCompress off
!endif
SetOverwrite off
Icon "gv.ico"
!define MUI_ICON "gv.ico"
!define MUI_WELCOMEPAGE_TEXT "Elegí Ayuda → Salir de GV Deck antes de continuar. Windows x64 requiere Microsoft Edge WebView2. Al actualizar desde 1.6.0, 1.7.0, 1.8.0, 1.9.0, 1.9.1, 2.0.0, 2.1.0, 2.2.0, 2.3.0, 2.4.0, 2.5.0, 2.6.0 o 2.7.0 se conserva la carpeta anterior para volver atrás. Los perfiles, las claves y la vinculación se guardan aparte. Para recuperar la versión anterior ejecutá este instalador con /RESTORE."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_LICENSE "${PAYLOAD}\host\LICENSE"
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_LANGUAGE "Spanish"

Var Restore
Var Moving
Var Source
Var Archive

; Fail closed on an unexpected layout or a junction at a swap boundary.
!macro RealDir path
    System::Call 'kernel32::GetFileAttributesW(w "${path}") i.r0'
    IntOp $0 $0 & 0x410
    IntCmp $0 0x10 +2
    Goto invalid
!macroend

!macro Check path version
    !insertmacro RealDir "${path}"
    !insertmacro RealDir "${path}\host"
    !insertmacro RealDir "${path}\host\runtime"
    !insertmacro RealDir "${path}\host\wwwroot"
    !insertmacro RealDir "${path}\host\wwwroot\admin"
    !insertmacro RealDir "${path}\docs"
    IfFileExists "${path}\GVDeck.dll" +2
    Goto invalid
    IfFileExists "${path}\host\.macro-deck-packaged" +2
    Goto invalid
    IfFileExists "${path}\host\runtime\dotnet.exe" +2
    Goto invalid
    IfFileExists "${path}\host\wwwroot\index.html" +2
    Goto invalid
    IfFileExists "${path}\host\wwwroot\admin\index.html" +2
    Goto invalid
    IfFileExists "${path}\docs\uso.md" +2
    Goto invalid
    ClearErrors
    GetDLLVersion "${path}\GVDeck.exe" $0 $1
    IfErrors invalid
    !if ${version} == ${V16}
        IntCmp $0 ${V27} +13
        IntCmp $0 0x00020006 +12
        IntCmp $0 0x00020005 +11
        IntCmp $0 0x00020004 +10
        IntCmp $0 0x00020003 +9
        IntCmp $0 0x00020002 +8
        IntCmp $0 0x00020001 +7
        IntCmp $0 0x00020000 +6
        IntCmp $0 0x00010009 +5
        IntCmp $0 0x00010008 +4
        IntCmp $0 0x00010007 +3
    !endif
    IntCmp $0 ${version} +2
    Goto invalid
    !if ${version} == ${V16}
        IntCmp $0 0x00010009 0 +2 +2
        IntCmp $1 0x00010000 +3
        IntCmp $1 0 +2
    !else
        IntCmp $1 0x00010000 +2
    !endif
    Goto invalid
    !insertmacro Available "${path}\GVDeck.exe"
    !insertmacro Available "${path}\host\GVDeckHost.exe"
!macroend

!macro Available file
    IfFileExists "${file}" +2
    Goto invalid
    ; The image loader permits reads of a running executable, but denies
    ; exclusive write access. OPEN_EXISTING does not write any bytes.
    System::Call 'kernel32::CreateFileW(w "${file}", i 0xC0000000, i 0, p 0, i 3, i 0, p 0) p.r0'
    IntCmp $0 -1 busy
    System::Call 'kernel32::CloseHandle(p r0)'
!macroend

Function .onInit
    ${IfNot} ${RunningX64}
        MessageBox MB_ICONSTOP "Se requiere Windows de 64 bits." /SD IDOK
        Abort
    ${EndIf}
    ; Ignore /D overrides. Only the known application directory can be swapped.
    StrCpy $INSTDIR "${ROOT}\v0.2"
    ${GetParameters} $0
    StrCpy $Restore 0
    StrCpy $2 0
    StrCmp $0 "" accepted
    StrCmp $0 "/WAIT" 0 +3
    StrCpy $2 120
    Goto accepted
    StrCmp $0 "/S" accepted
    StrCmp $0 "/RESTORE" 0 +2
    StrCpy $Restore 1
    StrCmp $0 "/S /RESTORE" 0 +2
    StrCpy $Restore 1
    StrCmp $0 "/RESTORE /S" 0 +2
    StrCpy $Restore 1
    StrCmp $Restore 0 unsupported
accepted:
    System::Call 'kernel32::CreateMutexW(p 0, i 1, w "${LOCK}") p.r0 ?e'
    Pop $1
    StrCmp $0 0 occupied
    StrCmp $1 183 0 locked
    System::Call 'kernel32::CloseHandle(p r0)'
    StrCmp $2 0 occupied
    IntOp $2 $2 - 1
    Sleep 250
    Goto accepted
locked:
    ; Let the host finish its graceful shutdown before checking the files.
    StrCmp $2 0 +2
    Sleep 1600
    Return
unsupported:
    MessageBox MB_ICONSTOP "Parámetro desconocido. Usá /RESTORE para recuperar 1.6.0, 1.7.0, 1.8.0, 1.9.0, 1.9.1, 2.0.0, 2.1.0, 2.2.0, 2.3.0, 2.4.0, 2.5.0, 2.6.0 o 2.7.0." /SD IDOK
    Abort
occupied:
    MessageBox MB_ICONSTOP "Cerrá GV Deck y cualquier otro instalador antes de continuar." /SD IDOK
    Abort
FunctionEnd

Section "GV Deck"
    StrCpy $Moving 0
    CreateDirectory "${ROOT}"
    !insertmacro RealDir "${ROOT}"
    StrCmp $Restore 1 recovery
    StrCpy $Source "${STAGE}"
    StrCpy $Archive "${PREVIOUS}"
    IfFileExists "$Archive" invalid
    IfFileExists "$INSTDIR" upgrade
    IfFileExists "${DESK}\GV Deck.lnk" invalid
    IfFileExists "${MENU}\GV Deck.lnk" invalid
    Goto extract
upgrade:
    !insertmacro Check "$INSTDIR" ${V16}
    StrCpy $Moving 1
    MessageBox MB_YESNO|MB_DEFBUTTON2 "¿Actualizar GV Deck 1.6.0, 1.7.0, 1.8.0, 1.9.0, 1.9.1, 2.0.0, 2.1.0, 2.2.0, 2.3.0, 2.4.0, 2.5.0, 2.6.0 o 2.7.0 a 2.7.1? La versión anterior quedará en $Archive." /SD IDYES IDNO cancel
extract:
    System::Call 'kernel32::CreateDirectoryW(w "$Source", p 0) i.r0'
    StrCmp $0 0 invalid
    ClearErrors
    SetOutPath "$Source"
    File /r /x "*.pdb" /x "MacroDeckHost.exe" "${PAYLOAD}\*.*"
    SetOutPath "$Source"
    File /oname=Panel-072.ico "gv.ico"
    IfFileExists "$Source\Panel-080.ico" +2
    File /oname=Panel-080.ico "gv.ico"
    IfErrors invalid
    SetOutPath "${ROOT}"
    !insertmacro Check "$Source" ${V27}
    IfFileExists "$Source\Panel-080.ico" swap invalid
recovery:
    StrCpy $Source "${PREVIOUS}"
    StrCpy $Archive "${SAVED}"
    !insertmacro Check "$Source" ${V16}
    IfFileExists "$INSTDIR" 0 confirm
    IfFileExists "$Archive" invalid
    !insertmacro Check "$INSTDIR" ${V27}
    StrCpy $Moving 1
confirm:
    MessageBox MB_YESNO|MB_DEFBUTTON2 "¿Volver a GV Deck 1.6.0, 1.7.0, 1.8.0, 1.9.0, 1.9.1, 2.0.0, 2.1.0, 2.2.0, 2.3.0, 2.4.0, 2.5.0, 2.6.0 o 2.7.0? Se conservarán los perfiles y la carpeta de la versión 2.7.1." /SD IDYES IDNO cancel
swap:
    ClearErrors
    StrCmp $Moving 1 0 commit
    Rename "$INSTDIR" "$Archive"
    IfErrors invalid
commit:
    !ifdef FIXTURE_FAIL
        SetErrors
    !else
        Rename "$Source" "$INSTDIR"
    !endif
    IfErrors repair
    StrCmp $Moving 1 done
    StrCmp $Restore 1 done
    CreateShortcut "${MENU}\GV Deck.lnk" "$INSTDIR\GVDeck.exe" "" "$INSTDIR\Panel-080.ico"
    CreateShortcut "${DESK}\GV Deck.lnk" "$INSTDIR\GVDeck.exe" "" "$INSTDIR\Panel-080.ico"
    IfErrors shortcut
    Goto done
repair:
    StrCmp $Moving 1 0 invalid
    ClearErrors
    Rename "$Archive" "$INSTDIR"
    IfErrors manual
    MessageBox MB_ICONSTOP "No se pudo activar la nueva versión. Se recuperó la instalación anterior." /SD IDOK
    Abort
manual:
    MessageBox MB_ICONSTOP "No se pudo recuperar la ruta activa. La copia está en $Archive. Conservá ambas carpetas." /SD IDOK
    Abort
shortcut:
    MessageBox MB_ICONEXCLAMATION "Instalación completa. Revisá los accesos directos. Podés abrir $INSTDIR\GVDeck.exe." /SD IDOK
    Goto done
busy:
    MessageBox MB_ICONSTOP "GV Deck o su servidor sigue abierto, o Windows bloqueó el archivo. Cerrá la aplicación y volvé a intentar." /SD IDOK
    Abort
invalid:
    MessageBox MB_ICONSTOP "Revisá la versión, los permisos, el espacio disponible y las carpetas de recuperación en ${ROOT}. No se reemplazará una instalación desconocida." /SD IDOK
    Abort
cancel:
    Abort
done:
SectionEnd
