#requires -Version 7.0
<#
.SYNOPSIS
Verificacion SOLO LECTURA del entorno de certificacion local.
.DESCRIPTION
No pide credenciales, no cambia Docker, no firma y no envia comprobantes al SRI.
No imprime variables de entorno completas ni informacion tributaria personal.
#>
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'

if (!$IsWindows) { throw 'Este preflight requiere Windows/PowerShell 7.' }
$project = 'facturacion-certification-local'
$container = "$project-backend-1"
$database = "$project-postgres-1"
$expected = 'http://127.0.0.1:18081'
$store = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Facturacion/Certification/secrets.clixml'
try {
    $type = (& docker info --format '{{.OSType}}' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ([string]$type).Trim() -ne 'linux') {
        throw 'Docker Desktop Linux no esta disponible.'
    }
    $backendId = (& docker ps --quiet --filter "name=^/$container$" --filter "label=com.docker.compose.project=$project" --filter 'label=com.docker.compose.service=backend')
    if ($LASTEXITCODE -ne 0 -or !([string]$backendId).Trim()) {
        throw 'El backend de certificacion aislado no esta activo.'
    }
    $postgresId = (& docker ps --quiet --filter "name=^/$database$" --filter "label=com.docker.compose.project=$project" --filter 'label=com.docker.compose.service=postgres')
    if ($LASTEXITCODE -ne 0 -or !([string]$postgresId).Trim()) {
        throw 'PostgreSQL de certificacion aislado no esta activo.'
    }
    $bind = (& docker port $container '8080/tcp' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ((@($bind) -join ';') -ne '127.0.0.1:18081')) {
        throw 'El puerto API no tiene el enlace de loopback esperado.'
    }
    foreach ($name in @('SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')) {
        $value = (& docker exec $container printenv $name 2>$null)
        if ($LASTEXITCODE -ne 0 -or ([string]$value).Trim() -cne 'false') {
            throw "Barrera de red SRI insegura: $name no esta en false."
        }
    }
    if (!(Test-Path -LiteralPath $store -PathType Leaf)) {
        throw 'No se encontro el almacen local DPAPI; no lo regenere, revise la instalacion.'
    }
    $health = Invoke-RestMethod "$expected/actuator/health" -TimeoutSec 8 -MaximumRedirection 0
    if ($health.status -ne 'UP') { throw 'Actuator health no esta UP.' }
    $api = Invoke-RestMethod "$expected/v3/api-docs" -TimeoutSec 15 -MaximumRedirection 0
    $paths = @($api.paths.PSObject.Properties.Name)
    foreach ($path in @(
        '/api/v1/auth/login',
        '/api/v1/companies',
        '/api/v1/companies/{companyId}/branches',
        '/api/v1/companies/{company}/customers',
        '/api/v1/companies/{company}/catalog/products',
        '/api/v1/companies/{company}/documents',
        '/api/v1/companies/{company}/sri/invoices'
    )) {
        if ($paths -cnotcontains $path) { throw "Falta la ruta API esperada: $path." }
    }
    Write-Output 'PASS PREFLIGHT: Docker Linux, base y backend aislados, API loopback 18081, health UP, OpenAPI.'
    Write-Output 'PASS BARRERAS: red SRI=false, produccion=false, worker=false. No se transmitio nada.'
    Write-Output 'PASS SECRETOS: almacen local DPAPI presente (NO se ha descifrado ni mostrado).'
} catch {
    Write-Error 'Preflight NO aprobado: revise contenedores, puertos, health y barreras locales sin compartir secretos.' -ErrorAction Continue
    exit 1
}
