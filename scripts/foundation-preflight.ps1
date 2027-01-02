# Read-only preflight. Does not install packages, read credentials, seed or deploy.
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Write-Output 'UniFlow Foundation preflight (local only)'
& git -C $repoRoot log -1 --format='%h %s'
foreach ($name in @('git', 'java', 'node', 'npm', 'firebase', 'deno', 'supabase', 'adb')) {
    $command = Get-Command $name -ErrorAction SilentlyContinue
    if ($command) { Write-Output "$name : $($command.Source)" }
    else { Write-Output "$name : NOT ON PATH" }
}
Write-Output "JAVA_HOME : $env:JAVA_HOME"
Write-Output "ANDROID_HOME : $env:ANDROID_HOME"
Write-Output "ANDROID_SDK_ROOT : $env:ANDROID_SDK_ROOT"
if (Get-Command node -ErrorAction SilentlyContinue) {
    $nodeVersion = & node --version
    Write-Output "Node runtime : $nodeVersion (CI baseline: Node 22)"
}
foreach ($relative in @('android/gradlew.bat', 'firebase/firebase.json', 'firebase/firestore.rules', 'supabase/config.toml')) {
    Write-Output "$relative : $(Test-Path -LiteralPath (Join-Path $repoRoot $relative))"
}
Write-Output "Web config generator : $(Test-Path -LiteralPath (Join-Path $repoRoot 'scripts/generate-web-config.mjs'))"
Write-Output 'Web client config validation requires a separate local input and an unused staging output path.'
& git -C $repoRoot check-ignore android/app/google-services.json android/app/src/debug/google-services.json
Write-Output 'No cloud checks performed. Compare results with docs/development/TEAM_SETUP.md.'
Write-Output 'A successful preflight command does not mean the Foundation acceptance gate has passed.'
