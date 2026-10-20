#requires -Version 7.0
$ErrorActionPreference='Stop'
if(!$IsWindows){throw 'This test validates Windows DPAPI.'}
$root=Split-Path $PSScriptRoot -Parent
$testId=[guid]::NewGuid().ToString('N').Substring(0,12)
$project="facturacion-certification-test-$testId"
$fixture=[IO.Path]::GetFullPath((Join-Path $root "target/certification-$testId"))
$allowed=[IO.Path]::GetFullPath((Join-Path $root 'target'))+[IO.Path]::DirectorySeparatorChar
if(!$fixture.StartsWith($allowed,[StringComparison]::OrdinalIgnoreCase) -or (Test-Path -LiteralPath $fixture)){throw 'Unsafe or pre-existing acceptance directory.'}
$testAdminPassword=[guid]::NewGuid().ToString('N')
function Read-Host([string]$Prompt,[switch]$AsSecureString){
    if($AsSecureString){return ConvertTo-SecureString $testAdminPassword -AsPlainText -Force}
    if($Prompt -like 'Email*'){return 'certification-fixture@example.test'}
    throw 'Unexpected interactive prompt in automated acceptance.'
}
$names=@('DB_NAME','DB_USERNAME','DB_PASSWORD','DB_PORT','APP_PORT','APP_BOOTSTRAP_ENABLED','APP_BOOTSTRAP_EMAIL','APP_BOOTSTRAP_NAME','APP_BOOTSTRAP_PASSWORD','SRI_ENCRYPTION_KEY','SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')
$saved=@{};foreach($name in $names){$saved[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
$base='http://localhost:18881'
$store=Join-Path $fixture 'secrets.clixml'
$stage='network guard'
try{
    $networkRejected=$false
    try{& "$PSScriptRoot/certification-environment.ps1" -Action Start -AcceptanceId $testId -EnableCertificationNetwork}catch{$networkRejected=$true}
    if(!$networkRejected){throw 'Synthetic network guard failed.'}
    $stage='first start and DPAPI storage'
    & "$PSScriptRoot/certification-environment.ps1" -Action Start -AcceptanceId $testId
    $initial=Import-Clixml -LiteralPath $store
    $initialKey=[Net.NetworkCredential]::new('', $initial.EncryptionKey).Password
    if(!$initial.Initialized -or $initial.Password -or [IO.File]::ReadAllText($store).Contains($initialKey) -or [IO.File]::ReadAllText($store).Contains($testAdminPassword)){throw 'Secret store/bootstrap cleanup failed.'}
    $loginBody=@{email='certification-fixture@example.test';password=$testAdminPassword}|ConvertTo-Json
    $stage='initial HTTP login and persisted company'
    $session=Invoke-RestMethod "$base/api/v1/auth/login" -Method Post -ContentType 'application/json' -Body $loginBody -TimeoutSec 30
    $company=Invoke-RestMethod "$base/api/v1/companies" -Method Post -Headers @{Authorization="Bearer $($session.accessToken)"} -ContentType 'application/json' -Body '{"ruc":"1799999999001","legalName":"Synthetic restart fixture"}' -TimeoutSec 30
    & "$PSScriptRoot/certification-environment.ps1" -Action Stop -AcceptanceId $testId
    $stage='restart after interrupted bootstrap bookkeeping'
    # Simulate a crash after user creation but before the local Initialized flag was saved.
    $initial.Initialized=$false;$initial.Password=ConvertTo-SecureString $testAdminPassword -AsPlainText -Force
    $initial | Export-Clixml -LiteralPath $store
    & "$PSScriptRoot/certification-environment.ps1" -Action Start -AcceptanceId $testId
    $restored=Import-Clixml -LiteralPath $store
    if(!$restored.Initialized -or $restored.Password -or [Net.NetworkCredential]::new('', $restored.EncryptionKey).Password -cne $initialKey){throw 'Restart changed the master key or failed bootstrap recovery.'}
    $session=Invoke-RestMethod "$base/api/v1/auth/login" -Method Post -ContentType 'application/json' -Body $loginBody -TimeoutSec 30
    $persisted=Invoke-RestMethod "$base/api/v1/companies/$($company.id)" -Headers @{Authorization="Bearer $($session.accessToken)"} -TimeoutSec 30
    if($persisted.legalName -ne 'Synthetic restart fixture'){throw 'Persisted company lost after restart.'}
    Write-Output 'PASS CERTIFICATION LIFECYCLE: isolated Windows DPAPI, bootstrap completion, crash recovery, stable master key, stop/start data persistence, synthetic SRI network guard.'
}catch{throw "Synthetic certification lifecycle acceptance failed at $stage; preserve the sanitized test log for diagnosis."}
finally{
    try{
        if($project -notmatch '^facturacion-certification-test-[a-f0-9]{12}$'){throw 'Invalid cleanup project.'}
        $env:DB_NAME='certification';$env:DB_USERNAME='certification';$env:DB_PASSWORD='synthetic-cleanup-only'
        $env:APP_PORT='18881';$env:DB_PORT='55451';$env:APP_BOOTSTRAP_ENABLED='false'
        $env:SRI_NETWORK_ENABLED='false';$env:SRI_PRODUCTION_ENABLED='false';$env:SRI_WORKER_ENABLED='false';$env:SRI_ENCRYPTION_KEY=''
        & docker compose --project-directory $root --env-file "$root/.env.example" -f "$root/compose.yml" -p $project --profile app down -v
        if($LASTEXITCODE -ne 0){throw 'Synthetic project cleanup failed.'}
        # Only the exact file and empty directory owned by this run, never recursive deletion.
        if(Test-Path -LiteralPath $store){Remove-Item -LiteralPath $store}
        if(Test-Path -LiteralPath $fixture){if([IO.Directory]::GetFileSystemEntries($fixture).Count -ne 0){throw 'Unexpected fixture files preserved; directory was not removed.'};Remove-Item -LiteralPath $fixture}
    }finally{foreach($name in $names){[Environment]::SetEnvironmentVariable($name,$saved[$name],'Process')};$testAdminPassword=$null;$initialKey=$null;$loginBody=$null;$session=$null}
}
