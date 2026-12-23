$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force -Path lib,out | Out-Null
foreach ($entry in Get-Content dependencies.lock) {
    if ($entry -notmatch '^([A-F0-9]{64})  ([a-zA-Z0-9_./-]+\.jar)$') {throw 'Invalid dependency entry'}
    $sha=$Matches[1]; $relative=$Matches[2]
    $file=Join-Path 'lib' ([IO.Path]::GetFileName($relative))
    if (!(Test-Path -LiteralPath $file)) {
        $cached=Join-Path "$HOME\.m2\repository" $relative
        if(Test-Path -LiteralPath $cached) {Copy-Item -LiteralPath $cached -Destination $file}
        else {Invoke-WebRequest -UseBasicParsing "https://repo.maven.apache.org/maven2/$relative" -OutFile $file}
    }
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $sha) {throw "Unexpected SHA-256: $file"}
}
$javac=if ($env:JAVA_HOME) {Join-Path $env:JAVA_HOME 'bin\javac.exe'} else {'javac.exe'}
& $javac --release 21 -encoding UTF-8 -cp 'lib/*' -d out src/*.java test/*.java sandbox/IntegrationCheck.java sandbox/ConversationsCheck.java sandbox/EdgeCheck.java
if($LASTEXITCODE) {throw 'JDK 21 or newer is required.'}
