Unicode True
RequestExecutionLevel user
!include "MUI2.nsh"
!include "x64.nsh"
Name "GV Deck 0.8.0"
OutFile "${OUTPUT}"
InstallDir "$LOCALAPPDATA\GV Deck\v0.2"
SetCompressor zlib
SetOverwrite off
Icon "gv.ico"
!define MUI_ICON "gv.ico"
!define MUI_WELCOMEPAGE_TEXT "Instalación personal para Windows x64. Requiere Microsoft Edge WebView2. Incluye el editor y el servidor. Los perfiles y la vinculación se guardan aparte. Esta instalación no modifica el firewall ni reemplaza una instalación existente."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_LICENSE "${PAYLOAD}\host\LICENSE"
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_LANGUAGE "Spanish"

Function .onInit
    ${IfNot} ${RunningX64}
        MessageBox MB_ICONSTOP "Se requiere Windows de 64 bits." /SD IDOK
        Abort
    ${EndIf}
FunctionEnd

Section "GV Deck"
    IfFileExists "$INSTDIR\*.*" occupied
    IfFileExists "$DESKTOP\GV Deck.lnk" occupied
    IfFileExists "$SMPROGRAMS\GV Deck.lnk" occupied
    SetOutPath "$INSTDIR"
    File /r /x "*.pdb" /x "MacroDeckHost.exe" "${PAYLOAD}\*.*"
    IfErrors incomplete
    CreateShortcut "$SMPROGRAMS\GV Deck.lnk" "$INSTDIR\GVDeck.exe" "" "$INSTDIR\Panel-080.ico"
    CreateShortcut "$DESKTOP\GV Deck.lnk" "$INSTDIR\GVDeck.exe" "" "$INSTDIR\Panel-080.ico"
    IfErrors incomplete
    Goto done
occupied:
    MessageBox MB_ICONSTOP "Ya existe la instalación o un acceso de GV Deck. Este instalador solo admite instalaciones nuevas." /SD IDOK
    Abort
incomplete:
    MessageBox MB_ICONSTOP "La instalación quedó incompleta. Revisá los permisos y el espacio disponible." /SD IDOK
    Abort
done:
SectionEnd
