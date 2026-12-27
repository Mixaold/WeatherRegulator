param(
    [string]$Mc = "26.3",
    [string]$ModJar = "e:\Prochee\Coding\MINECRAFT - WeatherRegulator\dist\weatherregulator-1.0.0+26.3-fabric.jar",
    [int]$Port = 25625
)

$ErrorActionPreference = "Stop"

$ModJar = (Resolve-Path $ModJar).Path
$rigSpec = "e:\Prochee\Coding\MINECRAFT - TestRig\runner\build\rig\$Mc\launch.json"
$runDir = "e:\Prochee\Coding\MINECRAFT - WeatherRegulator\test\runs\$Mc-verify"

if (Test-Path $runDir) {
    Remove-Item -Recurse -Force $runDir
}
New-Item -ItemType Directory -Force -Path $runDir | Out-Null

if (Test-Path $rigSpec) {
    $spec = Get-Content -Raw $rigSpec | ConvertFrom-Json
    $javaExe = $spec.server.java
    $cp = ($spec.server.classpath -join ";")
    $mainClass = $spec.server.mainClass
} else {
    throw "TestRig launch spec not found at $rigSpec"
}

$serverCache = "e:\Prochee\Coding\MINECRAFT - AllayRegenFix\test\server-cache\$Mc"
foreach ($item in @(".fabric", "libraries", "versions")) {
    $cached = Join-Path $serverCache $item
    if (Test-Path $cached) {
        New-Item -ItemType Junction -Path (Join-Path $runDir $item) -Target $cached | Out-Null
    }
}

Set-Content -Path (Join-Path $runDir "eula.txt") -Value "eula=true" -Encoding ASCII
$props = @"
server-port=$Port
online-mode=false
level-type=minecraft\:flat
generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:dirt","height"\:2},{"block"\:"minecraft\:grass_block","height"\:1}],"biome"\:"minecraft\:plains"}
spawn-protection=0
pause-when-empty-seconds=0
simulation-distance=4
view-distance=4
max-players=1
motd=WeatherRegulator Verify $Mc
enable-command-block=true
spawn-monsters=false
spawn-animals=false
spawn-npcs=false
"@
Set-Content -Path (Join-Path $runDir "server.properties") -Value $props -Encoding ASCII

$jvmArgs = @(
    "-Xmx1536M",
    "-Dfabric.noGui=true",
    "-Djava.awt.headless=true",
    "-Doshi.os.windows.hkeyperfdata=false",
    "-Dmixin.debug.verify=true",
    "-Dmixin.checks.interfaces=true",
    "`"-Dfabric.addMods=$ModJar`"",
    "-cp", "`"$cp`"",
    $mainClass,
    "nogui"
)

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $javaExe
$psi.Arguments = ($jvmArgs -join " ")
$psi.WorkingDirectory = $runDir
$psi.UseShellExecute = $false
$psi.RedirectStandardInput = $true
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$psi.CreateNoWindow = $true

$proc = New-Object System.Diagnostics.Process
$proc.StartInfo = $psi

$outQueue = [System.Collections.Concurrent.ConcurrentQueue[string]]::new()
$errQueue = [System.Collections.Concurrent.ConcurrentQueue[string]]::new()
$outSub = Register-ObjectEvent -InputObject $proc -EventName OutputDataReceived -MessageData $outQueue -Action {
    if ($null -ne $EventArgs.Data) { $Event.MessageData.Enqueue($EventArgs.Data) }
}
$errSub = Register-ObjectEvent -InputObject $proc -EventName ErrorDataReceived -MessageData $errQueue -Action {
    if ($null -ne $EventArgs.Data) { $Event.MessageData.Enqueue($EventArgs.Data) }
}

$null = $proc.Start()
$proc.BeginOutputReadLine()
$proc.BeginErrorReadLine()

$lines = [System.Collections.Generic.List[string]]::new()
$errLines = [System.Collections.Generic.List[string]]::new()

function Drain-Queues {
    $line = $null
    while ($outQueue.TryDequeue([ref]$line)) { $lines.Add($line) }
    while ($errQueue.TryDequeue([ref]$line)) { $errLines.Add($line) }
}

$deadline = (Get-Date).AddSeconds(90)
$ready = $false
while ((Get-Date) -lt $deadline) {
    Drain-Queues
    if ($lines | Where-Object { $_ -match 'Done \([0-9.]+s\)! For help, type "help"' }) {
        $ready = $true
        break
    }
    if ($proc.HasExited) { break }
    Start-Sleep -Milliseconds 250
}

if (-not $ready) {
    Drain-Queues
    if (-not $proc.HasExited) { $proc.Kill() }
    Write-Output "=== STDOUT ==="
    $lines | Select-Object -Last 60
    Write-Output "=== STDERR ==="
    $errLines | Select-Object -Last 40
    throw "Server failed to become ready within timeout"
}

$commands = @(
    "weatherreg status",
    "weatherreg preset extremely_rare",
    "weatherreg status",
    "weatherreg rarity 8",
    "weatherreg range 120 360",
    "weatherreg thunder coupled 35",
    "weatherreg sleep keep",
    "weatherreg apply",
    "weather clear",
    "weatherreg status",
    "weatherreg reset",
    "weatherreg reload",
    "wreg status",
    "stop"
)

foreach ($cmd in $commands) {
    $proc.StandardInput.WriteLine($cmd)
    $proc.StandardInput.Flush()
    Start-Sleep -Milliseconds 350
}

$null = $proc.WaitForExit(30000)
if (-not $proc.HasExited) {
    $proc.Kill()
}
Start-Sleep -Milliseconds 300
Drain-Queues

Unregister-Event -SubscriptionId $outSub.Id
Unregister-Event -SubscriptionId $errSub.Id

$fullLog = $lines -join "`n"
$cfgFile = Join-Path $runDir "config\weatherregulator.json"

Write-Output "=== WEATHER REGULATOR SERVER LOG LINES ==="
$lines | Where-Object { $_ -match 'weatherregulator|Weather Regulator|Clear interval|Rain duration|Current weather|Preset set|Clear delay|Exact clear|Thunder mode|Re-rolled|Reloaded|Reset configuration|ERROR|Exception|Mixin' }

Write-Output "=== GENERATED CONFIG ==="
if (Test-Path $cfgFile) {
    Get-Content $cfgFile
} else {
    throw "config/weatherregulator.json was not generated!"
}

$badLines = $lines | Where-Object { $_ -match 'MixinApplyError|InvalidMixinException|Exception|ERROR' -and $_ -notmatch 'oshi|jansi' }
if ($badLines.Count -gt 0) {
    Write-Output "=== ERRORS DETECTED ==="
    $badLines
    throw "Errors found in server log!"
}

if ($fullLog -notmatch 'Preset set to ''extremely_rare''' -or
    $fullLog -notmatch 'Clear delay multiplier set to 8\.00x' -or
    $fullLog -notmatch 'Exact clear interval set to 2h - 6h' -or
    $fullLog -notmatch 'Re-rolled clear countdown' -or
    $fullLog -notmatch 'Reloaded config/weatherregulator\.json') {
    throw "One or more expected command responses were missing!"
}

Write-Output "=== LIVE 26.3 FABRIC SERVER VERIFICATION PASSED ==="
