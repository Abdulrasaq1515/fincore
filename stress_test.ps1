Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
Add-Type -AssemblyName System.Net.Http

$BASE            = "http://localhost:8080"
$TRANSFER_AMOUNT = 100
$TOTAL_TRANSFERS = 100
$DEPOSIT_AMOUNT  = 20000  # 100 transfers * 100 NGN * safety margin

function Invoke-Api {
    param($method, $url, $body, $token)
    $h = @{ "Content-Type" = "application/json" }
    if ($token) { $h["Authorization"] = "Bearer $token" }
    $p = @{ Uri=$url; Method=$method; Headers=$h; ErrorAction="Stop" }
    if ($body) { $p["Body"] = ($body | ConvertTo-Json -Compress) }
    try { return Invoke-RestMethod @p }
    catch { return [PSCustomObject]@{ __error=$true; __status=$_.Exception.Response.StatusCode.value__ } }
}

Write-Host ""
Write-Host "===== FinCore Parallel Stress Test (velocity limit disabled) =====" -ForegroundColor Cyan
Write-Host "    Proving pessimistic locks prevent deadlocks under 100 concurrent transfers" -ForegroundColor Cyan
Write-Host ""

$ts     = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$emailA = "sa_$ts@test.com"
$emailB = "sb_$ts@test.com"

Invoke-Api POST "$BASE/api/v1/auth/register" @{email=$emailA;password="Password123!"} | Out-Null
Invoke-Api POST "$BASE/api/v1/auth/register" @{email=$emailB;password="Password123!"} | Out-Null

$tA = (Invoke-Api POST "$BASE/api/v1/auth/login" @{email=$emailA;password="Password123!"}).data.token
$tB = (Invoke-Api POST "$BASE/api/v1/auth/login" @{email=$emailB;password="Password123!"}).data.token
if (-not $tA -or -not $tB) { Write-Host "ERROR: Login failed" -ForegroundColor Red; exit 1 }

$wA = (Invoke-Api POST "$BASE/api/v1/wallets?currency=NGN" $null $tA).data
$wB = (Invoke-Api POST "$BASE/api/v1/wallets?currency=NGN" $null $tB).data
Write-Host "[SETUP] Alice: $($wA.accountNumber)  Bob: $($wB.accountNumber)" -ForegroundColor Green

Invoke-Api POST "$BASE/api/v1/payments/deposit" @{idempotencyKey="dep-a-$ts";amount=$DEPOSIT_AMOUNT;currency="NGN"} $tA | Out-Null
Invoke-Api POST "$BASE/api/v1/payments/deposit" @{idempotencyKey="dep-b-$ts";amount=$DEPOSIT_AMOUNT;currency="NGN"} $tB | Out-Null

$balA_before = [decimal](Invoke-Api GET "$BASE/api/v1/wallets/me" $null $tA).data.balance.amount
$balB_before = [decimal](Invoke-Api GET "$BASE/api/v1/wallets/me" $null $tB).data.balance.amount
Write-Host "[SETUP] Alice: $balA_before NGN  Bob: $balB_before NGN"
Write-Host "[TEST]  Firing $TOTAL_TRANSFERS concurrent transfers via async HttpClient..." -ForegroundColor Yellow

$handler = New-Object System.Net.Http.HttpClientHandler
$client  = New-Object System.Net.Http.HttpClient($handler)
$client.Timeout = [TimeSpan]::FromSeconds(30)
$tasks = [System.Collections.Generic.List[object]]::new()

for ($i = 0; $i -lt $TOTAL_TRANSFERS; $i++) {
    if ($i % 2 -eq 0) { $tok=$tA; $acc=$wB.accountNumber } else { $tok=$tB; $acc=$wA.accountNumber }
    $json = "{`"idempotencyKey`":`"s-$ts-$i`",`"creditAccountNumber`":`"$acc`",`"amount`":$TRANSFER_AMOUNT,`"currency`":`"NGN`",`"reference`":`"s$i`"}"
    $content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, "application/json")
    $req = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::Post, "$BASE/api/v1/transfers")
    $req.Headers.Add("Authorization", "Bearer $tok")
    $req.Content = $content
    $tasks.Add([PSCustomObject]@{ Index=$i; Task=$client.SendAsync($req) })
}

Write-Host "[TEST]  Waiting for all 100 responses..."
[System.Threading.Tasks.Task]::WaitAll(($tasks | ForEach-Object { $_.Task }))

$results = @()
foreach ($t in $tasks) {
    $resp   = $t.Task.Result
    $code   = [int]$resp.StatusCode
    $body   = $resp.Content.ReadAsStringAsync().Result
    $status = "UNKNOWN"
    try { $p = $body | ConvertFrom-Json; if ($p.data.status) { $status = $p.data.status } } catch {}
    $results += [PSCustomObject]@{ Index=$t.Index; Code=$code; Status=$status; OK=($code -ge 200 -and $code -lt 300) }
}
$client.Dispose()

$completed = ($results | Where-Object { $_.OK -and $_.Status -eq "COMPLETED" }).Count
$blocked   = ($results | Where-Object { $_.Code -eq 409 -or $_.Code -eq 403 }).Count
$errors    = ($results | Where-Object { $_.Code -ge 500 }).Count
$other     = $TOTAL_TRANSFERS - $completed - $blocked - $errors

Write-Host ""
Write-Host "---------- Results ----------" -ForegroundColor Cyan
Write-Host "  Total:          $TOTAL_TRANSFERS"
Write-Host "  COMPLETED:      $completed"   -ForegroundColor Green
Write-Host "  Blocked (409):  $blocked"     -ForegroundColor Yellow
if ($errors -gt 0) { Write-Host "  Server errors:  $errors" -ForegroundColor Red }
else               { Write-Host "  Server errors:  $errors" -ForegroundColor Green }
Write-Host "  Other:          $other"

$cEven=0; $cOdd=0
foreach ($r in $results) {
    if ($r.OK -and $r.Status -eq "COMPLETED") {
        if ($r.Index % 2 -eq 0) { $cEven++ } else { $cOdd++ }
    }
}

$expA = $balA_before - ($cEven * $TRANSFER_AMOUNT) + ($cOdd  * $TRANSFER_AMOUNT)
$expB = $balB_before - ($cOdd  * $TRANSFER_AMOUNT) + ($cEven * $TRANSFER_AMOUNT)
$actA = [decimal](Invoke-Api GET "$BASE/api/v1/wallets/me" $null $tA).data.balance.amount
$actB = [decimal](Invoke-Api GET "$BASE/api/v1/wallets/me" $null $tB).data.balance.amount
$dA   = [math]::Abs($expA - $actA)
$dB   = [math]::Abs($expB - $actB)

Write-Host ""
Write-Host "---------- Balance Check ----------" -ForegroundColor Cyan
Write-Host "  Alice->Bob: $cEven  Bob->Alice: $cOdd  Total settled: $($cEven+$cOdd)"
Write-Host "  Alice  expected=$expA  actual=$actA  drift=$dA"
Write-Host "  Bob    expected=$expB  actual=$actB  drift=$dB"
Write-Host ""

if ($errors -gt 0) {
    Write-Host "FAIL: $errors server errors" -ForegroundColor Red
} elseif ($dA -gt 0.001 -or $dB -gt 0.001) {
    Write-Host "FAIL: Balance drift. Alice=$dA  Bob=$dB" -ForegroundColor Red
} elseif ($completed -lt 50) {
    Write-Host "PARTIAL: Only $completed completed - check velocity limit is raised (FRAUD_VELOCITY_MAX_PER_HOUR)" -ForegroundColor Yellow
} else {
    Write-Host "PASS: $completed transfers completed. No deadlocks. No balance drift." -ForegroundColor Green
}
Write-Host ""
