# Runs the three saga scenarios against the running services and prints what happened.
# Usage (after start-all.ps1 and all services are up):   .\demo.ps1
# Works on Windows PowerShell 5.1 and PowerShell 7+.

$Saga      = "http://localhost:8080"
$Order     = "http://localhost:8081"
$Payment   = "http://localhost:8082"
$Inventory = "http://localhost:8083"

function Invoke-Saga($title, $body) {
    Write-Host ""
    Write-Host ("=" * 90) -ForegroundColor Cyan
    Write-Host " $title" -ForegroundColor Cyan
    Write-Host ("=" * 90) -ForegroundColor Cyan
    Write-Host "POST /saga/orders  $($body | ConvertTo-Json -Compress)"

    $json = $body | ConvertTo-Json
    try {
        $saga = Invoke-RestMethod -Method Post -Uri "$Saga/saga/orders" -ContentType "application/json" -Body $json
    } catch {
        # 409 = saga was compensated; the saga state is still in the response body
        $raw = $_.ErrorDetails.Message
        if (-not $raw -and $_.Exception.Response) {
            $stream = $_.Exception.Response.GetResponseStream()
            $stream.Position = 0
            $raw = (New-Object System.IO.StreamReader($stream)).ReadToEnd()
        }
        if (-not $raw) { Write-Host "Request failed: $($_.Exception.Message)" -ForegroundColor Red; return }
        $saga = $raw | ConvertFrom-Json
    }

    $color = if ($saga.status -eq "COMPLETED") { "Green" } else { "Yellow" }
    Write-Host ""
    Write-Host "Saga #$($saga.sagaId)  status = $($saga.status)   orderId = $($saga.orderId)" -ForegroundColor $color
    if ($saga.failureReason) { Write-Host "Reason: $($saga.failureReason)" -ForegroundColor Red }
    $saga.steps | Format-Table @{L="Step";E={$_.step}}, @{L="Phase";E={$_.phase}}, @{L="Outcome";E={$_.outcome}}, @{L="Message";E={$_.message}} -AutoSize -Wrap
}

function Show-State {
    Write-Host ""
    Write-Host ("-" * 90) -ForegroundColor DarkCyan
    Write-Host " STATE OF EACH SERVICE'S OWN DATABASE" -ForegroundColor DarkCyan
    Write-Host ("-" * 90) -ForegroundColor DarkCyan
    Write-Host "Orders (order-service :8081)"
    Invoke-RestMethod "$Order/orders" | Format-Table id, customerId, productId, quantity, amount, status -AutoSize
    Write-Host "Payments (payment-service :8082)"
    Invoke-RestMethod "$Payment/payments" | Format-Table id, orderId, amount, status, transactionRef, refundRef -AutoSize
    Write-Host "Reservations (inventory-service :8083)"
    Invoke-RestMethod "$Inventory/inventory/reservations" | Format-Table id, orderId, productId, quantity, status -AutoSize
    Write-Host "Products (inventory-service :8083)"
    Invoke-RestMethod "$Inventory/inventory/products" | Format-Table productId, name, availableQuantity -AutoSize
}

# Scenario 1 - happy path: every step succeeds
Invoke-Saga "SCENARIO 1: Happy path - Pixel Phone is in stock" `
    @{ customerId = "CUST-1"; productId = "PHONE-001"; quantity = 1; amount = 20000 }

# Scenario 2 - THE classic case: Order OK, Payment OK, Inventory FAILS -> refund + cancel
Invoke-Saga "SCENARIO 2: Inventory fails - Galaxy Phone is OUT OF STOCK -> refund payment, cancel order" `
    @{ customerId = "CUST-2"; productId = "PHONE-002"; quantity = 1; amount = 20000 }

# Scenario 3 - payment fails: only the order needs compensating
Invoke-Saga "SCENARIO 3: Payment fails - Rs. 75000 exceeds the Rs. 50000 limit -> cancel order only" `
    @{ customerId = "CUST-3"; productId = "PHONE-001"; quantity = 1; amount = 75000 }

Show-State
