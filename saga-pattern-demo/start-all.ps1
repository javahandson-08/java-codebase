# Opens one PowerShell window per service so you can watch each service's logs side by side.
# Usage:  .\start-all.ps1      (builds first if the jars are missing)

$root = $PSScriptRoot
$services = @(
    @{ Name = "order-service";     Port = 8081 },
    @{ Name = "payment-service";   Port = 8082 },
    @{ Name = "inventory-service"; Port = 8083 },
    @{ Name = "saga-orchestrator"; Port = 8080 }
)

$missing = $services | Where-Object { -not (Test-Path "$root\$($_.Name)\target\$($_.Name)-1.0.0.jar") }
if ($missing) {
    Write-Host "Building all projects..." -ForegroundColor Cyan
    Push-Location $root
    mvn -q -DskipTests package
    Pop-Location
}

foreach ($s in $services) {
    $jar = "$root\$($s.Name)\target\$($s.Name)-1.0.0.jar"
    $title = "$($s.Name) :$($s.Port)"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='$title'; java -jar '$jar'"
    Write-Host "Started $title"
}

Write-Host ""
Write-Host "Wait ~15 seconds for all services to start, then run:  .\demo.ps1" -ForegroundColor Green
