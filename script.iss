[Setup]
AppId=DemoApp
AppName=Demo
AppVersion=1.0.0
DefaultDirName={autopf}\Demo
DefaultGroupName=Demo
OutputDir=dist-installer
OutputBaseFilename=DemoSetup
ArchitecturesInstallIn64BitMode=x64
Compression=lzma
SolidCompression=yes

[Files]
Source: "dist\Demo\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Demo"; Filename: "{app}\Demo.exe"