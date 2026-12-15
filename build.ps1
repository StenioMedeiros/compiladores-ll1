$ErrorActionPreference = 'Stop'
$classes = Join-Path $PSScriptRoot 'build\classes'
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$sources = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src\main\java') -Filter '*.java' -File -Recurse
& javac --release 21 -encoding UTF-8 -d $classes $sources.FullName
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
