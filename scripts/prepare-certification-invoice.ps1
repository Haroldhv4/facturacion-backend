#requires -Version 7.0
<#
.SYNOPSIS
Prepara UNA factura local de certificacion SRI (ambiente 1), sin firma ni red externa.
.DESCRIPTION
Crea empresa, sucursal, cliente, catalogo, servicio, venta y XML GENERATED.
Requiere datos fiscales previamente cotejados por el propietario con el SRI.
La preparacion es de un solo uso: NO se reintenta automaticamente tras un fallo.
Los identificadores se guardan fuera del repositorio en LOCALAPPDATA.
#>
[CmdletBinding()]
param([ValidatePattern('^[a-f0-9]{12}$')][string]$AcceptanceId)
$ErrorActionPreference = 'Stop'
if (!$IsWindows) { throw 'Este asistente requiere Windows y PowerShell 7.' }
$root = Split-Path $PSScriptRoot -Parent
$project = if ($AcceptanceId) { "facturacion-certification-test-$AcceptanceId" } else { 'facturacion-certification-local' }
$port = if ($AcceptanceId) { 18881 } else { 18081 }
$container = "$project-backend-1"
$base = "http://127.0.0.1:$port"
$dir = if ($AcceptanceId) {
    Join-Path $root "target/certification-$AcceptanceId/preparation"
} else {
    Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Facturacion/Certification/Preparation'
}
$session = $null
$password = $null
$headers = @{}
$stage = 'preflight'
$state = [ordered]@{
    status='PREPARING'; stage='preflight'; createdAt=[DateTime]::UtcNow.ToString('o')
    companyId=$null;branchId=$null;customerId=$null;categoryId=$null;unitId=$null
    taxId=$null;productId=$null;warehouseId=$null;paymentMethodId=$null;saleId=$null;invoiceId=$null
}
$report = $null
function Ask([string]$title,[string]$pattern) {
    do {
        $value = (Read-Host $title).Trim()
        if ($value -match $pattern) { return $value }
        Write-Warning 'Valor invalido; revise el formato.'
    } while ($true)
}
function AskText([string]$title) { Ask $title '^.{1,200}
function AskYesNo([string]$title) { (Ask "$title (SI/NO)" '^(SI|NO)$') -eq 'SI' }
function Uuid() { [guid]::NewGuid().ToString() }
function SaveState([string]$step,[string]$status='PREPARING') {
    $state.stage=$step; $state.status=$status
    $state | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $report -Encoding utf8
}
function Api([string]$method,[string]$path,$body) {
    $params = @{
        Method=$method;Uri="$base/api/v1$path";Headers=$headers
        TimeoutSec=35;MaximumRedirection=0
    }
    if ($null -ne $body) {
        $params.ContentType='application/json'
        $params.Body=ConvertTo-Json -InputObject $body -Depth 12 -Compress
    }
    Invoke-RestMethod @params
}
function Create([string]$name,[string]$key,[string]$method,[string]$path,$body) {
    $script:stage = $name
    # The API may commit even if the response is lost. Never auto-retry a write.
    SaveState "$name (in progress)"
    $result=Api $method $path $body
    if (!$result.id) { throw 'No se recibio el ID esperado; no repetir la solicitud.' }
    $state[$key]=[guid]::Parse([string]$result.id).ToString()
    SaveState $name
    return $result
}
try {
    $dockerType = (& docker info --format '{{.OSType}}' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ([string]$dockerType).Trim() -ne 'linux') {
        throw 'Docker Linux no disponible.'
    }
    $running = (& docker ps --quiet --filter "name=^/$container$" --filter "label=com.docker.compose.project=$project" --filter 'label=com.docker.compose.service=backend' 2>$null)
    if ($LASTEXITCODE -ne 0 -or !([string]$running).Trim()) {
        throw 'No se encontro el backend del proyecto de certificacion esperado.'
    }
    $mapping = (& docker port $container '8080/tcp' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ((@($mapping) -join ';') -ne "127.0.0.1:$port")) {
        throw 'El puerto local no coincide con el proyecto de certificacion aislado.'
    }
    foreach($name in @('SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')) {
        $flag=(& docker exec $container printenv $name 2>$null)
        if ($LASTEXITCODE -ne 0 -or ([string]$flag).Trim() -cne 'false') {
            throw "El backend no tiene $name=false; detenga la preparacion."
        }
    }
    $health=Invoke-RestMethod "$base/actuator/health" -TimeoutSec 5 -MaximumRedirection 0
    if ($health.status -ne 'UP') { throw 'El backend de certificacion no esta saludable.' }
    if (Test-Path -LiteralPath $dir) {
        $pending=Get-ChildItem -LiteralPath $dir -Filter 'preparation-*.json' -File |
            Where-Object { (Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json).status -ne 'PREPARED' }
        if ($pending) { throw 'Existe una preparacion incompleta. Revise su informe antes de crear otra factura.' }
    }
    Write-Output 'Se preparara UNA factura local sin firma ni envio al SRI.'
    Write-Output 'Solo utilice datos tributarios verificados y una operacion real admitida (servicio domestico con IVA).'
    Write-Output 'Los datos se guardan en la base local certification; no se escriben en Git.'
    if ((Read-Host 'Escriba DATOS VERIFICADOS si contrasto RUC, regimen, tarifas, firma y establecimiento con el SRI') -cne 'DATOS VERIFICADOS') {
        throw 'No se autorizo la preparacion.'
    }
    $ruc=Ask 'RUC emisor (13 digitos)' '^[0-9]{13}$'
    $legal=AskText 'Razon social exacta del emisor'
    $trade=Read-Host 'Nombre comercial (opcional)'
    $matrix=AskText 'Direccion matriz'
    $branchCode=Ask 'Codigo SRI establecimiento (ej. 001)' '^[0-9]{3}$'
    $branchName=AskText 'Nombre de establecimiento'
    $branchAddress=AskText 'Direccion establecimiento'
    $point=Ask 'Codigo punto de emision (ej. 001)' '^[0-9]{3}$'
    $accounting=AskYesNo 'Obligado a llevar contabilidad segun registro vigente'
    $provider=Ask 'RUC del proveedor del software, verificado para el comprobante' '^[0-9]{13}$'
    Write-Output 'La fecha de inicio de actividades del RUC NO es la fecha de emision del comprobante.'
    $fiscalFrom=AskDate 'Inicio comprobado del perfil fiscal AAAA-MM-DD (no fecha de inscripcion del RUC)'
    $fiscalDate=[datetime]::ParseExact($fiscalFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    $today=(Get-Date).Date
    while ($true) {
        $date=AskDate 'Fecha real de emision AAAA-MM-DD (NO fecha de inicio de actividades)' ($today.ToString('yyyy-MM-dd'))
        $invoiceDate=[datetime]::ParseExact($date,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
        if ($invoiceDate -lt $fiscalDate) {
            Write-Warning 'La fecha de emision es anterior a la vigencia fiscal declarada. Corrija solo la fecha, no invente vigencia.'
            continue
        }
        if ($invoiceDate -gt $today) {
            Write-Warning 'No se permite fecha futura en una factura de certificacion. Corrija la fecha.'
            continue
        }
        break
    }
    if ((Read-Host 'Escriba PERFIL GENERAL para confirmar regimen general, NO especial, NO agente de retencion') -cne 'PERFIL GENERAL') {
        throw 'Perfil fiscal no confirmado. El adaptador solo soporta este perfil.'
    }
    $buyerType=Ask 'Comprador NATURAL o LEGAL' '^(NATURAL|LEGAL)$'
    $buyerIdType=Ask 'Identificacion comprador CEDULA o RUC' '^(CEDULA|RUC)$'
    $buyerId=if ($buyerIdType -eq 'RUC') {
        Ask 'RUC comprador' '^[0-9]{13}$'
    } else {
        Ask 'Cedula comprador' '^[0-9]{10}$'
    }
    $buyerName=AskText 'Nombre o razon social del comprador'
    $buyerAddress=AskText 'Direccion fiscal del comprador'
    $serviceName=AskText 'Descripcion precisa de servicio domestico'
    $priceText=Ask 'Precio unitario SIN IVA en USD, punto decimal, maximo 2 decimales' '^[0-9]{1,8}(\.[0-9]{1,2})?$'
    $price=[decimal]::Parse($priceText,[Globalization.CultureInfo]::InvariantCulture)
    if ($price -le 0) { throw 'Importe debe ser mayor a cero.' }
    $ivaCode=Ask 'Codigo oficial de porcentaje IVA vigente en SRI' '^[0-9]{1,10}$'
    $rateText=Ask 'Porcentaje IVA vigente (ej. 15, introducir 15)' '^[0-9]{1,3}(\.[0-9]{1,4})?$'
    $rate=[decimal]::Parse($rateText,[Globalization.CultureInfo]::InvariantCulture)
    if ($rate -gt 100) { throw 'Porcentaje mayor a 100.' }
    if ($rate -eq 15 -and $ivaCode -ne '4') {
        Write-Warning 'La tarifa general de IVA 15% utiliza codigoPorcentaje SRI 4. Verifique la ficha vigente; no confunda codigo y porcentaje.'
        while ($ivaCode -ne '4') {
            $ivaCode=Ask 'Codigo SRI para IVA 15% (4) o CTRL+C para cancelar y revisar la tarifa' '^[0-9]{1,10}
    $taxDate=[datetime]::ParseExact($taxFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $taxDate) { throw 'La tasa no estaba vigente en la fecha de emision.' }
    $paymentSriCode=Ask 'Codigo oficial SRI de forma de pago (2 digitos)' '^[0-9]{2}$'
    $estimated=[math]::Round($price*(1+$rate/100),2,[MidpointRounding]::AwayFromZero)
    Write-Output ('PREVIA: ambiente=1, establecimiento={0}, punto={1}, fecha={2}, subtotal={3:N2}, IVA={4}%, total estimado={5:N2} USD' -f $branchCode,$point,$date,$price,$rate,$estimated)
    Write-Output 'El calculo final y XML se validan en servidor. Revise estos valores ANTES de continuar.'
    if ((Read-Host 'Escriba PREPARAR LOCAL para crear los registros y una sola factura sin enviarla') -cne 'PREPARAR LOCAL') {
        throw 'Preparacion cancelada.'
    }
    $email=Ask 'Correo del administrador backend de certificacion' '^[^@\s]+@[^@\s]+$'
    $password=Read-Host 'Contrasena del backend (oculta)' -AsSecureString
    $plain=[Net.NetworkCredential]::new('', $password).Password
    try {
        $session=Api 'POST' '/auth/login' @{email=$email;password=$plain}
    } finally { $plain=$null }
    if (!$session.accessToken) { throw 'Login no devolvio sesion.' }
    $headers.Authorization="Bearer $($session.accessToken)"
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    $report=Join-Path $dir ('preparation-'+(Uuid)+'.json')
    SaveState 'authenticated'
    $company=Create 'company' 'companyId' 'POST' '/companies' @{ruc=$ruc;legalName=$legal;tradeName=$trade}
    $c=$state.companyId
    $branch=Create 'branch' 'branchId' 'POST' "/companies/$c/branches" @{code=$branchCode;name=$branchName;address=$branchAddress}
    $b=$state.branchId
    $customer=Create 'customer' 'customerId' 'POST' "/companies/$c/customers" @{
        personType=$buyerType;identificationType=$buyerIdType;identification=$buyerId
        legalName=$buyerName;address=$buyerAddress;status='ACTIVE';version=0
    }
    $category=Create 'category' 'categoryId' 'POST' "/companies/$c/catalog/lookups/categories" @{
        code='CERTSERVICE';name='Servicio de certificacion';active=$true
    }
    $unit=Create 'unit' 'unitId' 'POST' "/companies/$c/catalog/lookups/units" @{
        code='CERTUNIT';name='Unidad';active=$true
    }
    $tax=Create 'tax' 'taxId' 'POST' "/companies/$c/catalog/tax-rates" @{
        code='CERTIVA';name='IVA verificado para certificacion';sriTaxCode='2'
        sriPercentageCode=$ivaCode;rate=$rate;validFrom=$taxFrom
    }
    $product=Create 'service' 'productId' 'POST' "/companies/$c/catalog/products" @{
        sku='CERT-SERVICE';name=$serviceName;kind='SERVICE';categoryId=$state.categoryId
        unitId=$state.unitId;price=$price;taxRateIds=@($state.taxId);active=$true;version=0
    }
    $warehouse=Create 'warehouse' 'warehouseId' 'POST' "/companies/$c/inventory/warehouses" @{
        branchId=$b;code='CERT-WH';name='Almacen documental';active=$true
    }
    $method=Create 'payment-method' 'paymentMethodId' 'POST' "/companies/$c/payments/methods" @{
        code='CERT-PAYMENT';name='Forma de pago verificada';sriCode=$paymentSriCode;active=$true
    }
    $stage='sri configuration'
    SaveState 'sri configuration (in progress)'
    Api 'PUT' "/companies/$c/sri/branches/$b/configuration" @{
        environment=1;emissionPoint=$point;matrixAddress=$matrix;branchAddress=$branchAddress
        accountingRequired=$accounting;providerRuc=$provider
        fiscalProfile='GENERAL_NON_SPECIAL_NON_WITHHOLDING';fiscalValidFrom=$fiscalFrom
    } | Out-Null
    $config=Api 'GET' "/companies/$c/sri/branches/$b/configuration?environment=1" $null
    if ($config.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or $config.emissionPoint -ne $point) {
        throw 'La configuracion SRI no coincide. No crear venta.'
    }
    SaveState 'sri configuration'
    $sale=Create 'sale draft' 'saleId' 'POST' "/companies/$c/documents" @{
        requestId=(Uuid);warehouseId=$state.warehouseId;kind='SALE';partyId=$state.customerId
        documentDate=$date;lines=@(@{productId=$state.productId;quantity=1;unitPrice=$price;discount=0})
    }
    $stage='sale confirmation'
    SaveState 'sale confirmation (in progress)'
    $confirmed=Api 'POST' "/companies/$c/documents/$($state.saleId)/confirm" @{requestId=(Uuid)}
    if ($confirmed.status -ne 'CONFIRMED') { throw 'La venta no fue confirmada.' }
    SaveState 'sale confirmation'
    $invoice=Create 'invoice GENERATED' 'invoiceId' 'POST' "/companies/$c/sri/invoices" @{
        requestId=(Uuid);saleId=$state.saleId;environment=1;paymentMethodId=$state.paymentMethodId
    }
    if ($invoice.status -ne 'GENERATED' -or $invoice.environment -ne 1 -or
        $invoice.accessKey -notmatch '^[0-9]{49}$') {
        throw 'Factura creada pero no satisface el preflight; no firmar ni enviar.'
    }
    $state.status='PREPARED'
    SaveState 'invoice GENERATED' 'PREPARED'
    Write-Output 'PREPARADO. NO se firmo ni transmitio al SRI.'
    Write-Output "CompanyId: $($state.companyId)"
    Write-Output "InvoiceId: $($state.invoiceId)"
    Write-Output "Reporte local de identificadores: $report"
    Write-Output 'Siguiente paso: validar XML/valores y despues ejecutar Certificate y Sign del script sri-certification.ps1.'
} catch {
    $exceptionName = $_.Exception.GetType().Name
    $httpStatus = $null
    if ($null -ne $_.Exception.Response) {
        try { $httpStatus = [int]$_.Exception.Response.StatusCode } catch { }
    }
    if ($report) { SaveState "$stage (revisar antes de reintentar)" 'INCOMPLETE' }
    Write-Warning "Fallo en etapa: $stage; tipo: $exceptionName; HTTP: $(if($null -eq $httpStatus){'N/A'}else{$httpStatus})."
    Write-Warning 'No repetir solicitudes de escritura; pueden haber quedado persistidas.'
    if ($report) { Write-Warning "Inspeccione la ubicacion privada del informe: $report" }
    throw 'Preparacion detenida. No se firmo ni transmitio al SRI.'
} finally {
    if ($session) {
        try { Api 'POST' '/auth/logout' $null | Out-Null } catch {}
    }
    $headers.Clear()
    if ($password) { $password.Dispose() }
    $session=$null
}
 }
function AskDate([string]$title,[string]$default='') {
    while ($true) {
        $hint = if ($default) { "$title [ENTER = $default]" } else { $title }
        $value = (Read-Host $hint).Trim()
        if (!$value -and $default) { $value=$default }
        try {
            [void][datetime]::ParseExact($value,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
            return $value
        } catch {
            Write-Warning 'Fecha incorrecta. Use AAAA-MM-DD y verifique dia/mes.'
        }
    }
}
function AskYesNo([string]$title) { (Ask "$title (SI/NO)" '^(SI|NO)$') -eq 'SI' }
function Uuid() { [guid]::NewGuid().ToString() }
function SaveState([string]$step,[string]$status='PREPARING') {
    $state.stage=$step; $state.status=$status
    $state | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $report -Encoding utf8
}
function Api([string]$method,[string]$path,$body) {
    $params = @{
        Method=$method;Uri="$base/api/v1$path";Headers=$headers
        TimeoutSec=35;MaximumRedirection=0
    }
    if ($null -ne $body) {
        $params.ContentType='application/json'
        $params.Body=ConvertTo-Json -InputObject $body -Depth 12 -Compress
    }
    Invoke-RestMethod @params
}
function Create([string]$name,[string]$key,[string]$method,[string]$path,$body) {
    $script:stage = $name
    # The API may commit even if the response is lost. Never auto-retry a write.
    SaveState "$name (in progress)"
    $result=Api $method $path $body
    if (!$result.id) { throw 'No se recibio el ID esperado; no repetir la solicitud.' }
    $state[$key]=[guid]::Parse([string]$result.id).ToString()
    SaveState $name
    return $result
}
try {
    $dockerType = (& docker info --format '{{.OSType}}' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ([string]$dockerType).Trim() -ne 'linux') {
        throw 'Docker Linux no disponible.'
    }
    $running = (& docker ps --quiet --filter "name=^/$container$" --filter "label=com.docker.compose.project=$project" --filter 'label=com.docker.compose.service=backend' 2>$null)
    if ($LASTEXITCODE -ne 0 -or !([string]$running).Trim()) {
        throw 'No se encontro el backend del proyecto de certificacion esperado.'
    }
    $mapping = (& docker port $container '8080/tcp' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ((@($mapping) -join ';') -ne "127.0.0.1:$port")) {
        throw 'El puerto local no coincide con el proyecto de certificacion aislado.'
    }
    foreach($name in @('SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')) {
        $flag=(& docker exec $container printenv $name 2>$null)
        if ($LASTEXITCODE -ne 0 -or ([string]$flag).Trim() -cne 'false') {
            throw "El backend no tiene $name=false; detenga la preparacion."
        }
    }
    $health=Invoke-RestMethod "$base/actuator/health" -TimeoutSec 5 -MaximumRedirection 0
    if ($health.status -ne 'UP') { throw 'El backend de certificacion no esta saludable.' }
    if (Test-Path -LiteralPath $dir) {
        $pending=Get-ChildItem -LiteralPath $dir -Filter 'preparation-*.json' -File |
            Where-Object { (Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json).status -ne 'PREPARED' }
        if ($pending) { throw 'Existe una preparacion incompleta. Revise su informe antes de crear otra factura.' }
    }
    Write-Output 'Se preparara UNA factura local sin firma ni envio al SRI.'
    Write-Output 'Solo utilice datos tributarios verificados y una operacion real admitida (servicio domestico con IVA).'
    Write-Output 'Los datos se guardan en la base local certification; no se escriben en Git.'
    if ((Read-Host 'Escriba DATOS VERIFICADOS si contrasto RUC, regimen, tarifas, firma y establecimiento con el SRI') -cne 'DATOS VERIFICADOS') {
        throw 'No se autorizo la preparacion.'
    }
    $ruc=Ask 'RUC emisor (13 digitos)' '^[0-9]{13}$'
    $legal=AskText 'Razon social exacta del emisor'
    $trade=Read-Host 'Nombre comercial (opcional)'
    $matrix=AskText 'Direccion matriz'
    $branchCode=Ask 'Codigo SRI establecimiento (ej. 001)' '^[0-9]{3}$'
    $branchName=AskText 'Nombre de establecimiento'
    $branchAddress=AskText 'Direccion establecimiento'
    $point=Ask 'Codigo punto de emision (ej. 001)' '^[0-9]{3}$'
    $accounting=AskYesNo 'Obligado a llevar contabilidad segun registro vigente'
    $provider=Ask 'RUC del proveedor del software, verificado para el comprobante' '^[0-9]{13}$'
    $fiscalFrom=Ask 'Inicio comprobado del perfil fiscal AAAA-MM-DD' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $fiscalDate=[datetime]::ParseExact($fiscalFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    $date=Ask 'Fecha real de emision AAAA-MM-DD (debe pertenecer al intervalo fiscal)' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $invoiceDate=[datetime]::ParseExact($date,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $fiscalDate) { throw 'Fecha anterior al inicio comprobado del perfil fiscal.' }
    if ((Read-Host 'Escriba PERFIL GENERAL para confirmar regimen general, NO especial, NO agente de retencion') -cne 'PERFIL GENERAL') {
        throw 'Perfil fiscal no confirmado. El adaptador solo soporta este perfil.'
    }
    $buyerType=Ask 'Comprador NATURAL o LEGAL' '^(NATURAL|LEGAL)$'
    $buyerIdType=Ask 'Identificacion comprador CEDULA o RUC' '^(CEDULA|RUC)$'
    $buyerId=if ($buyerIdType -eq 'RUC') {
        Ask 'RUC comprador' '^[0-9]{13}$'
    } else {
        Ask 'Cedula comprador' '^[0-9]{10}$'
    }
    $buyerName=AskText 'Nombre o razon social del comprador'
    $buyerAddress=AskText 'Direccion fiscal del comprador'
    $serviceName=AskText 'Descripcion precisa de servicio domestico'
    $priceText=Ask 'Precio unitario SIN IVA en USD, punto decimal, maximo 2 decimales' '^[0-9]{1,8}(\.[0-9]{1,2})?$'
    $price=[decimal]::Parse($priceText,[Globalization.CultureInfo]::InvariantCulture)
    if ($price -le 0) { throw 'Importe debe ser mayor a cero.' }
    $ivaCode=Ask 'Codigo oficial de porcentaje IVA vigente en SRI' '^[0-9]{1,10}$'
    $rateText=Ask 'Porcentaje IVA vigente (ej. 15, introducir 15)' '^[0-9]{1,3}(\.[0-9]{1,4})?$'
    $rate=[decimal]::Parse($rateText,[Globalization.CultureInfo]::InvariantCulture)
    if ($rate -gt 100) { throw 'Porcentaje mayor a 100.' }
    $taxFrom=Ask 'Inicio vigencia tasa IVA AAAA-MM-DD' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $taxDate=[datetime]::ParseExact($taxFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $taxDate) { throw 'La tasa no estaba vigente en la fecha de emision.' }
    $paymentSriCode=Ask 'Codigo oficial SRI de forma de pago (2 digitos)' '^[0-9]{2}$'
    $estimated=[math]::Round($price*(1+$rate/100),2,[MidpointRounding]::AwayFromZero)
    Write-Output ('PREVIA: ambiente=1, establecimiento={0}, punto={1}, fecha={2}, subtotal={3:N2}, IVA={4}%, total estimado={5:N2} USD' -f $branchCode,$point,$date,$price,$rate,$estimated)
    Write-Output 'El calculo final y XML se validan en servidor. Revise estos valores ANTES de continuar.'
    if ((Read-Host 'Escriba PREPARAR LOCAL para crear los registros y una sola factura sin enviarla') -cne 'PREPARAR LOCAL') {
        throw 'Preparacion cancelada.'
    }
    $email=Ask 'Correo del administrador backend de certificacion' '^[^@\s]+@[^@\s]+$'
    $password=Read-Host 'Contrasena del backend (oculta)' -AsSecureString
    $plain=[Net.NetworkCredential]::new('', $password).Password
    try {
        $session=Api 'POST' '/auth/login' @{email=$email;password=$plain}
    } finally { $plain=$null }
    if (!$session.accessToken) { throw 'Login no devolvio sesion.' }
    $headers.Authorization="Bearer $($session.accessToken)"
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    $report=Join-Path $dir ('preparation-'+(Uuid)+'.json')
    SaveState 'authenticated'
    $company=Create 'company' 'companyId' 'POST' '/companies' @{ruc=$ruc;legalName=$legal;tradeName=$trade}
    $c=$state.companyId
    $branch=Create 'branch' 'branchId' 'POST' "/companies/$c/branches" @{code=$branchCode;name=$branchName;address=$branchAddress}
    $b=$state.branchId
    $customer=Create 'customer' 'customerId' 'POST' "/companies/$c/customers" @{
        personType=$buyerType;identificationType=$buyerIdType;identification=$buyerId
        legalName=$buyerName;address=$buyerAddress;status='ACTIVE';version=0
    }
    $category=Create 'category' 'categoryId' 'POST' "/companies/$c/catalog/lookups/categories" @{
        code='CERTSERVICE';name='Servicio de certificacion';active=$true
    }
    $unit=Create 'unit' 'unitId' 'POST' "/companies/$c/catalog/lookups/units" @{
        code='CERTUNIT';name='Unidad';active=$true
    }
    $tax=Create 'tax' 'taxId' 'POST' "/companies/$c/catalog/tax-rates" @{
        code='CERTIVA';name='IVA verificado para certificacion';sriTaxCode='2'
        sriPercentageCode=$ivaCode;rate=$rate;validFrom=$taxFrom
    }
    $product=Create 'service' 'productId' 'POST' "/companies/$c/catalog/products" @{
        sku='CERT-SERVICE';name=$serviceName;kind='SERVICE';categoryId=$state.categoryId
        unitId=$state.unitId;price=$price;taxRateIds=@($state.taxId);active=$true;version=0
    }
    $warehouse=Create 'warehouse' 'warehouseId' 'POST' "/companies/$c/inventory/warehouses" @{
        branchId=$b;code='CERT-WH';name='Almacen documental';active=$true
    }
    $method=Create 'payment-method' 'paymentMethodId' 'POST' "/companies/$c/payments/methods" @{
        code='CERT-PAYMENT';name='Forma de pago verificada';sriCode=$paymentSriCode;active=$true
    }
    $stage='sri configuration'
    SaveState 'sri configuration (in progress)'
    Api 'PUT' "/companies/$c/sri/branches/$b/configuration" @{
        environment=1;emissionPoint=$point;matrixAddress=$matrix;branchAddress=$branchAddress
        accountingRequired=$accounting;providerRuc=$provider
        fiscalProfile='GENERAL_NON_SPECIAL_NON_WITHHOLDING';fiscalValidFrom=$fiscalFrom
    } | Out-Null
    $config=Api 'GET' "/companies/$c/sri/branches/$b/configuration?environment=1" $null
    if ($config.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or $config.emissionPoint -ne $point) {
        throw 'La configuracion SRI no coincide. No crear venta.'
    }
    SaveState 'sri configuration'
    $sale=Create 'sale draft' 'saleId' 'POST' "/companies/$c/documents" @{
        requestId=(Uuid);warehouseId=$state.warehouseId;kind='SALE';partyId=$state.customerId
        documentDate=$date;lines=@(@{productId=$state.productId;quantity=1;unitPrice=$price;discount=0})
    }
    $stage='sale confirmation'
    SaveState 'sale confirmation (in progress)'
    $confirmed=Api 'POST' "/companies/$c/documents/$($state.saleId)/confirm" @{requestId=(Uuid)}
    if ($confirmed.status -ne 'CONFIRMED') { throw 'La venta no fue confirmada.' }
    SaveState 'sale confirmation'
    $invoice=Create 'invoice GENERATED' 'invoiceId' 'POST' "/companies/$c/sri/invoices" @{
        requestId=(Uuid);saleId=$state.saleId;environment=1;paymentMethodId=$state.paymentMethodId
    }
    if ($invoice.status -ne 'GENERATED' -or $invoice.environment -ne 1 -or
        $invoice.accessKey -notmatch '^[0-9]{49}$') {
        throw 'Factura creada pero no satisface el preflight; no firmar ni enviar.'
    }
    $state.status='PREPARED'
    SaveState 'invoice GENERATED' 'PREPARED'
    Write-Output 'PREPARADO. NO se firmo ni transmitio al SRI.'
    Write-Output "CompanyId: $($state.companyId)"
    Write-Output "InvoiceId: $($state.invoiceId)"
    Write-Output "Reporte local de identificadores: $report"
    Write-Output 'Siguiente paso: validar XML/valores y despues ejecutar Certificate y Sign del script sri-certification.ps1.'
} catch {
    $exceptionName = $_.Exception.GetType().Name
    $httpStatus = $null
    if ($null -ne $_.Exception.Response) {
        try { $httpStatus = [int]$_.Exception.Response.StatusCode } catch { }
    }
    if ($report) { SaveState "$stage (revisar antes de reintentar)" 'INCOMPLETE' }
    Write-Warning "Fallo en etapa: $stage; tipo: $exceptionName; HTTP: $(if($null -eq $httpStatus){'N/A'}else{$httpStatus})."
    Write-Warning 'No repetir solicitudes de escritura; pueden haber quedado persistidas.'
    if ($report) { Write-Warning "Inspeccione la ubicacion privada del informe: $report" }
    throw 'Preparacion detenida. No se firmo ni transmitio al SRI.'
} finally {
    if ($session) {
        try { Api 'POST' '/auth/logout' $null | Out-Null } catch {}
    }
    $headers.Clear()
    if ($password) { $password.Dispose() }
    $session=$null
}

        }
    }
    $taxFrom=AskDate 'Inicio vigencia tasa IVA AAAA-MM-DD'
    $taxDate=[datetime]::ParseExact($taxFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $taxDate) { throw 'La tasa no estaba vigente en la fecha de emision.' }
    $paymentSriCode=Ask 'Codigo oficial SRI de forma de pago (2 digitos)' '^[0-9]{2}$'
    $estimated=[math]::Round($price*(1+$rate/100),2,[MidpointRounding]::AwayFromZero)
    Write-Output ('PREVIA: ambiente=1, establecimiento={0}, punto={1}, fecha={2}, subtotal={3:N2}, IVA={4}%, total estimado={5:N2} USD' -f $branchCode,$point,$date,$price,$rate,$estimated)
    Write-Output 'El calculo final y XML se validan en servidor. Revise estos valores ANTES de continuar.'
    if ((Read-Host 'Escriba PREPARAR LOCAL para crear los registros y una sola factura sin enviarla') -cne 'PREPARAR LOCAL') {
        throw 'Preparacion cancelada.'
    }
    $email=Ask 'Correo del administrador backend de certificacion' '^[^@\s]+@[^@\s]+$'
    $password=Read-Host 'Contrasena del backend (oculta)' -AsSecureString
    $plain=[Net.NetworkCredential]::new('', $password).Password
    try {
        $session=Api 'POST' '/auth/login' @{email=$email;password=$plain}
    } finally { $plain=$null }
    if (!$session.accessToken) { throw 'Login no devolvio sesion.' }
    $headers.Authorization="Bearer $($session.accessToken)"
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    $report=Join-Path $dir ('preparation-'+(Uuid)+'.json')
    SaveState 'authenticated'
    $company=Create 'company' 'companyId' 'POST' '/companies' @{ruc=$ruc;legalName=$legal;tradeName=$trade}
    $c=$state.companyId
    $branch=Create 'branch' 'branchId' 'POST' "/companies/$c/branches" @{code=$branchCode;name=$branchName;address=$branchAddress}
    $b=$state.branchId
    $customer=Create 'customer' 'customerId' 'POST' "/companies/$c/customers" @{
        personType=$buyerType;identificationType=$buyerIdType;identification=$buyerId
        legalName=$buyerName;address=$buyerAddress;status='ACTIVE';version=0
    }
    $category=Create 'category' 'categoryId' 'POST' "/companies/$c/catalog/lookups/categories" @{
        code='CERTSERVICE';name='Servicio de certificacion';active=$true
    }
    $unit=Create 'unit' 'unitId' 'POST' "/companies/$c/catalog/lookups/units" @{
        code='CERTUNIT';name='Unidad';active=$true
    }
    $tax=Create 'tax' 'taxId' 'POST' "/companies/$c/catalog/tax-rates" @{
        code='CERTIVA';name='IVA verificado para certificacion';sriTaxCode='2'
        sriPercentageCode=$ivaCode;rate=$rate;validFrom=$taxFrom
    }
    $product=Create 'service' 'productId' 'POST' "/companies/$c/catalog/products" @{
        sku='CERT-SERVICE';name=$serviceName;kind='SERVICE';categoryId=$state.categoryId
        unitId=$state.unitId;price=$price;taxRateIds=@($state.taxId);active=$true;version=0
    }
    $warehouse=Create 'warehouse' 'warehouseId' 'POST' "/companies/$c/inventory/warehouses" @{
        branchId=$b;code='CERT-WH';name='Almacen documental';active=$true
    }
    $method=Create 'payment-method' 'paymentMethodId' 'POST' "/companies/$c/payments/methods" @{
        code='CERT-PAYMENT';name='Forma de pago verificada';sriCode=$paymentSriCode;active=$true
    }
    $stage='sri configuration'
    SaveState 'sri configuration (in progress)'
    Api 'PUT' "/companies/$c/sri/branches/$b/configuration" @{
        environment=1;emissionPoint=$point;matrixAddress=$matrix;branchAddress=$branchAddress
        accountingRequired=$accounting;providerRuc=$provider
        fiscalProfile='GENERAL_NON_SPECIAL_NON_WITHHOLDING';fiscalValidFrom=$fiscalFrom
    } | Out-Null
    $config=Api 'GET' "/companies/$c/sri/branches/$b/configuration?environment=1" $null
    if ($config.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or $config.emissionPoint -ne $point) {
        throw 'La configuracion SRI no coincide. No crear venta.'
    }
    SaveState 'sri configuration'
    $sale=Create 'sale draft' 'saleId' 'POST' "/companies/$c/documents" @{
        requestId=(Uuid);warehouseId=$state.warehouseId;kind='SALE';partyId=$state.customerId
        documentDate=$date;lines=@(@{productId=$state.productId;quantity=1;unitPrice=$price;discount=0})
    }
    $stage='sale confirmation'
    SaveState 'sale confirmation (in progress)'
    $confirmed=Api 'POST' "/companies/$c/documents/$($state.saleId)/confirm" @{requestId=(Uuid)}
    if ($confirmed.status -ne 'CONFIRMED') { throw 'La venta no fue confirmada.' }
    SaveState 'sale confirmation'
    $invoice=Create 'invoice GENERATED' 'invoiceId' 'POST' "/companies/$c/sri/invoices" @{
        requestId=(Uuid);saleId=$state.saleId;environment=1;paymentMethodId=$state.paymentMethodId
    }
    if ($invoice.status -ne 'GENERATED' -or $invoice.environment -ne 1 -or
        $invoice.accessKey -notmatch '^[0-9]{49}$') {
        throw 'Factura creada pero no satisface el preflight; no firmar ni enviar.'
    }
    $state.status='PREPARED'
    SaveState 'invoice GENERATED' 'PREPARED'
    Write-Output 'PREPARADO. NO se firmo ni transmitio al SRI.'
    Write-Output "CompanyId: $($state.companyId)"
    Write-Output "InvoiceId: $($state.invoiceId)"
    Write-Output "Reporte local de identificadores: $report"
    Write-Output 'Siguiente paso: validar XML/valores y despues ejecutar Certificate y Sign del script sri-certification.ps1.'
} catch {
    $exceptionName = $_.Exception.GetType().Name
    $httpStatus = $null
    if ($null -ne $_.Exception.Response) {
        try { $httpStatus = [int]$_.Exception.Response.StatusCode } catch { }
    }
    if ($report) { SaveState "$stage (revisar antes de reintentar)" 'INCOMPLETE' }
    Write-Warning "Fallo en etapa: $stage; tipo: $exceptionName; HTTP: $(if($null -eq $httpStatus){'N/A'}else{$httpStatus})."
    Write-Warning 'No repetir solicitudes de escritura; pueden haber quedado persistidas.'
    if ($report) { Write-Warning "Inspeccione la ubicacion privada del informe: $report" }
    throw 'Preparacion detenida. No se firmo ni transmitio al SRI.'
} finally {
    if ($session) {
        try { Api 'POST' '/auth/logout' $null | Out-Null } catch {}
    }
    $headers.Clear()
    if ($password) { $password.Dispose() }
    $session=$null
}
 }
function AskDate([string]$title,[string]$default='') {
    while ($true) {
        $hint = if ($default) { "$title [ENTER = $default]" } else { $title }
        $value = (Read-Host $hint).Trim()
        if (!$value -and $default) { $value=$default }
        try {
            [void][datetime]::ParseExact($value,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
            return $value
        } catch {
            Write-Warning 'Fecha incorrecta. Use AAAA-MM-DD y verifique dia/mes.'
        }
    }
}
function AskYesNo([string]$title) { (Ask "$title (SI/NO)" '^(SI|NO)$') -eq 'SI' }
function Uuid() { [guid]::NewGuid().ToString() }
function SaveState([string]$step,[string]$status='PREPARING') {
    $state.stage=$step; $state.status=$status
    $state | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $report -Encoding utf8
}
function Api([string]$method,[string]$path,$body) {
    $params = @{
        Method=$method;Uri="$base/api/v1$path";Headers=$headers
        TimeoutSec=35;MaximumRedirection=0
    }
    if ($null -ne $body) {
        $params.ContentType='application/json'
        $params.Body=ConvertTo-Json -InputObject $body -Depth 12 -Compress
    }
    Invoke-RestMethod @params
}
function Create([string]$name,[string]$key,[string]$method,[string]$path,$body) {
    $script:stage = $name
    # The API may commit even if the response is lost. Never auto-retry a write.
    SaveState "$name (in progress)"
    $result=Api $method $path $body
    if (!$result.id) { throw 'No se recibio el ID esperado; no repetir la solicitud.' }
    $state[$key]=[guid]::Parse([string]$result.id).ToString()
    SaveState $name
    return $result
}
try {
    $dockerType = (& docker info --format '{{.OSType}}' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ([string]$dockerType).Trim() -ne 'linux') {
        throw 'Docker Linux no disponible.'
    }
    $running = (& docker ps --quiet --filter "name=^/$container$" --filter "label=com.docker.compose.project=$project" --filter 'label=com.docker.compose.service=backend' 2>$null)
    if ($LASTEXITCODE -ne 0 -or !([string]$running).Trim()) {
        throw 'No se encontro el backend del proyecto de certificacion esperado.'
    }
    $mapping = (& docker port $container '8080/tcp' 2>$null)
    if ($LASTEXITCODE -ne 0 -or ((@($mapping) -join ';') -ne "127.0.0.1:$port")) {
        throw 'El puerto local no coincide con el proyecto de certificacion aislado.'
    }
    foreach($name in @('SRI_NETWORK_ENABLED','SRI_PRODUCTION_ENABLED','SRI_WORKER_ENABLED')) {
        $flag=(& docker exec $container printenv $name 2>$null)
        if ($LASTEXITCODE -ne 0 -or ([string]$flag).Trim() -cne 'false') {
            throw "El backend no tiene $name=false; detenga la preparacion."
        }
    }
    $health=Invoke-RestMethod "$base/actuator/health" -TimeoutSec 5 -MaximumRedirection 0
    if ($health.status -ne 'UP') { throw 'El backend de certificacion no esta saludable.' }
    if (Test-Path -LiteralPath $dir) {
        $pending=Get-ChildItem -LiteralPath $dir -Filter 'preparation-*.json' -File |
            Where-Object { (Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json).status -ne 'PREPARED' }
        if ($pending) { throw 'Existe una preparacion incompleta. Revise su informe antes de crear otra factura.' }
    }
    Write-Output 'Se preparara UNA factura local sin firma ni envio al SRI.'
    Write-Output 'Solo utilice datos tributarios verificados y una operacion real admitida (servicio domestico con IVA).'
    Write-Output 'Los datos se guardan en la base local certification; no se escriben en Git.'
    if ((Read-Host 'Escriba DATOS VERIFICADOS si contrasto RUC, regimen, tarifas, firma y establecimiento con el SRI') -cne 'DATOS VERIFICADOS') {
        throw 'No se autorizo la preparacion.'
    }
    $ruc=Ask 'RUC emisor (13 digitos)' '^[0-9]{13}$'
    $legal=AskText 'Razon social exacta del emisor'
    $trade=Read-Host 'Nombre comercial (opcional)'
    $matrix=AskText 'Direccion matriz'
    $branchCode=Ask 'Codigo SRI establecimiento (ej. 001)' '^[0-9]{3}$'
    $branchName=AskText 'Nombre de establecimiento'
    $branchAddress=AskText 'Direccion establecimiento'
    $point=Ask 'Codigo punto de emision (ej. 001)' '^[0-9]{3}$'
    $accounting=AskYesNo 'Obligado a llevar contabilidad segun registro vigente'
    $provider=Ask 'RUC del proveedor del software, verificado para el comprobante' '^[0-9]{13}$'
    $fiscalFrom=Ask 'Inicio comprobado del perfil fiscal AAAA-MM-DD' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $fiscalDate=[datetime]::ParseExact($fiscalFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    $date=Ask 'Fecha real de emision AAAA-MM-DD (debe pertenecer al intervalo fiscal)' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $invoiceDate=[datetime]::ParseExact($date,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $fiscalDate) { throw 'Fecha anterior al inicio comprobado del perfil fiscal.' }
    if ((Read-Host 'Escriba PERFIL GENERAL para confirmar regimen general, NO especial, NO agente de retencion') -cne 'PERFIL GENERAL') {
        throw 'Perfil fiscal no confirmado. El adaptador solo soporta este perfil.'
    }
    $buyerType=Ask 'Comprador NATURAL o LEGAL' '^(NATURAL|LEGAL)$'
    $buyerIdType=Ask 'Identificacion comprador CEDULA o RUC' '^(CEDULA|RUC)$'
    $buyerId=if ($buyerIdType -eq 'RUC') {
        Ask 'RUC comprador' '^[0-9]{13}$'
    } else {
        Ask 'Cedula comprador' '^[0-9]{10}$'
    }
    $buyerName=AskText 'Nombre o razon social del comprador'
    $buyerAddress=AskText 'Direccion fiscal del comprador'
    $serviceName=AskText 'Descripcion precisa de servicio domestico'
    $priceText=Ask 'Precio unitario SIN IVA en USD, punto decimal, maximo 2 decimales' '^[0-9]{1,8}(\.[0-9]{1,2})?$'
    $price=[decimal]::Parse($priceText,[Globalization.CultureInfo]::InvariantCulture)
    if ($price -le 0) { throw 'Importe debe ser mayor a cero.' }
    $ivaCode=Ask 'Codigo oficial de porcentaje IVA vigente en SRI' '^[0-9]{1,10}$'
    $rateText=Ask 'Porcentaje IVA vigente (ej. 15, introducir 15)' '^[0-9]{1,3}(\.[0-9]{1,4})?$'
    $rate=[decimal]::Parse($rateText,[Globalization.CultureInfo]::InvariantCulture)
    if ($rate -gt 100) { throw 'Porcentaje mayor a 100.' }
    $taxFrom=Ask 'Inicio vigencia tasa IVA AAAA-MM-DD' '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
    $taxDate=[datetime]::ParseExact($taxFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
    if ($invoiceDate -lt $taxDate) { throw 'La tasa no estaba vigente en la fecha de emision.' }
    $paymentSriCode=Ask 'Codigo oficial SRI de forma de pago (2 digitos)' '^[0-9]{2}$'
    $estimated=[math]::Round($price*(1+$rate/100),2,[MidpointRounding]::AwayFromZero)
    Write-Output ('PREVIA: ambiente=1, establecimiento={0}, punto={1}, fecha={2}, subtotal={3:N2}, IVA={4}%, total estimado={5:N2} USD' -f $branchCode,$point,$date,$price,$rate,$estimated)
    Write-Output 'El calculo final y XML se validan en servidor. Revise estos valores ANTES de continuar.'
    if ((Read-Host 'Escriba PREPARAR LOCAL para crear los registros y una sola factura sin enviarla') -cne 'PREPARAR LOCAL') {
        throw 'Preparacion cancelada.'
    }
    $email=Ask 'Correo del administrador backend de certificacion' '^[^@\s]+@[^@\s]+$'
    $password=Read-Host 'Contrasena del backend (oculta)' -AsSecureString
    $plain=[Net.NetworkCredential]::new('', $password).Password
    try {
        $session=Api 'POST' '/auth/login' @{email=$email;password=$plain}
    } finally { $plain=$null }
    if (!$session.accessToken) { throw 'Login no devolvio sesion.' }
    $headers.Authorization="Bearer $($session.accessToken)"
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    $report=Join-Path $dir ('preparation-'+(Uuid)+'.json')
    SaveState 'authenticated'
    $company=Create 'company' 'companyId' 'POST' '/companies' @{ruc=$ruc;legalName=$legal;tradeName=$trade}
    $c=$state.companyId
    $branch=Create 'branch' 'branchId' 'POST' "/companies/$c/branches" @{code=$branchCode;name=$branchName;address=$branchAddress}
    $b=$state.branchId
    $customer=Create 'customer' 'customerId' 'POST' "/companies/$c/customers" @{
        personType=$buyerType;identificationType=$buyerIdType;identification=$buyerId
        legalName=$buyerName;address=$buyerAddress;status='ACTIVE';version=0
    }
    $category=Create 'category' 'categoryId' 'POST' "/companies/$c/catalog/lookups/categories" @{
        code='CERTSERVICE';name='Servicio de certificacion';active=$true
    }
    $unit=Create 'unit' 'unitId' 'POST' "/companies/$c/catalog/lookups/units" @{
        code='CERTUNIT';name='Unidad';active=$true
    }
    $tax=Create 'tax' 'taxId' 'POST' "/companies/$c/catalog/tax-rates" @{
        code='CERTIVA';name='IVA verificado para certificacion';sriTaxCode='2'
        sriPercentageCode=$ivaCode;rate=$rate;validFrom=$taxFrom
    }
    $product=Create 'service' 'productId' 'POST' "/companies/$c/catalog/products" @{
        sku='CERT-SERVICE';name=$serviceName;kind='SERVICE';categoryId=$state.categoryId
        unitId=$state.unitId;price=$price;taxRateIds=@($state.taxId);active=$true;version=0
    }
    $warehouse=Create 'warehouse' 'warehouseId' 'POST' "/companies/$c/inventory/warehouses" @{
        branchId=$b;code='CERT-WH';name='Almacen documental';active=$true
    }
    $method=Create 'payment-method' 'paymentMethodId' 'POST' "/companies/$c/payments/methods" @{
        code='CERT-PAYMENT';name='Forma de pago verificada';sriCode=$paymentSriCode;active=$true
    }
    $stage='sri configuration'
    SaveState 'sri configuration (in progress)'
    Api 'PUT' "/companies/$c/sri/branches/$b/configuration" @{
        environment=1;emissionPoint=$point;matrixAddress=$matrix;branchAddress=$branchAddress
        accountingRequired=$accounting;providerRuc=$provider
        fiscalProfile='GENERAL_NON_SPECIAL_NON_WITHHOLDING';fiscalValidFrom=$fiscalFrom
    } | Out-Null
    $config=Api 'GET' "/companies/$c/sri/branches/$b/configuration?environment=1" $null
    if ($config.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or $config.emissionPoint -ne $point) {
        throw 'La configuracion SRI no coincide. No crear venta.'
    }
    SaveState 'sri configuration'
    $sale=Create 'sale draft' 'saleId' 'POST' "/companies/$c/documents" @{
        requestId=(Uuid);warehouseId=$state.warehouseId;kind='SALE';partyId=$state.customerId
        documentDate=$date;lines=@(@{productId=$state.productId;quantity=1;unitPrice=$price;discount=0})
    }
    $stage='sale confirmation'
    SaveState 'sale confirmation (in progress)'
    $confirmed=Api 'POST' "/companies/$c/documents/$($state.saleId)/confirm" @{requestId=(Uuid)}
    if ($confirmed.status -ne 'CONFIRMED') { throw 'La venta no fue confirmada.' }
    SaveState 'sale confirmation'
    $invoice=Create 'invoice GENERATED' 'invoiceId' 'POST' "/companies/$c/sri/invoices" @{
        requestId=(Uuid);saleId=$state.saleId;environment=1;paymentMethodId=$state.paymentMethodId
    }
    if ($invoice.status -ne 'GENERATED' -or $invoice.environment -ne 1 -or
        $invoice.accessKey -notmatch '^[0-9]{49}$') {
        throw 'Factura creada pero no satisface el preflight; no firmar ni enviar.'
    }
    $state.status='PREPARED'
    SaveState 'invoice GENERATED' 'PREPARED'
    Write-Output 'PREPARADO. NO se firmo ni transmitio al SRI.'
    Write-Output "CompanyId: $($state.companyId)"
    Write-Output "InvoiceId: $($state.invoiceId)"
    Write-Output "Reporte local de identificadores: $report"
    Write-Output 'Siguiente paso: validar XML/valores y despues ejecutar Certificate y Sign del script sri-certification.ps1.'
} catch {
    $exceptionName = $_.Exception.GetType().Name
    $httpStatus = $null
    if ($null -ne $_.Exception.Response) {
        try { $httpStatus = [int]$_.Exception.Response.StatusCode } catch { }
    }
    if ($report) { SaveState "$stage (revisar antes de reintentar)" 'INCOMPLETE' }
    Write-Warning "Fallo en etapa: $stage; tipo: $exceptionName; HTTP: $(if($null -eq $httpStatus){'N/A'}else{$httpStatus})."
    Write-Warning 'No repetir solicitudes de escritura; pueden haber quedado persistidas.'
    if ($report) { Write-Warning "Inspeccione la ubicacion privada del informe: $report" }
    throw 'Preparacion detenida. No se firmo ni transmitio al SRI.'
} finally {
    if ($session) {
        try { Api 'POST' '/auth/logout' $null | Out-Null } catch {}
    }
    $headers.Clear()
    if ($password) { $password.Dispose() }
    $session=$null
}
