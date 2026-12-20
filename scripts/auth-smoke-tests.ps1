function Test-BankCoreApi {

    param(
        [string]$Name,
        [string]$Uri,
        [string]$Method = "GET",
        [hashtable]$Headers = @{},
        [string]$Body,
        [int]$Expected
    )

    $params = @{
        Uri = $Uri
        Method = $Method
        Headers = $Headers
        UseBasicParsing = $true
        ErrorAction = "Stop"
    }

    if ($Body) {
        $params.Body = $Body
        $params.ContentType = "application/json"
    }

    try {
        $response = Invoke-WebRequest @params
        $actual = [int]$response.StatusCode
    }
    catch {
        if ($_.Exception.Response) {
            $actual = [int]$_.Exception.Response.StatusCode
        } else {
            $actual = 0
        }
    }

    [PSCustomObject]@{
        Test = $Name
        Expected = $Expected
        Actual = $actual
        Result = $(if ($actual -eq $Expected) {
            "PASS"
        } else {
            "FAIL"
        })
    }

}

$ErrorActionPreference = "Stop"

$api = "http://127.0.0.1:8080"

$email = "smoke-$([guid]::NewGuid().ToString('N'))@example.com"
$password = "BankCoreDemo@123"

$registerBody = @{
    fullName = "BankCore Smoke Test"
    email = $email
    password = $password
} | ConvertTo-Json

$registration = Invoke-WebRequest `
    -Uri "$api/api/auth/register" `
    -Method POST `
    -ContentType "application/json" `
    -Body $registerBody `
    -UseBasicParsing

if ($registration.StatusCode -ne 201) {
    throw "Customer registration failed"
}

$loginBody = @{
    email = $email
    password = $password
} | ConvertTo-Json

$wrongLogin = @{
    email = $email
    password = "WrongPassword123"
} | ConvertTo-Json

$invalidRegister = @{
    fullName = ""
    email = "invalid-email"
    password = "123"
} | ConvertTo-Json

$loginResult = Invoke-RestMethod `
    -Uri "$api/api/auth/login" `
    -Method Post `
    -ContentType "application/json" `
    -Body $loginBody

$headers = @{
    Authorization = "Bearer $($loginResult.accessToken)"
}

$invalidHeaders = @{
    Authorization = "Bearer invalid.jwt.token"
}

$results = @(
    Test-BankCoreApi -Name "Public health endpoint" -Uri "$api/api/health" -Expected 200
    Test-BankCoreApi -Name "Duplicate registration" -Uri "$api/api/auth/register" -Method POST -Body $registerBody -Expected 409
    Test-BankCoreApi -Name "Valid login" -Uri "$api/api/auth/login" -Method POST -Body $loginBody -Expected 200
    Test-BankCoreApi -Name "Incorrect password" -Uri "$api/api/auth/login" -Method POST -Body $wrongLogin -Expected 401
    Test-BankCoreApi -Name "Profile without token" -Uri "$api/api/auth/me" -Expected 401
    Test-BankCoreApi -Name "Profile with valid JWT" -Uri "$api/api/auth/me" -Headers $headers -Expected 200
    Test-BankCoreApi -Name "Invalid JWT rejection" -Uri "$api/api/auth/me" -Headers $invalidHeaders -Expected 401
    Test-BankCoreApi -Name "Customer denied admin route" -Uri "$api/api/admin/test" -Headers $headers -Expected 403
    Test-BankCoreApi -Name "Invalid registration input" -Uri "$api/api/auth/register" -Method POST -Body $invalidRegister -Expected 400
)

$results | Format-Table -AutoSize

$passed = @($results | Where-Object Result -eq "PASS").Count

Write-Host "Passed: $passed/$($results.Count)"

if ($passed -ne $results.Count) {
    exit 1
}

exit 0
