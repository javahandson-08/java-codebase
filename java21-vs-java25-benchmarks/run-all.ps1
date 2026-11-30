<#
  Java 21 vs Java 25 benchmarks for the javahandson article.

  Usage (from this folder, in Windows PowerShell or PowerShell 7):
    powershell -ExecutionPolicy Bypass -File .\run-all.ps1                 # everything
    powershell -ExecutionPolicy Bypass -File .\run-all.ps1 -Only pinning   # one benchmark
    powershell -ExecutionPolicy Bypass -File .\run-all.ps1 -Only startup,heap -SkipBuild

  Benchmarks: pinning, heap, startup, upgrade
  Output: results\<timestamp>\  (summary.md, *.csv, raw logs, environment.txt)
#>
param(
    [string[]]$Only = @('pinning', 'heap', 'startup', 'upgrade'),
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
. (Join-Path $Root 'config.ps1')

# ----------------------------------------------------------------- helpers --

function Find-Jdk([int]$Feature) {
    $roots = @("C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "C:\Program Files\Microsoft",
               "C:\Program Files\Amazon Corretto", "C:\Program Files\Zulu", "C:\Program Files\BellSoft",
               (Join-Path $env:USERPROFILE ".jdks"))
    foreach ($r in $roots) {
        if (-not (Test-Path $r)) { continue }
        foreach ($d in (Get-ChildItem $r -Directory | Sort-Object Name -Descending)) {
            $release = Join-Path $d.FullName 'release'
            $javaExe = Join-Path $d.FullName 'bin\java.exe'
            if ((Test-Path $release) -and (Test-Path $javaExe)) {
                $line = Select-String -Path $release -Pattern '^JAVA_VERSION=' | Select-Object -First 1
                if ($line -and ($line.Line -match ('^JAVA_VERSION="' + $Feature + '(\.|")'))) { return $d.FullName }
            }
        }
    }
    return $null
}

function Quote-Arg([string]$a) {
    if ($a -match '[\s"]') { return '"' + ($a -replace '"', '\"') + '"' }
    return $a
}

# Runs a JDK tool and returns exit code, stdout, stderr and wall-clock milliseconds.
function Invoke-Jdk([string]$JavaHome, [string[]]$ToolArgs, [string]$WorkDir, [string]$Tool = 'java') {
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = Join-Path $JavaHome ("bin\" + $Tool + ".exe")
    $psi.Arguments = (($ToolArgs | ForEach-Object { Quote-Arg $_ }) -join ' ')
    $psi.WorkingDirectory = $WorkDir
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $p = New-Object System.Diagnostics.Process
    $p.StartInfo = $psi
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    [void]$p.Start()
    $outTask = $p.StandardOutput.ReadToEndAsync()
    $errTask = $p.StandardError.ReadToEndAsync()
    $p.WaitForExit()
    $sw.Stop()
    return [pscustomobject]@{
        ExitCode = $p.ExitCode; Stdout = $outTask.Result; Stderr = $errTask.Result; Ms = $sw.ElapsedMilliseconds
    }
}

function Get-Median([double[]]$Values) {
    if (-not $Values -or $Values.Count -eq 0) { return $null }
    $s = $Values | Sort-Object
    $n = $s.Count
    if ($n % 2 -eq 1) { return [double]$s[[int](($n - 1) / 2)] }
    return ([double]$s[$n / 2 - 1] + [double]$s[$n / 2]) / 2
}

function Write-Log([string]$File, [string]$Title, $Result) {
    Add-Content -Path $File -Encoding UTF8 -Value ("===== " + $Title + "  (exit " + $Result.ExitCode + ", " + $Result.Ms + " ms)")
    Add-Content -Path $File -Encoding UTF8 -Value $Result.Stdout
    if ($Result.Stderr) {
        Add-Content -Path $File -Encoding UTF8 -Value "----- stderr"
        Add-Content -Path $File -Encoding UTF8 -Value $Result.Stderr
    }
}

function Pct([double]$New, [double]$Base) {
    if ($Base -eq 0) { return "" }
    return ("{0:+0.0;-0.0;0.0}%" -f ((($New - $Base) / $Base) * 100))
}

# ------------------------------------------------------------------- setup --

if (-not $JDK21_HOME) { $JDK21_HOME = Find-Jdk 21 }
if (-not $JDK25_HOME) { $JDK25_HOME = Find-Jdk 25 }
foreach ($pair in @(@('21', $JDK21_HOME), @('25', $JDK25_HOME))) {
    if (-not $pair[1] -or -not (Test-Path (Join-Path $pair[1] 'bin\java.exe'))) {
        throw ("JDK " + $pair[0] + " not found. Install it (see README.md) or set `$JDK" + $pair[0] + "_HOME in config.ps1.")
    }
}
$JDK = @{ '21' = $JDK21_HOME; '25' = $JDK25_HOME }

$stamp = Get-Date -Format 'yyyy-MM-dd_HHmm'
$Out = Join-Path $Root ("results\" + $stamp)
New-Item -ItemType Directory -Force -Path $Out | Out-Null
$Summary = New-Object System.Collections.Generic.List[string]
$Summary.Add("# Java 21 vs Java 25 benchmark results ($stamp)")
$Summary.Add("")

# Environment: exact JDK builds + hardware, needed for the article's "tested on" line.
$envFile = Join-Path $Out 'environment.txt'
$cpu = Get-CimInstance Win32_Processor | Select-Object -First 1
$cs = Get-CimInstance Win32_ComputerSystem
$os = Get-CimInstance Win32_OperatingSystem
$envLines = @(
    ("OS:   " + $os.Caption + " " + $os.Version),
    ("CPU:  " + $cpu.Name.Trim() + " (" + $cpu.NumberOfCores + " cores / " + $cpu.NumberOfLogicalProcessors + " threads)"),
    ("RAM:  " + [math]::Round($cs.TotalPhysicalMemory / 1GB, 1) + " GB")
)
foreach ($v in @('21', '25')) {
    $r = Invoke-Jdk $JDK[$v] @('-version') $Root
    $envLines += ("JDK " + $v + ": " + $JDK[$v])
    $envLines += (($r.Stderr -split "`r?`n") | Where-Object { $_ } | ForEach-Object { "      " + $_ })
}
$envLines | Set-Content -Path $envFile -Encoding UTF8
$Summary.Add("## Test environment")
$Summary.Add('```')
$envLines | ForEach-Object { $Summary.Add($_) }
$Summary.Add('```')
$Summary.Add("")
Write-Host ($envLines -join "`n")
Write-Host ""

# ------------------------------------------------------- 1. pinning (JEP 491) --

if ($Only -contains 'pinning') {
    Write-Host "== Virtual thread pinning benchmark" -ForegroundColor Cyan
    $dir = Join-Path $Root 'benchmarks\pinning'
    $log = Join-Path $Out 'pinning.log'
    $rows = @()
    foreach ($v in @('21', '25')) {
        Write-Host ("   JDK " + $v + " ...")
        $r = Invoke-Jdk $JDK[$v] @('PinningBenchmark.java', "$PINNING_TASKS", "$PINNING_SLEEP_MS", "$PINNING_ROUNDS") $dir
        Write-Log $log ("JDK " + $v) $r
        if ($r.ExitCode -ne 0) { Write-Warning ("Pinning benchmark failed on JDK " + $v + " - see " + $log); continue }
        foreach ($line in ($r.Stdout -split "`r?`n" | Where-Object { $_ -like 'RESULT,*' })) {
            $f = $line.Split(',')
            $rows += [pscustomobject]@{ jdk = $f[1]; mode = $f[2]; tasks = [int]$f[3]; sleepMs = [int]$f[4]
                                        cores = [int]$f[5]; round = [int]$f[6]; elapsedMs = [long]$f[7] }
        }
    }
    $rows | Export-Csv -Path (Join-Path $Out 'pinning.csv') -NoTypeInformation -Encoding UTF8
    if ($rows.Count -gt 0) {
        $cores = $rows[0].cores
        $Summary.Add("## Virtual thread pinning ($PINNING_TASKS virtual threads, each blocks $PINNING_SLEEP_MS ms while holding a lock; $cores cores)")
        $Summary.Add("")
        $Summary.Add("| Lock type | Java 21 (median ms) | Java 25 (median ms) | Change |")
        $Summary.Add("|---|---|---|---|")
        foreach ($mode in @('synchronized', 'reentrantlock')) {
            $m21 = Get-Median ($rows | Where-Object { $_.jdk -eq '21' -and $_.mode -eq $mode } | ForEach-Object { $_.elapsedMs })
            $m25 = Get-Median ($rows | Where-Object { $_.jdk -eq '25' -and $_.mode -eq $mode } | ForEach-Object { $_.elapsedMs })
            $Summary.Add(("| {0} | {1:N0} | {2:N0} | {3} |" -f $mode, $m21, $m25, (Pct $m25 $m21)))
        }
        $Summary.Add("")
        $Summary.Add("Expected: synchronized is slow on 21 (pinned, about tasks/cores x sleep) and fast on 25 (JEP 491). ReentrantLock is fast on both.")
        $Summary.Add("")
    }
}

# --------------------------------------------- 2. heap / compact headers (JEP 519) --

if ($Only -contains 'heap') {
    Write-Host "== Heap benchmark (compact object headers)" -ForegroundColor Cyan
    $dir = Join-Path $Root 'benchmarks\heap'
    $log = Join-Path $Out 'heap.log'
    $variants = @(
        @{ name = 'Java 21'; jdk = '21'; flags = @() },
        @{ name = 'Java 25'; jdk = '25'; flags = @() },
        @{ name = 'Java 25 + compact object headers'; jdk = '25'; flags = @('-XX:+UseCompactObjectHeaders') }
    )
    $rows = @()
    foreach ($var in $variants) {
        for ($i = 1; $i -le $HEAP_REPEATS; $i++) {
            Write-Host ("   " + $var.name + " run " + $i + " ...")
            $heapArgs = @("-Xms$HEAP_XMX", "-Xmx$HEAP_XMX", '-XX:+UseG1GC') + $var.flags + @('ObjectHeapBenchmark.java', "$HEAP_OBJECTS")
            $r = Invoke-Jdk $JDK[$var.jdk] $heapArgs $dir
            Write-Log $log ($var.name + " run " + $i) $r
            $line = ($r.Stdout -split "`r?`n" | Where-Object { $_ -like 'RESULT,*' } | Select-Object -First 1)
            if (-not $line) { Write-Warning ("Heap benchmark failed for " + $var.name + " - see " + $log); continue }
            $f = $line.Split(',')
            $rows += [pscustomobject]@{ variant = $var.name; jdk = $f[1]; mode = $f[2]; objects = [long]$f[3]
                                        retainedBytes = [long]$f[4]; bytesPerObject = [double]$f[5]; run = $i }
        }
    }
    $rows | Export-Csv -Path (Join-Path $Out 'heap.csv') -NoTypeInformation -Encoding UTF8
    if ($rows.Count -gt 0) {
        $Summary.Add(("## Heap used by {0:N0} small objects (record Point(int x, int y)), -Xmx{1}, G1" -f $HEAP_OBJECTS, $HEAP_XMX))
        $Summary.Add("")
        $Summary.Add("| Variant | Retained heap (median MB) | Bytes per object | vs Java 21 |")
        $Summary.Add("|---|---|---|---|")
        $base = $null
        foreach ($var in $variants) {
            $sel = $rows | Where-Object { $_.variant -eq $var.name }
            if (-not $sel) { continue }
            $mb = (Get-Median ($sel | ForEach-Object { $_.retainedBytes })) / 1MB
            $bpo = Get-Median ($sel | ForEach-Object { $_.bytesPerObject })
            if ($null -eq $base) { $base = $mb }
            $Summary.Add(("| {0} | {1:N1} | {2:N1} | {3} |" -f $var.name, $mb, $bpo, (Pct $mb $base)))
        }
        $Summary.Add("")
        $Summary.Add("Expected: about 24 bytes per object by default and about 16 with compact headers (JEP 519).")
        $Summary.Add("")
    }
}

# ------------------------------------------ 3. Spring Boot startup (JEP 483/514/515) --

if ($Only -contains 'startup') {
    Write-Host "== Spring Boot startup benchmark" -ForegroundColor Cyan
    $proj = Join-Path $Root 'benchmarks\startup'
    $log = Join-Path $Out 'startup.log'
    $jar = Join-Path $proj 'target\startup-bench.jar'
    $ext = Join-Path $proj 'target\extracted'

    # The JVM writes CDS/AOT archives (app21.jsa, app.aot) as read-only files. On Windows that makes
    # "mvn clean" and Remove-Item fail on the next run, so clear the flag first.
    $target = Join-Path $proj 'target'
    if (Test-Path $target) {
        Get-ChildItem $target -Recurse -File -Force | Where-Object { $_.IsReadOnly } | ForEach-Object { $_.IsReadOnly = $false }
    }

    if (-not $SkipBuild -or -not (Test-Path $jar)) {
        Write-Host "   building with Maven (JDK 25, --release 21) ..."
        $oldJavaHome = $env:JAVA_HOME
        $env:JAVA_HOME = $JDK['25']
        $pom = Join-Path $proj 'pom.xml'
        cmd /c "mvn -q -B -f `"$pom`" clean package -DskipTests > `"$Out\maven-build.log`" 2>&1"
        $mvnExit = $LASTEXITCODE
        $env:JAVA_HOME = $oldJavaHome
        if ($mvnExit -ne 0) { throw "Maven build failed - see $Out\maven-build.log" }
    }

    # Extract the fat jar (Spring Boot's recommended layout for CDS / AOT cache); same layout for every variant.
    if (Test-Path $ext) { Remove-Item -Recurse -Force $ext }
    $r = Invoke-Jdk $JDK['25'] @('-Djarmode=tools', '-jar', $jar, 'extract', '--destination', $ext) $proj
    Write-Log $log 'extract' $r
    if ($r.ExitCode -ne 0) { throw "Jar extraction failed - see $log" }
    $appJar = Join-Path $ext 'startup-bench.jar'
    $exit = '-Dspring.context.exit=onRefresh'

    $variants = New-Object System.Collections.Generic.List[object]
    $variants.Add(@{ name = 'Java 21'; jdk = '21'; flags = @(); train = $null })
    if ($INCLUDE_JDK21_CDS) {
        $variants.Add(@{ name = 'Java 21 + AppCDS'; jdk = '21'; flags = @('-XX:SharedArchiveFile=app21.jsa')
                         train = @('-XX:ArchiveClassesAtExit=app21.jsa') ; artifact = 'app21.jsa' })
    }
    $variants.Add(@{ name = 'Java 25'; jdk = '25'; flags = @(); train = $null })
    $variants.Add(@{ name = 'Java 25 + AOT cache'; jdk = '25'; flags = @('-XX:AOTCache=app.aot')
                     train = @('-XX:AOTCacheOutput=app.aot'); artifact = 'app.aot' })

    $rows = @()
    foreach ($var in $variants) {
        if ($var.train) {
            Write-Host ("   " + $var.name + ": training run ...")
            $artifactPath = Join-Path $ext $var.artifact
            if (Test-Path $artifactPath) { Remove-Item -Force $artifactPath }
            $r = Invoke-Jdk $JDK[$var.jdk] ($var.train + @($exit, '-jar', $appJar)) $ext
            Write-Log $log ($var.name + " training") $r
            if (-not (Test-Path $artifactPath)) { Write-Warning ("No " + $var.artifact + " produced - see " + $log); continue }
        }
        $argsList = $var.flags + @($exit, '-jar', $appJar)
        $r = Invoke-Jdk $JDK[$var.jdk] $argsList $ext   # warm-up (file cache), discarded
        Write-Log $log ($var.name + " warm-up") $r
        for ($i = 1; $i -le $STARTUP_RUNS; $i++) {
            $r = Invoke-Jdk $JDK[$var.jdk] $argsList $ext
            Write-Log $log ($var.name + " run " + $i) $r
            $started = $null
            $m = [regex]::Match($r.Stdout, 'Started StartupApp in ([\d.]+) seconds')
            if ($m.Success) { $started = [double]$m.Groups[1].Value }
            $rows += [pscustomobject]@{ variant = $var.name; run = $i; processMs = $r.Ms; startedLogSeconds = $started; exitCode = $r.ExitCode }
            Write-Host ("   " + $var.name + " run " + $i + ": " + $r.Ms + " ms")
        }
    }
    $rows | Export-Csv -Path (Join-Path $Out 'startup.csv') -NoTypeInformation -Encoding UTF8
    if ($rows.Count -gt 0) {
        $Summary.Add("## Spring Boot 4.2 web app startup ($STARTUP_RUNS runs each, process start to context ready)")
        $Summary.Add("")
        $Summary.Add("| Variant | Median (ms) | Fastest (ms) | Slowest (ms) | vs Java 21 |")
        $Summary.Add("|---|---|---|---|---|")
        $base = $null
        foreach ($var in $variants) {
            $vals = @($rows | Where-Object { $_.variant -eq $var.name } | ForEach-Object { [double]$_.processMs })
            if ($vals.Count -eq 0) { continue }
            $med = Get-Median $vals
            if ($null -eq $base) { $base = $med }
            $Summary.Add(("| {0} | {1:N0} | {2:N0} | {3:N0} | {4} |" -f $var.name, $med,
                          ($vals | Measure-Object -Minimum).Minimum, ($vals | Measure-Object -Maximum).Maximum, (Pct $med $base)))
        }
        $Summary.Add("")
        $Summary.Add("Same jar (compiled with --release 21), extracted layout, -Dspring.context.exit=onRefresh. Times are whole-process wall clock.")
        $Summary.Add("")
    }
}

# ------------------------------------------------------- 4. upgrade checks --

if ($Only -contains 'upgrade') {
    Write-Host "== Upgrade checks" -ForegroundColor Cyan
    $dir = Join-Path $Root 'benchmarks\upgrade-check'
    $log = Join-Path $Out 'upgrade-check.log'
    $Summary.Add("## Upgrade checks (UpgradeBreakers.java)")
    $Summary.Add("")
    foreach ($v in @('21', '25')) {
        foreach ($flags in @(@(), @('-Djava.security.manager=allow'))) {
            $title = "JDK " + $v + " " + ($flags -join ' ')
            $r = Invoke-Jdk $JDK[$v] ($flags + @('UpgradeBreakers.java')) $dir
            Write-Log $log $title $r
            $Summary.Add("### " + $title.Trim())
            $Summary.Add('```')
            (($r.Stdout + "`n" + $r.Stderr) -split "`r?`n") | Where-Object { $_ -and $_ -notmatch '^Note: ' } | ForEach-Object { $Summary.Add($_) }
            $Summary.Add('```')
        }
    }
    # jdeps: JDK-internal API use in the app and its dependencies (needs the startup jar to be built/extracted).
    $ext = Join-Path $Root 'benchmarks\startup\target\extracted'
    if (Test-Path $ext) {
        $jars = @(Join-Path $ext 'startup-bench.jar') + @(Get-ChildItem (Join-Path $ext 'lib') -Filter *.jar | ForEach-Object { $_.FullName })
        $r = Invoke-Jdk $JDK['25'] (@('--jdk-internals', '--multi-release', '25', '--ignore-missing-deps') + $jars) $Root 'jdeps'
        Write-Log $log 'jdeps --jdk-internals (startup app + dependencies)' $r
        $Summary.Add("### jdeps --jdk-internals on the Spring Boot app and its dependencies")
        $Summary.Add('```')
        $txt = ($r.Stdout + $r.Stderr).Trim()
        if (-not $txt) { $txt = "(no JDK-internal API use found)" }
        ($txt -split "`r?`n") | Select-Object -First 40 | ForEach-Object { $Summary.Add($_) }
        $Summary.Add('```')
    }
    $Summary.Add("")
}

$summaryFile = Join-Path $Out 'summary.md'
$Summary | Set-Content -Path $summaryFile -Encoding UTF8
Write-Host ""
Write-Host ("Done. Summary: " + $summaryFile) -ForegroundColor Green
