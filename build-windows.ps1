$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
Push-Location $projectRoot
try {
    & mvn clean package dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target\jpackage"
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed with exit code $LASTEXITCODE."
    }

    Copy-Item "target\demo-1.0.0.jar" "target\jpackage\"
    & jpackage --type app-image --name "Kelola Toko" --dest dist --icon icon.ico `
        --module-path target\jpackage `
        --module com.aplikasi_pengelolaan_dan_pencatatan/com.aplikasi_pengelolaan_dan_pencatatan.App
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage failed with exit code $LASTEXITCODE."
    }

    $appImage = Join-Path $projectRoot "dist\Kelola Toko"
    $licenses = Join-Path $appImage "licenses"
    New-Item -ItemType Directory -Force -Path $licenses | Out-Null
    Set-Content -Path (Join-Path $licenses "THIRD-PARTY-NOTICES.txt") `
        -Value (Get-Content "THIRD-PARTY-NOTICES.txt" -Raw) -Encoding utf8
    Copy-Item (Join-Path $appImage "runtime\legal\java.base\LICENSE") `
        (Join-Path $licenses "GPL-2.0-with-Classpath-Exception.txt")

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $sqliteJar = Join-Path $projectRoot "target\jpackage\sqlite-jdbc-3.55.0.0.jar"
    $archive = [System.IO.Compression.ZipFile]::OpenRead($sqliteJar)
    try {
        $licenseFiles = @{
            "META-INF/maven/org.xerial/sqlite-jdbc/LICENSE" = "Apache-2.0.txt"
            "META-INF/maven/org.xerial/sqlite-jdbc/LICENSE.zentus" = "SQLite-JDBC-LICENSE.zentus.txt"
        }
        foreach ($entryName in $licenseFiles.Keys) {
            $entry = $archive.GetEntry($entryName)
            if ($null -eq $entry) {
                throw "Expected license entry '$entryName' was not found in $sqliteJar."
            }
            $input = $entry.Open()
            $outputPath = Join-Path $licenses $licenseFiles[$entryName]
            $output = [System.IO.File]::Create($outputPath)
            try {
                $input.CopyTo($output)
            }
            finally {
                $output.Dispose()
                $input.Dispose()
            }
        }
    }
    finally {
        $archive.Dispose()
    }
}
finally {
    Pop-Location
}
