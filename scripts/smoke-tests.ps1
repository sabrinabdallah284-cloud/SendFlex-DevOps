$ErrorActionPreference = "Stop"

Write-Host "=== Functional Tests - SendFlex ==="

Write-Host "`nTest 1: API Service"
$applications = Invoke-RestMethod -Uri "http://localhost:8083/applications" -Method Get -TimeoutSec 30

if ($null -eq $applications) {
    throw "API Service test failed: empty response"
}

Write-Host "PASS: API Service is responding."

Write-Host "`nTest 2: Background Service"
$statistics = Invoke-RestMethod -Uri "http://localhost:8082/api/evaluations/statistiques" -Method Get -TimeoutSec 30

if ($null -eq $statistics -or $null -eq $statistics.totalEvaluations) {
    throw "Background Service test failed: invalid statistics response"
}

Write-Host "PASS: Background Service is responding."
Write-Host "Total evaluations: $($statistics.totalEvaluations)"

Write-Host "`nAll functional tests passed."
