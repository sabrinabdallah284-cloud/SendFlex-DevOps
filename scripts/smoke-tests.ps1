
$ErrorActionPreference = "Stop"

$apiUrl = "http://localhost:8083"
$backgroundUrl = "http://localhost:8082"

Write-Host "=== Functional Tests - SendFlex ==="

if ([string]::IsNullOrWhiteSpace($env:SENDFLEX_API_KEY)) {
    throw "SENDFLEX_API_KEY is missing."
}

Write-Host "`nTest 1: Verify active application"

$applications = Invoke-RestMethod -Uri "$apiUrl/applications" -Method Get -TimeoutSec 30

$application = $applications | Where-Object { $_.id -eq 1 -and $_.statut -eq "ACTIVE" } | Select-Object -First 1

if ($null -eq $application) {
    throw "No active application found with ID 1."
}

Write-Host "PASS: Active application found."

Write-Host "`nTest 2: Submit a request"

$headers = @{
    "X-API-Key" = $env:SENDFLEX_API_KEY
    "Idempotency-Key" = [guid]::NewGuid().ToString()
}

$body = @{
    titre = "Jenkins Functional Test"
    montantMillimes = 150000
    fournisseurId = 1
} | ConvertTo-Json

$submittedRequest = Invoke-RestMethod -Uri "$apiUrl/v1/requests" -Method Post -Headers $headers -ContentType "application/json" -Body $body -TimeoutSec 60

if ($null -eq $submittedRequest.id -or $submittedRequest.statut -ne "SOUMISE") {
    throw "Request submission failed."
}

Write-Host "PASS: Request submitted. ID: $($submittedRequest.id)"

Write-Host "`nTest 3: Retrieve submitted request"

$retrievedRequest = Invoke-RestMethod -Uri "$apiUrl/v1/requests/$($submittedRequest.id)" -Method Get -Headers $headers -TimeoutSec 30

if ($retrievedRequest.id -ne $submittedRequest.id -or $retrievedRequest.titre -ne "Jenkins Functional Test") {
    throw "Request retrieval failed."
}

Write-Host "PASS: Request retrieved successfully."

Write-Host "`nTest 4: Verify Background Service statistics"

$statistics = Invoke-RestMethod -Uri "$backgroundUrl/api/evaluations/statistiques" -Method Get -TimeoutSec 30

if ($null -eq $statistics -or $null -eq $statistics.totalEvaluations) {
    throw "Background Service statistics test failed."
}

Write-Host "PASS: Background Service statistics available."
Write-Host "Total evaluations: $($statistics.totalEvaluations)"

Write-Host "`nAll functional tests passed."
