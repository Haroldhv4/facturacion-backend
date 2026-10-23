#requires -Version 7.0
[CmdletBinding()]
param([ValidateSet('Start','Stop','Status')][string]$Action='Status', [switch]$EnableCertificationNetwork,
    [ValidatePattern('^[a-f0-9]{12}$')][string]$AcceptanceId)
$ErrorActionPreference='Stop'
if (!$IsWindows) { throw 'This local secret store requires Windows DPAPI.' }
if ($Action -ne 'Start' -and $EnableCertificationNetwork) { throw 'Network option applies only to Start.' }
$root=Split-Path $PSScriptRoot -Parent
if($AcceptanceId -and $EnableCertificationNetwork){throw 'Synthetic acceptance cannot enable SRI network.'}
$project=if($AcceptanceId){"facturacion-certification-test-$AcceptanceId"}else{'facturacion-certification-local'}
$appPort=if($AcceptanceId){18881}else{18081}
$dbPort=if($AcceptanceId){55451}else{55441}
$directory=if($AcceptanceId){Join-Path $root "target/certification-$AcceptanceId"}else{Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Facturacion/Certification'}
$store=Join-Path $directory 'secrets.clixml'
$names=@('DB_NAME','DB_USERNAME','DB_PASSWORD','DB_PORT','APP_PORT','APP_BOOTSTRAP_ENABLED','APP_BOOTSTRAP_EMAIL','APP_BOOTSTRAP_NAME','APP_BOOTSTRAP_PASSWORD','SRI_ENCRYPTION_KEY','SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED','APP_CORS_ALLOWED_ORIGINS')
$saved=@{}
foreach($name in $names){$saved[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
function Plain($secret){[System.Net.NetworkCredential]::new('', $secret).Password}
function Compose {
    & docker compose --project-directory $root --env-file "$root/.env.example" -f "$root/compose.yml" -p $project --profile app @args
    if($LASTEXITCODE -ne 0){throw 'Certification Compose command failed'}
}
function DatabaseQuery([string]$Sql){
    $result=& docker compose --project-directory $root --env-file "$root/.env.example" -f "$root/compose.yml" -p $project --profile app exec -T postgres psql -U certification -d certification -Atc $Sql 2>$null
    if($LASTEXITCODE -ne 0){throw 'Certification database is not ready.'}
    ([string]$result).Trim()
}
function HasUsers {
    if((DatabaseQuery "SELECT to_regclass('app.users') IS NOT NULL") -ne 't'){return $false}
    (DatabaseQuery 'SELECT EXISTS(SELECT 1 FROM app.users)') -eq 't'
}
function WaitBackend([bool]$RequireBootstrap){
    for($i=0;$i -lt 90;$i++){
        try{if((Invoke-RestMethod "http://localhost:$appPort/actuator/health" -TimeoutSec 3).status -eq 'UP' -and (!$RequireBootstrap -or (HasUsers))){return}}catch{}
        Start-Sleep -Seconds 2
    }
    throw 'Backend/bootstrap did not become ready; preserve the project and inspect sanitized startup diagnostics.'
}
try {
    if(!(Test-Path -LiteralPath $store)) {
        if($Action -ne 'Start'){throw 'Certification environment has not been initialized.'}
        # Refuse to adopt an existing project with unknown data/secrets.
        $existing=& docker ps -aq --filter "label=com.docker.compose.project=$project"
        if($LASTEXITCODE -ne 0 -or $existing){throw 'Existing certification containers or unavailable Docker; inspect without deleting data.'}
        $volumes=& docker volume ls -q --filter "label=com.docker.compose.project=$project"
        if($LASTEXITCODE -ne 0 -or $volumes){throw 'Existing certification volume without local secret store; restore the original secret store.'}
        New-Item -ItemType Directory -Path $directory -Force | Out-Null
        $key=[byte[]]::new(32);[System.Security.Cryptography.RandomNumberGenerator]::Fill($key)
        $config=[pscustomobject]@{
            Email=(Read-Host 'Email del primer administrador de certificacion')
            Password=(Read-Host 'Password nuevo de administrador (minimo 12 caracteres)' -AsSecureString)
            DatabasePassword=(ConvertTo-SecureString ([guid]::NewGuid().ToString('N')) -AsPlainText -Force)
            EncryptionKey=(ConvertTo-SecureString ([Convert]::ToBase64String($key)) -AsPlainText -Force)
            Initialized=$false
        }
        [Array]::Clear($key,0,$key.Length)
        $config | Export-Clixml -LiteralPath $store
    }
    $config=Import-Clixml -LiteralPath $store
    $env:DB_NAME='certification';$env:DB_USERNAME='certification'
    $env:DB_PASSWORD=Plain $config.DatabasePassword
    $env:DB_PORT="$dbPort";$env:APP_PORT="$appPort"
    $env:APP_BOOTSTRAP_ENABLED=(!$config.Initialized).ToString().ToLowerInvariant()
    $env:APP_BOOTSTRAP_EMAIL=$config.Email;$env:APP_BOOTSTRAP_NAME='Certification administrator'
    $env:APP_BOOTSTRAP_PASSWORD=if(!$config.Initialized){Plain $config.Password}else{''}
    $env:SRI_ENCRYPTION_KEY=Plain $config.EncryptionKey
    $env:SRI_NETWORK_ENABLED=$EnableCertificationNetwork.IsPresent.ToString().ToLowerInvariant()
    $env:SRI_PRODUCTION_ENABLED='false';$env:SRI_WORKER_ENABLED='false'
    # Only allow the two exact Vite development origins on the local certification API.
    # Browser origins differ between localhost and 127.0.0.1, even on one machine.
    $env:APP_CORS_ALLOWED_ORIGINS='http://localhost:5173,http://127.0.0.1:5173'
    switch($Action) {
        'Start' {
            Compose up -d postgres
            if(!$config.Initialized){
                $databaseReady=$false
                for($i=0;$i -lt 30;$i++){try{$hasUsers=HasUsers;$databaseReady=$true;break}catch{Start-Sleep -Seconds 1}}
                if(!$databaseReady){throw 'Database not ready; preserve the existing project.'}
                # A previous bootstrap may have committed before health/store update failed.
                # Disable bootstrap for existing users; never reset credentials or data.
                if($hasUsers){$config.Initialized=$true;$config.Password=$null;$config | Export-Clixml -LiteralPath $store;$env:APP_BOOTSTRAP_ENABLED='false';$env:APP_BOOTSTRAP_PASSWORD=''}
            }
            Compose up --build -d
            WaitBackend (!$config.Initialized)
            if(!$config.Initialized){
                $config.Initialized=$true;$config.Password=$null;$config | Export-Clixml -LiteralPath $store
                $env:APP_BOOTSTRAP_ENABLED='false';$env:APP_BOOTSTRAP_PASSWORD=''
                Compose up -d backend
                WaitBackend $false
            }
            Write-Output "Certificacion: http://localhost:$appPort. Produccion y worker bloqueados. Ningun comprobante se envia al iniciar."
        }
        'Stop' { Compose stop }
        'Status' { Compose ps }
    }
} finally { foreach($name in $names){[Environment]::SetEnvironmentVariable($name,$saved[$name],'Process')} }
