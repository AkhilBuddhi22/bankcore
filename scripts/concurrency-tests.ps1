param(
    [string]$Api = "http://127.0.0.1:8080"
)

$ErrorActionPreference = "Stop"

Write-Host "BANKCORE CONCURRENCY TEST" -ForegroundColor Cyan

# Create an isolated test customer.
$email = "concurrency-$([Guid]::NewGuid().ToString('N'))@bankcore.example"
$password = "Test@$([Guid]::NewGuid().ToString('N'))"

$registration = @{
    fullName = "Concurrency Test Customer"
    email = $email
    password = $password
} | ConvertTo-Json

$user = Invoke-RestMethod `
    -Uri "$Api/api/auth/register" `
    -Method Post `
    -ContentType "application/json" `
    -Body $registration

$headers = @{
    Authorization = "Bearer $($user.accessToken)"
}

# Create an isolated savings account.
$account = Invoke-RestMethod `
    -Uri "$Api/api/accounts" `
    -Method Post `
    -Headers $headers `
    -ContentType "application/json" `
    -Body '{"accountType":"SAVINGS"}'

$accountId = $account.id

# Fund the account with INR 1000.
$fundHeaders = $headers.Clone()
$fundHeaders["Idempotency-Key"] = [Guid]::NewGuid().ToString()

$fundBody = @{
    accountId = $accountId
    amount = 1000.00
    description = "Concurrency test funding"
} | ConvertTo-Json

Invoke-RestMethod `
    -Uri "$Api/api/transactions/deposit" `
    -Method Post `
    -Headers $fundHeaders `
    -ContentType "application/json" `
    -Body $fundBody | Out-Null

Write-Host "Initial balance: INR 1000"

# Both requests attempt to withdraw INR 800.
$body = @{
    accountId = $accountId
    amount = 800.00
    description = "Concurrent withdrawal test"
} | ConvertTo-Json -Compress

$worker = {
    param($Api, $Authorization, $Body, $Name, $StartAt)

    $key = [Guid]::NewGuid().ToString()

    while ([DateTime]::UtcNow -lt $StartAt) {
        Start-Sleep -Milliseconds 10
    }

    $started = [DateTime]::UtcNow

    $status = $Body | curl.exe -sS `
        --max-time 30 `
        -o NUL `
        -w "%{http_code}" `
        -X POST "$Api/api/transactions/withdraw" `
        -H "Authorization: $Authorization" `
        -H "Idempotency-Key: $key" `
        -H "Content-Type: application/json" `
        --data-binary "@-"

    $code = 0
    if ($LASTEXITCODE -eq 0) {
        $code = [int]($status -join "")
    }

    [PSCustomObject]@{
        Request = $Name
        StatusCode = $code
        StartedAt = $started.ToString("HH:mm:ss.fff")
        DurationMs = [math]::Round(
            ([DateTime]::UtcNow - $started).TotalMilliseconds, 2
        )
    }
}

$startAt = [DateTime]::UtcNow.AddSeconds(15)
$jobs = @()

try {
    $jobs += Start-Job -ScriptBlock $worker `
        -ArgumentList $Api,$headers.Authorization,$body,"Withdrawal-A",$startAt

    $jobs += Start-Job -ScriptBlock $worker `
        -ArgumentList $Api,$headers.Authorization,$body,"Withdrawal-B",$startAt

    $jobs | Wait-Job | Out-Null
    $results = @($jobs | Receive-Job)
}
finally {
    $jobs | Remove-Job -Force
}

$results | Format-Table -AutoSize

$balance = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$accountId/balance" `
    -Headers $headers

$history = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$accountId/transactions?page=0&size=20" `
    -Headers $headers

$success = @(
    $results | Where-Object StatusCode -eq 201
).Count

$conflict = @(
    $results | Where-Object StatusCode -eq 409
).Count

$passed = (
    $results.Count -eq 2 -and
    $success -eq 1 -and
    $conflict -eq 1 -and
    [decimal]$balance.balance -eq 200.00 -and
    $history.totalElements -eq 2
)

[PSCustomObject]@{
    AccountId = $accountId
    InitialBalance = 1000.00
    FinalBalance = $balance.balance
    SuccessfulWithdrawals = $success
    RejectedWithdrawals = $conflict
    TransactionCount = $history.totalElements
    DoubleSpendingPrevented = $passed
} | Format-List

if (-not $passed) {
    throw "Concurrency test FAILED"
}

Write-Host "CONCURRENCY TEST PASSED" -ForegroundColor Green
