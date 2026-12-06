param([string]$DataDirectory = 'data')
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
    $javacPath = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    $javaPath = Join-Path $env:JAVA_HOME 'bin\java.exe'
} else {
    $javacPath = (Get-Command javac -ErrorAction Stop).Source
    $javaPath = (Get-Command java -ErrorAction Stop).Source
}
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -LiteralPath src -Filter '*.java' | ForEach-Object { $_.FullName }
& $javacPath -encoding UTF-8 --release 17 -Xlint:all -d out $sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
& $javaPath '-Dfile.encoding=UTF-8' '-Duser.language=en' '-Duser.country=US' -cp out AssignmentTwo $DataDirectory
if ($LASTEXITCODE -ne 0) { throw 'Java demonstration or validation failed.' }