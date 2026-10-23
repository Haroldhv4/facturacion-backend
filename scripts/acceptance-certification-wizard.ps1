#requires -Version 7.0
<#
.SYNOPSIS
Aceptacion HTTP real del asistente de factura, SOLO con datos sinteticos.
.DESCRIPTION
Crea un proyecto Docker aleatorio de certificacion con PostgreSQL desechable.
La red SRI, produccion y worker permanecen en false. Limpia solo su proyecto.
No utiliza secretos, certificados ni la base del propietario.
#>
[CmdletBinding()]
param()
$ErrorActionPreference='Stop'
if (!$IsWindows) { throw 'La prueba usa Windows DPAPI y PowerShell 7.' }
$root=Split-Path $PSScriptRoot -Parent
$id=[guid]::NewGuid().ToString('N').Substring(0,12)
$project="facturacion-certification-test-$id"
$fixture=Join-Path $root "target/certification-$id"
$target=[IO.Path]::GetFullPath((Join-Path $root 'target'))+[IO.Path]::DirectorySeparatorChar
$fixtureFull=[IO.Path]::GetFullPath($fixture)
if (!$fixtureFull.StartsWith($target,[StringComparison]::OrdinalIgnoreCase) -or
    $project -notmatch '^facturacion-certification-test-[a-f0-9]{12}$' -or
    (Test-Path -LiteralPath $fixture)) { throw 'Ruta de prueba insegura o ya existente.' }

$adminEmail='certification-fixture@example.test'
$adminPassword='Fixture-'+[guid]::NewGuid().ToString('N')
$fixtureAnswerState = @{ emissionPromptCount = 0 }
$base='http://127.0.0.1:18881'
$stage='startup'
$sriFlags=@('SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')
$saved=@{}
foreach($key in @('DB_NAME','DB_USERNAME','DB_PASSWORD','DB_PORT','APP_PORT','APP_BOOTSTRAP_ENABLED',
                   'APP_BOOTSTRAP_EMAIL','APP_BOOTSTRAP_NAME','APP_BOOTSTRAP_PASSWORD','SRI_ENCRYPTION_KEY')+$sriFlags){
    $saved[$key]=[Environment]::GetEnvironmentVariable($key,'Process')
}

# Detectar errores de sintaxis ANTES de crear proyectos/volumenes Docker.
foreach ($file in @('prepare-certification-invoice.ps1','certification-environment.ps1','acceptance-certification-wizard.ps1')) {
    $tokens=$null
    $parseErrors=$null
    [System.Management.Automation.Language.Parser]::ParseFile(
        (Join-Path $PSScriptRoot $file), [ref]$tokens, [ref]$parseErrors
    ) | Out-Null
    if (@($parseErrors).Count -gt 0) {
        foreach ($err in $parseErrors) {
            Write-Warning "PARSE FAILED $file line $($err.Extent.StartLineNumber): $($err.ErrorId)"
        }
        throw "Script invalido: $file. No se inicia Docker."
    }
}
Write-Output 'PASS PARSE: 3 scripts PowerShell sintacticamente validos; no se inicio Docker para verificarlos.'
# Guardar tambien la integridad estructural, no solo sintaxis: una pasada con
# funciones repetidas podria ser sintacticamente valida y ejecutar pasos duplicados.
$wizardSource = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'prepare-certification-invoice.ps1') -Raw
foreach ($marker in @('[CmdletBinding()]','function AskDate(','function Api(','function Create(')) {
    if (([regex]::Matches($wizardSource,[regex]::Escape($marker)).Count) -ne 1) {
        throw "El asistente tiene codigo duplicado o incompleto: $marker. No se inicia Docker."
    }
}
if ($wizardSource.Length -gt 20000) { throw 'El asistente tiene un tamano inesperado. Revisar antes de usar Docker.' }
Write-Output 'PASS STRUCTURE: cabecera y funciones principales aparecen una sola vez.'


# Las respuestas sinteticas cubren TODAS las preguntas de los scripts invocados.
# Si aparece una nueva pregunta, fallar en lugar de aceptar datos no revisados.
function Read-Host {
    param([string]$Prompt,[switch]$AsSecureString)
    if ($AsSecureString) {
        if ($Prompt -match 'Password nuevo de administrador|Contrasena del backend') {
            return ConvertTo-SecureString $adminPassword -AsPlainText -Force
        }
        throw 'Pregunta de secreto inesperada en prueba sintetica.'
    }
    switch -Regex ($Prompt) {
        '^Email del primer administrador' { return $adminEmail }
        '^Escriba DATOS VERIFICADOS' { return 'DATOS VERIFICADOS' }
        '^RUC emisor' { return '1799999999001' }
        '^Razon social exacta' { return 'Emisor tecnico sintetico' }
        '^Nombre comercial' { return 'Fixture ERP' }
        '^Direccion matriz' { return 'Quito, Ecuador - FICTICIO' }
        '^Codigo SRI establecimiento' { return '001' }
        '^Nombre de establecimiento' { return 'Sucursal de test' }
        '^Direccion establecimiento' { return 'Quito - FICTICIO' }
        '^Codigo punto de emision' { return '001' }
        '^Obligado a llevar contabilidad' { return 'NO' }
        '^RUC del proveedor del software' { return '1799999999001' }
        '^Inicio VERIFICADO del perfil' { return (Get-Date -Format 'yyyy-MM-dd') }
        '^Fecha real de emision' { $fixtureAnswerState.emissionPromptCount++; if ($fixtureAnswerState.emissionPromptCount -eq 1) { return '2024-04-03' }; return (Get-Date -Format 'yyyy-MM-dd') }
        '^Escriba PERFIL GENERAL' { return 'PERFIL GENERAL' }
        '^Comprador NATURAL' { return 'NATURAL' }
        '^Identificacion comprador' { return 'RUC' }
        '^RUC comprador' { return '1799999999003' }
        '^Nombre o razon social del comprador' { return 'Comprador sintetico' }
        '^Direccion fiscal del comprador' { return 'Domicilio ficticio' }
        '^Descripcion precisa de servicio' { return 'Servicio de prueba automatizada' }
        '^Precio unitario SIN IVA' { return '10.00' }
        '^Codigo oficial de porcentaje IVA vigente' { return '4' }
        '^Porcentaje IVA vigente' { return '15' }
        '^Inicio vigencia tasa IVA' { return '2000-01-01' }
        '^Codigo oficial SRI de forma de pago' { return '01' }
        '^Escriba PREPARAR LOCAL' { return 'PREPARAR LOCAL' }
        '^Correo del administrador backend' { return $adminEmail }
        default { throw "Pregunta nueva/no prevista en fixture: $Prompt" }
    }
}
try {
    Write-Output 'Iniciando entorno efimero de prueba; NO se usa facturacion-certification-local.'
    $stage='start synthetic environment'
    & "$PSScriptRoot/certification-environment.ps1" -Action Start -AcceptanceId $id
    if ($LASTEXITCODE -and $LASTEXITCODE -ne 0) { throw 'No se pudo iniciar el entorno sintetico.' }
    $stage='wizard API HTTP real'
    & "$PSScriptRoot/prepare-certification-invoice.ps1" -AcceptanceId $id
    if ($LASTEXITCODE -and $LASTEXITCODE -ne 0) { throw 'Falló el asistente de factura.' }

    $reports=@(Get-ChildItem -LiteralPath (Join-Path $fixture 'preparation') -Filter 'preparation-*.json' -File)
    if ($reports.Count -ne 1) { throw 'Cantidad inesperada de informes de preparacion.' }
    $state=Get-Content -LiteralPath $reports[0].FullName -Raw | ConvertFrom-Json
    if ($state.status -ne 'PREPARED' -or !$state.companyId -or !$state.invoiceId -or !$state.saleId) {
        throw 'El asistente no terminó en PREPARED con identificadores.'
    }
    if ($fixtureAnswerState.emissionPromptCount -ne 2) { throw "Se esperaban dos capturas de fecha; detectadas: $($fixtureAnswerState.emissionPromptCount)." }
    $stage='API assertions'
    $body=@{email=$adminEmail;password=$adminPassword}|ConvertTo-Json -Compress
    $login=Invoke-RestMethod "$base/api/v1/auth/login" -Method POST -ContentType 'application/json' -Body $body -TimeoutSec 20 -MaximumRedirection 0
    if (!$login.accessToken) { throw 'Login fixture fallido.' }
    $headers=@{Authorization="Bearer $($login.accessToken)"}
    $company=Invoke-RestMethod "$base/api/v1/companies/$($state.companyId)" -Headers $headers -TimeoutSec 20 -MaximumRedirection 0
    if ($company.legalName -ne 'Emisor tecnico sintetico') { throw 'La empresa no coincide.' }
    $sale=Invoke-RestMethod "$base/api/v1/companies/$($state.companyId)/documents/$($state.saleId)" -Headers $headers -TimeoutSec 20 -MaximumRedirection 0
    if ($sale.status -ne 'CONFIRMED' -or [decimal]$sale.total -ne 11.50) { throw 'Venta incorrecta.' }
    $invoice=Invoke-RestMethod "$base/api/v1/companies/$($state.companyId)/sri/invoices/$($state.invoiceId)" -Headers $headers -TimeoutSec 20 -MaximumRedirection 0
    if ($invoice.status -ne 'GENERATED' -or $invoice.environment -ne 1 -or $invoice.accessKey -notmatch '^[0-9]{49}$') {
        throw 'Factura inesperada: debe estar GENERATED, ambiente 1 y clave de 49 digitos.'
    }
    $generated=Invoke-WebRequest "$base/api/v1/companies/$($state.companyId)/sri/invoices/$($state.invoiceId)/artifacts/GENERATED" -Headers $headers -TimeoutSec 20 -MaximumRedirection 0
    if (!$generated.Content.Contains('<factura') -or !$generated.Content.Contains('<codigoPorcentaje>4</codigoPorcentaje>') -or
        $generated.Content -notmatch '<tarifa>15([.]0+)?</tarifa>') {
        throw 'XML de prueba debe contener factura e IVA 15% con codigo 4.'
    }
    $signedAvailable=$true
    try {
        Invoke-WebRequest "$base/api/v1/companies/$($state.companyId)/sri/invoices/$($state.invoiceId)/artifacts/SIGNED" -Headers $headers -TimeoutSec 20 -MaximumRedirection 0 | Out-Null
    } catch {
        if ([int]$_.Exception.Response.StatusCode -eq 404) { $signedAvailable=$false }
        else { throw 'SIGNED tiene una respuesta inesperada.' }
    }
    if ($signedAvailable) { throw 'Factura firmada inesperadamente en la preparacion.' }
    try { Invoke-RestMethod "$base/api/v1/auth/logout" -Method POST -Headers $headers -TimeoutSec 20 -MaximumRedirection 0 | Out-Null } catch {}
    foreach ($flag in $sriFlags) {
        $value=& docker exec "$project-backend-1" printenv $flag 2>$null
        if ($LASTEXITCODE -ne 0 -or ([string]$value).Trim() -cne 'false') { throw 'Un flag SRI dejo de estar apagado.' }
    }
    Write-Output 'PASS WIZARD: HTTP real, fecha anterior corregida, empresa, sucursal, IVA 15% codigo 4, venta, factura GENERATED y XML.'
    Write-Output 'PASS SRI OFFLINE: ambiente 1, no SIGNED ni proceso externo, 3 flags deshabilitados.'
    Write-Output 'PASS ISOLATION: proyecto Docker desechable con datos sinteticos, sin tocar certificacion del propietario.'
} catch {
    $errorType=$_.Exception.GetType().Name
    $failureLine=$_.InvocationInfo.ScriptLineNumber
    $httpStatus=$null
    if ($null -ne $_.Exception.Response) {
        try { $httpStatus=[int]$_.Exception.Response.StatusCode } catch {}
    }
    throw "Aceptacion sintetica FALLIDA, etapa=$stage; tipo=$errorType; linea=$failureLine; HTTP=$(if($null -eq $httpStatus){'N/A'}else{$httpStatus}). No repetir contra datos reales."
} finally {
    try {
        if ($project -notmatch '^facturacion-certification-test-[a-f0-9]{12}$') { throw 'Proyecto de cleanup invalido.' }
        $env:DB_NAME='certification';$env:DB_USERNAME='certification';$env:DB_PASSWORD='synthetic-cleanup-only'
        $env:APP_PORT='18881';$env:DB_PORT='55451';$env:APP_BOOTSTRAP_ENABLED='false'
        $env:SRI_NETWORK_ENABLED='false';$env:SRI_PRODUCTION_ENABLED='false'
        $env:SRI_WORKER_ENABLED='false';$env:SRI_ENCRYPTION_KEY=''
        & docker compose --project-directory $root --env-file "$root/.env.example" -f "$root/compose.yml" -p $project --profile app down -v
        if ($LASTEXITCODE -ne 0) { throw 'No se completó la limpieza Docker del fixture.' }
        if (Test-Path -LiteralPath $fixture) {
            # Nunca eliminar una ruta fuera del target aleatorio, symlink ni archivos inesperados.
            if ((Get-Item -LiteralPath $fixture).Attributes.HasFlag([IO.FileAttributes]::ReparsePoint)) { throw 'Fixture no es directorio ordinario.' }
            $items=@(Get-ChildItem -LiteralPath $fixture -Recurse -Force)
            $unknown=@($items | Where-Object {
                ($_.FullName -ne (Join-Path $fixture 'secrets.clixml')) -and
                ($_.FullName -ne (Join-Path $fixture 'preparation')) -and
                !($_.FullName -like (Join-Path $fixture 'preparation\preparation-*.json')) -or
                $_.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint)
            })
            if ($unknown.Count -ne 0) { throw 'Fixture contiene archivos desconocidos; no eliminarlos automaticamente.' }
            if (Test-Path -LiteralPath (Join-Path $fixture 'preparation')) {
                Get-ChildItem -LiteralPath (Join-Path $fixture 'preparation') -Filter 'preparation-*.json' -File | Remove-Item
                Remove-Item -LiteralPath (Join-Path $fixture 'preparation')
            }
            if (Test-Path -LiteralPath (Join-Path $fixture 'secrets.clixml')) { Remove-Item -LiteralPath (Join-Path $fixture 'secrets.clixml') }
            Remove-Item -LiteralPath $fixture
        }
    } finally {
        foreach ($name in $saved.Keys) { [Environment]::SetEnvironmentVariable($name,$saved[$name],'Process') }
        $adminPassword=$null
        $login=$null
        $headers=@{}
        $body=$null
    }
}
