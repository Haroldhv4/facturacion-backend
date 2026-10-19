#requires -Version 7.0
param(
    [Parameter(Mandatory)][string]$Base,
    [Parameter(Mandatory)][string]$Token,
    [Parameter(Mandatory)][guid]$Company,
    [Parameter(Mandatory)][guid]$Branch,
    [ValidateRange(8,200)][int]$Requests=40,
    [ValidateRange(1,8)][int]$Concurrency=4
)
$ErrorActionPreference='Stop'
$endpoint=[uri]$Base
if(!$endpoint.IsLoopback -or $endpoint.Scheme -ne 'http' -or $endpoint.UserInfo){throw 'Load smoke is restricted to the disposable loopback acceptance backend.'}
$today=Get-Date -Format 'yyyy-MM-dd'
$url="$Base/api/v1/companies/$Company/reports/totals?branchId=$Branch&kind=SALE&from=$today&to=$today"
$wall=[Diagnostics.Stopwatch]::StartNew()
$results=@(1..$Requests | ForEach-Object -ThrottleLimit $Concurrency -Parallel {
    $watch=[Diagnostics.Stopwatch]::StartNew()
    $ok=$false
    try {
        $result=Invoke-RestMethod -Uri $using:url -Headers @{Authorization="Bearer $using:Token"} -TimeoutSec 20 -MaximumRedirection 0
        # Validate persisted fixture totals, not just successful HTTP status.
        $ok=($result.total -eq 20 -and $result.documents -eq 1)
    } catch { $ok=$false }
    [pscustomobject]@{ok=$ok;milliseconds=$watch.Elapsed.TotalMilliseconds}
})
$wall.Stop()
$latencies=@($results.milliseconds | Sort-Object)
$failed=@($results | Where-Object {!$_.ok}).Count
$report=[ordered]@{
    kind='disposable-local-report-smoke';requests=$Requests;concurrency=$Concurrency
    failures=$failed;elapsedSeconds=[math]::Round($wall.Elapsed.TotalSeconds,3)
    requestsPerSecond=[math]::Round($Requests/$wall.Elapsed.TotalSeconds,2)
    p50Milliseconds=[math]::Round($latencies[[math]::Ceiling($Requests*0.5)-1],2)
    p95Milliseconds=[math]::Round($latencies[[math]::Ceiling($Requests*0.95)-1],2)
    maxMilliseconds=[math]::Round($latencies[-1],2)
}
$folder=Join-Path (Split-Path $PSScriptRoot -Parent) 'target'
New-Item -ItemType Directory -Path $folder -Force | Out-Null
$report | ConvertTo-Json | Set-Content (Join-Path $folder 'acceptance-load.json') -Encoding utf8
if($failed -ne 0){throw "Load smoke failed: $failed responses did not preserve expected totals."}
Write-Output "PASS LOAD: $Requests report reads; concurrency $Concurrency; p95 $($report.p95Milliseconds) ms. Local smoke, not production capacity certification."
