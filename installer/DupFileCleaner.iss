; DupFileCleaner Windows kurulum dosyası (Inno Setup 6)
; scripts\package-windows.bat tarafından otomatik derlenir; elle çalıştırmaya gerek yok.

#define AppVersion "1.1.3"

[Setup]
AppId={{8F3A6C2E-5B1D-4E7A-9C3F-2D6E8B1A4C70}
AppName=DupFileCleaner
AppVersion={#AppVersion}
AppPublisher=Melike Çelen ve Ahmet Alperen Doğan
AppPublisherURL=https://dupfilecleaner.onrender.com
DefaultDirName={autopf}\DupFileCleaner
DefaultGroupName=DupFileCleaner
DisableProgramGroupPage=yes
OutputDir=..\dist
OutputBaseFilename=DupFileCleaner-Setup
SetupIconFile=..\desktop\src\main\resources\com\dupfilecleaner\desktop\icons\app.ico
UninstallDisplayIcon={app}\DupFileCleaner.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
; Yönetici izni istemeden kullanıcının kendi klasörüne kurulur
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
; Güncellerken program açıksa kurulum onu kapatır (dosya "erişim engellendi" hatası vermez)
CloseApplications=force
RestartApplications=no

[Languages]
Name: "turkish"; MessagesFile: "compiler:Languages\Turkish.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[InstallDelete]
; Eski sürümün dosyalarını temizle: eski .jar'lar yeni sürümle karışmasın
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"

[Files]
Source: "..\dist\DupFileCleaner\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\DupFileCleaner"; Filename: "{app}\DupFileCleaner.exe"
Name: "{autodesktop}\DupFileCleaner"; Filename: "{app}\DupFileCleaner.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\DupFileCleaner.exe"; Description: "{cm:LaunchProgram,DupFileCleaner}"; Flags: nowait postinstall skipifsilent
; Program içinden güncellenince kurulum sessiz çalışır: bitince programı yeniden aç
Filename: "{app}\DupFileCleaner.exe"; Flags: nowait; Check: WizardSilent
