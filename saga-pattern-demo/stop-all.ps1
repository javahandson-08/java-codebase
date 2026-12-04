# Stops whatever is listening on the four demo ports (8080-8083).
foreach ($port in 8080, 8081, 8082, 8083) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($conn) {
        Stop-Process -Id $conn.OwningProcess -Force
        Write-Host "Stopped process on port $port"
    }
}
