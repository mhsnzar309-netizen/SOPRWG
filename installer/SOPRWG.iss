#define AppName "SOPRWG"
#ifndef PayloadDir
  #define PayloadDir "..\product"
#endif
#ifndef AppVersion
  #define AppVersion GetVersionNumbersString(PayloadDir + "\SOPRWG-Installed-x64.exe")
#endif
#ifndef TargetArchitecture
  #define TargetArchitecture ""
#endif
[Setup]
AppId={{80C6CC69-88FA-42AC-B66B-80CBBFE1B1A0}
AppName={#AppName}
AppVersion={#AppVersion}
DefaultDirName={autopf}\{#AppName}
DisableDirPage=no
DefaultGroupName={#AppName}
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
OutputDir=..\product
#ifdef OfflinePayloadDir
  #if TargetArchitecture == "x64"
ArchitecturesAllowed=x64os
  #elif TargetArchitecture == "arm64"
ArchitecturesAllowed=arm64
  #elif TargetArchitecture == "x86"
ArchitecturesAllowed=x86os
  #else
    #error Invalid offline installer architecture
  #endif
OutputBaseFilename=SOPRWG-{#TargetArchitecture}
LicenseFile={#OfflinePayloadDir}\Offline-Licenses.txt
#else
ArchitecturesAllowed=x86compatible or arm64
OutputBaseFilename=SOPRWG-Setup
LicenseFile=DotNet-Library-License.txt
#endif
Compression=lzma2
WizardStyle=modern
SetupIconFile=..\App\Assets\SOPRWG.ico
UninstallDisplayIcon={app}\{code:InstalledExe}
#ifdef UseSigning
SignTool=SOPRWGSign
SignedUninstaller=yes
#endif

[Files]
#ifdef OfflinePayloadDir
Source: "{#PayloadDir}\SOPRWG-Prerequisites-{#TargetArchitecture}.exe"; Flags: dontcopy
Source: "{#OfflinePayloadDir}\WireSock-{#TargetArchitecture}.exe"; Flags: dontcopy
Source: "{#OfflinePayloadDir}\DesktopRuntime-{#TargetArchitecture}.exe"; Flags: dontcopy
Source: "{#PayloadDir}\SOPRWG-Installed-{#TargetArchitecture}.exe"; DestDir: "{app}"; DestName: "{code:InstalledExe}"; Flags: ignoreversion
Source: "WireSock-EULA.txt"; DestDir: "{app}\ThirdPartyNotices"
  #if TargetArchitecture == "x64"
Source: "{#OfflinePayloadDir}\xray-x64\*"; DestDir: "{app}\xray"; Flags: ignoreversion
  #endif
#else
Source: "{#PayloadDir}\SOPRWG-Prerequisites-x64.exe"; Flags: dontcopy
Source: "{#PayloadDir}\SOPRWG-Prerequisites-arm64.exe"; Flags: dontcopy
Source: "{#PayloadDir}\SOPRWG-Prerequisites-x86.exe"; Flags: dontcopy
Source: "{#PayloadDir}\SOPRWG-Installed-x64.exe"; DestDir: "{app}"; DestName: "{code:InstalledExe}"; Flags: ignoreversion; Check: IsX64OS
Source: "{#PayloadDir}\SOPRWG-Installed-arm64.exe"; DestDir: "{app}"; DestName: "{code:InstalledExe}"; Flags: ignoreversion; Check: IsArm64
Source: "{#PayloadDir}\SOPRWG-Installed-x86.exe"; DestDir: "{app}"; DestName: "{code:InstalledExe}"; Flags: ignoreversion; Check: IsX86OS
#endif
Source: "DotNet-Library-License.txt"; DestDir: "{app}\ThirdPartyNotices"
Source: "..\LICENSE"; DestDir: "{app}"; DestName: "LICENSE.txt"
Source: "..\ThirdPartyNotices\*.txt"; DestDir: "{app}\ThirdPartyNotices"

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{code:InstalledExe}"

[Run]
Filename: "{app}\{code:InstalledExe}"; Description: "Open {#AppName}"; Flags: nowait postinstall skipifsilent

[Registry]
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "SOPRWG"; Flags: dontcreatekey uninsdeletevalue; Check: not IsAdminInstallMode

[Code]
#include "OfflinePrerequisites.iss"

// Keep existing startup entries and pinned shortcuts valid on in-place upgrades.
function InstalledExe(Param: String): String;
begin
    Result := 'SOPRWG.exe';
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  Result := (PageID = wpSelectDir) and (ExpandConstant('{param:SOPRWGUpdate|0}') = '1');
  if PageID = wpLicense then
    Result := InitialProbe = 0;
end;
