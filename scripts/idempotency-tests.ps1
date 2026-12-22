param(
    [string]$Api = "http://127.0.0.1:8080"
)

$ErrorActionPreference = "Stop"

Write-Host "BANKCORE IDEMPOTENCY TEST" -ForegroundColor Cyan

function Assert-Test {
    param(
        [bool]$Condition,
        [string]$Name
    )

    if (-not $Condition) {
        throw "FAIL: $Name"
    }

    Write-Host "PASS: $Name" -ForegroundColor Green
}

function New-TestCustomer {

    $suffix = [Guid]::NewGuid().ToString("N")

    $body = @{
        fullName = "Idempotency Test Customer"
        email = "idem-$suffix@bankcore.example"
        password = "Test@$suffix"
    } | ConvertTo-Json

    $registration = Invoke-RestMethod `
        -Uri "$Api/api/auth/register" `
        -Method Post `
        -ContentType "application/json" `
        -Body $body

    return @{
        Authorization = "Bearer $($registration.accessToken)"
    }
}

function New-TestAccount {
    param([hashtable]$Headers)

    Invoke-RestMethod `
        -Uri "$Api/api/accounts" `
        -Method Post `
        -Headers $Headers `
        -ContentType "application/json" `
        -Body '{"accountType":"SAVINGS"}'
}

function Invoke-Deposit {
    param(
        [hashtable]$Headers,
        [string]$Key,
        [long]$AccountId,
        [decimal]$Amount
    )

    $requestHeaders = $Headers.Clone()
    $requestHeaders["Idempotency-Key"] = $Key

    $body = @{
        accountId = $AccountId
        amount = $Amount
        description = "Idempotency verification"
    } | ConvertTo-Json -Compress

    try {
        $response = Invoke-WebRequest `
            -Uri "$Api/api/transactions/deposit" `
            -Method Post `
            -Headers $requestHeaders `
            -ContentType "application/json" `
            -Body $body `
            -UseBasicParsing `
            -TimeoutSec 30 `
            -ErrorAction Stop

        return [PSCustomObject]@{
            Status = [int]$response.StatusCode
            Reference = (
                $response.Content | ConvertFrom-Json
            ).referenceNumber
        }
    }
    catch {
        if (-not $_.Exception.Response) {
            throw
        }

        return [PSCustomObject]@{
            Status = [int]$_.Exception.Response.StatusCode
            Reference = $null
        }
    }
}

# Create isolated test fixtures

$headers = New-TestCustomer
$account = New-TestAccount $headers
$otherAccount = New-TestAccount $headers

$key = [Guid]::NewGuid().ToString()

Write-Host "Test account: $($account.id)"

# Test 1: Sequential replay

$first = Invoke-Deposit $headers $key $account.id 500
$replay = Invoke-Deposit $headers $key $account.id 500

Assert-Test (
    $first.Status -eq 201 -and
    $replay.Status -eq 201 -and
    $first.Reference -and
    $first.Reference -eq $replay.Reference
) "Sequential duplicate returns original reference"

# Test 2: Different amount with same key

$conflict = Invoke-Deposit $headers $key $account.id 600

Assert-Test (
    $conflict.Status -eq 409
) "Different amount with same key rejected"

# Test 3: Different account with same key

$accountConflict = Invoke-Deposit `
    $headers $key $otherAccount.id 500

Assert-Test (
    $accountConflict.Status -eq 409
) "Different account with same key rejected"

# Test 4: Concurrent duplicate requests

$concurrentKey = [Guid]::NewGuid().ToString()

$worker = {
    param($Api,$Authorization,$Key,$AccountId,$StartAt)

    $headers = @{
        Authorization = $Authorization
        "Idempotency-Key" = $Key
    }

    $body = @{
        accountId = $AccountId
        amount = 250
        description = "Concurrent idempotency verification"
    } | ConvertTo-Json -Compress

    while ([DateTime]::UtcNow -lt $StartAt) {
        Start-Sleep -Milliseconds 10
    }

    try {
        $response = Invoke-WebRequest `
            -Uri "$Api/api/transactions/deposit" `
            -Method Post `
            -Headers $headers `
            -ContentType "application/json" `
            -Body $body `
            -UseBasicParsing `
            -TimeoutSec 30 `
            -ErrorAction Stop

        [PSCustomObject]@{
            Status = [int]$response.StatusCode
            Reference = (
                $response.Content | ConvertFrom-Json
            ).referenceNumber
        }
    }
    catch {
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
        } else {
            $status = 0
        }

        [PSCustomObject]@{
            Status = $status
            Reference = $null
        }
    }
}

$startAt = [DateTime]::UtcNow.AddSeconds(15)

$jobs = @()

try {
    $jobs += Start-Job -ScriptBlock $worker `
        -ArgumentList $Api,$headers.Authorization,$concurrentKey,$account.id,$startAt

    $jobs += Start-Job -ScriptBlock $worker `
        -ArgumentList $Api,$headers.Authorization,$concurrentKey,$account.id,$startAt

    $jobs | Wait-Job | Out-Null

    $results = @($jobs | Receive-Job)
}
finally {
    $jobs | Remove-Job -Force
}

$results | Format-Table Status,Reference -AutoSize

Assert-Test (
    $results.Count -eq 2 -and
    $results[0].Status -eq 201 -and
    $results[1].Status -eq 201 -and
    $results[0].Reference -and
    $results[0].Reference -eq $results[1].Reference
) "Concurrent duplicates return one transaction reference"

# Test 5: Financial integrity

$balance = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$($account.id)/balance" `
    -Headers $headers

$history = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$($account.id)/transactions" `
    -Headers $headers

$otherBalance = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$($otherAccount.id)/balance" `
    -Headers $headers

Assert-Test (
    $balance.balance -eq 750 -and
    $history.totalElements -eq 2 -and
    $otherBalance.balance -eq 0
) "Balance and ledger remain consistent"

# Test 6: Customer isolation

$secondHeaders = New-TestCustomer
$secondAccount = New-TestAccount $secondHeaders

$isolated = Invoke-Deposit `
    $secondHeaders $key $secondAccount.id 300

$secondBalance = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$($secondAccount.id)/balance" `
    -Headers $secondHeaders

$secondHistory = Invoke-RestMethod `
    -Uri "$Api/api/accounts/$($secondAccount.id)/transactions" `
    -Headers $secondHeaders

Assert-Test (
    $isolated.Status -eq 201 -and
    $isolated.Reference -and
    $isolated.Reference -ne $first.Reference -and
    $secondBalance.balance -eq 300 -and
    $secondHistory.totalElements -eq 1
) "Idempotency keys isolated between customers"

[PSCustomObject]@{
    PrimaryAccount = $account.id
    FinalBalance = $balance.balance
    TransactionCount = $history.totalElements
    OtherAccountBalance = $otherBalance.balance
    SecondCustomerBalance = $secondBalance.balance
    TestsPassed = 6
} | Format-List

Write-Host "ALL IDEMPOTENCY TESTS PASSED" -ForegroundColor Green
