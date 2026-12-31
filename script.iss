[Setup]
AppId=DemoApp
AppName=Kelola Toko
AppVersion=1.0.0
DefaultDirName={autopf}\Kelola Toko
DefaultGroupName=Kelola Toko
OutputDir=dist-installer
OutputBaseFilename=KelolaTokoSetup
ArchitecturesInstallIn64BitMode=x64
Compression=lzma
SolidCompression=yes
SetupIconFile=icon.ico
UninstallDisplayIcon={app}\Kelola Toko.exe

[Files]
Source: "dist\Kelola Toko\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Kelola Toko"; Filename: "{app}\Kelola Toko.exe"; IconFilename: "{app}\Kelola Toko.exe"