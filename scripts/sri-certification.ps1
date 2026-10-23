#requires -Version 7.0
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('Certificate','CertificateStatus','Review','InvoiceStatus','Sign','Submit','Query','Download')][string]$Action,
    [Parameter(Mandatory)][guid]$CompanyId,
    [guid]$InvoiceId,
    [uri]$BaseUri = 'http://localhost:18081'
)
$ErrorActionPreference = 'Stop'
if ($BaseUri.UserInfo -or $BaseUri.Query -or $BaseUri.Fragment -or
    ($BaseUri.Scheme -ne 'https' -and !($BaseUri.Scheme -eq 'http' -and $BaseUri.IsLoopback))) {
    throw 'Use HTTPS or HTTP loopback without credentials/query in the URL.'
}
if ($Action -notin @('Certificate','CertificateStatus') -and $InvoiceId -eq [guid]::Empty) { throw 'InvoiceId is required.' }
$base = $BaseUri.AbsoluteUri.TrimEnd('/')
$headers = @{}
$loginPassword = $null
$certificatePassword = $null
$session = $null
$stage = 'init'
$pinDirectory=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Facturacion/Certification/PublicPins'
$pinPath=Join-Path $pinDirectory "$CompanyId.sha256"
function Api([string]$Method,[string]$Path,$Body) {
    $params = @{Method=$Method; Uri="$base/api/v1$Path"; Headers=$headers; TimeoutSec=75; MaximumRedirection=0}
    if ($null -ne $Body) { $params.ContentType='application/json'; $params.Body=ConvertTo-Json $Body -Depth 8 }
    Invoke-RestMethod @params
}
function ReadInvoiceXml([string]$Text) {
    $settings = [System.Xml.XmlReaderSettings]::new()
    $settings.DtdProcessing = [System.Xml.DtdProcessing]::Prohibit
    $settings.XmlResolver = $null
    $settings.MaxCharactersInDocument = 4000000
    $reader = [System.Xml.XmlReader]::Create([System.IO.StringReader]::new($Text),$settings)
    try { $doc=[System.Xml.XmlDocument]::new(); $doc.XmlResolver=$null; $doc.Load($reader); return ,$doc }
    finally { $reader.Dispose() }
}
function VerifySignedInvoice([string]$Path) {
    if(!(Test-Path -LiteralPath $pinPath)){throw 'Enroll the certificate locally to establish its public fingerprint before signing/submitting.'}
    $folder=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) ('Facturacion/Certification/Evidence/preflight-'+[guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path $folder | Out-Null
    $signedPath=Join-Path $folder 'SIGNED.xml'
    Invoke-WebRequest -Uri "$base/api/v1$Path/artifacts/SIGNED" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0 -OutFile $signedPath
    & "$PSScriptRoot/verify-sri-signature.ps1" -XmlPath $signedPath -ExpectedCertificateSha256 (Get-Content -LiteralPath $pinPath -Raw).Trim()
    (Get-FileHash -LiteralPath $signedPath -Algorithm SHA256).Hash | Set-Content -LiteralPath (Join-Path $folder 'SIGNED.sha256')
    Write-Output "Preflight offline conservado en $folder. No se transmitio al SRI."
}
try {
    $stage = 'backend login'
    $email = Read-Host 'Email backend de certificacion'
    $loginPassword = Read-Host 'Password backend (no se guarda)' -AsSecureString
    $session = Api POST '/auth/login' @{email=$email;password=[System.Net.NetworkCredential]::new('', $loginPassword).Password}
    $headers.Authorization = "Bearer $($session.accessToken)"
    $scope = "/companies/$CompanyId/sri"
    if ($Action -eq 'CertificateStatus') {
        $stage = 'certificate status'
        $installed = Api GET "$scope/certificate/status" $null
        if ($installed.configured) {
            Write-Output 'Certificado: CONFIGURADO. Se reutilizara para firmar facturas nuevas de esta empresa, sin solicitar de nuevo la clave.'
        } else {
            Write-Output 'Certificado: PENDIENTE. Suba su archivo .p12 y clave una sola vez mediante -Action Certificate.'
        }
        return
    }
    if ($Action -eq 'Certificate') {
        $stage = 'certificate status'
        $existing = Api GET "$scope/certificate/status" $null
        if ($existing.configured) {
            Write-Output 'Esta empresa ya tiene un certificado cargado y cifrado. La sustitucion requiere confirmacion.'
            $confirm = Read-Host 'Escriba REEMPLAZAR CERTIFICADO si desea sustituirlo, o ENTER para cancelar'
            if ($confirm -cne 'REEMPLAZAR CERTIFICADO') {
                Write-Output 'No se hicieron cambios en el certificado existente.'
                return
            }
        }
        $stage = 'certificate file selection'
        $certificatePath = (Read-Host 'Ruta local del PKCS12 (fuera del repositorio)').Trim()
        # Read-Host does not parse shell quotes; Windows Explorer sometimes copies
        # paths surrounded by balanced quotes. Remove only the outer pair.
        if ($certificatePath.Length -ge 2 -and
            (($certificatePath.StartsWith('"') -and $certificatePath.EndsWith('"')) -or
             ($certificatePath.StartsWith("'") -and $certificatePath.EndsWith("'")))) {
            $certificatePath = $certificatePath.Substring(1, $certificatePath.Length - 2)
        }
        $file = Get-Item -LiteralPath $certificatePath -ErrorAction Stop
        $repo = [System.IO.Path]::GetFullPath((Split-Path $PSScriptRoot -Parent)) + [System.IO.Path]::DirectorySeparatorChar
        if ($file.PSIsContainer) { throw 'The path must refer to a PKCS12 file, not a directory.' }
        if ($file.FullName.StartsWith($repo,[StringComparison]::OrdinalIgnoreCase)) { throw 'Move the certificate outside the repository before continuing.' }
        if ($file.Extension -notin @('.p12','.pfx') -or $file.Length -gt 1000000) { throw 'Invalid PKCS12 file.' }
        $stage = 'local PKCS12 import'
        $certificatePassword = Read-Host 'Password PKCS12 (entrada segura)' -AsSecureString
        $localCertificate=[Security.Cryptography.X509Certificates.X509Certificate2]::new(
            [IO.File]::ReadAllBytes($file.FullName),
            [System.Net.NetworkCredential]::new('', $certificatePassword).Password,
            [Security.Cryptography.X509Certificates.X509KeyStorageFlags]::EphemeralKeySet)
        try { $publicFingerprint=$localCertificate.GetCertHashString([Security.Cryptography.HashAlgorithmName]::SHA256) }
        finally { $localCertificate.Dispose() }
        $stage = 'backend certificate upload'
        # Multipart exists only in process memory; never echo the request or write it to a file.
        Invoke-RestMethod -Method Put -Uri "$base/api/v1$scope/certificate" -Headers $headers -TimeoutSec 75 -MaximumRedirection 0 -Form @{
            file=$file; password=[System.Net.NetworkCredential]::new('', $certificatePassword).Password
        } | Out-Null
        $stage = 'local public fingerprint storage'
        New-Item -ItemType Directory -Path $pinDirectory -Force | Out-Null
        $publicFingerprint | Set-Content -LiteralPath $pinPath
        $stage = 'completed'
        Write-Output 'Certificado validado tecnicamente y almacenado cifrado. No se transmitio al SRI.'
        Write-Output "Huella publica SHA256 para verificar el XML offline: $publicFingerprint"
        return
    }
    $path = "$scope/invoices/$InvoiceId"
    $invoice = Api GET $path $null
    if ($invoice.environment -ne 1) { throw 'Only SRI certification environment 1 is permitted.' }
    switch ($Action) {
        'InvoiceStatus' {
            $stage = 'read-only invoice status'
            $processing = Api GET "$path/processing" $null
            Write-Output "Estado: $($invoice.status); ambiente: $($invoice.environment); intentos: $($invoice.attempts); procesamiento iniciado: $([bool]$processing.initiatedAt); autorizacion registrada: $([bool]$processing.authorizedAt)"
            Write-Output 'Solo consulta local; no hubo envio ni solicitud SOAP al SRI.'
            return
        }
        'Review' {
            # Only GET operations. Keep the XML and personal tax fields in memory:
            # the user reviews them locally, never as chat or repository attachments.
            $stage = 'read-only fiscal XML review'
            $raw = Invoke-WebRequest -Uri "$base/api/v1$path/artifacts/GENERATED" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0
            $xml = ReadInvoiceXml $raw.Content
            if ($xml.DocumentElement.LocalName -ne 'factura') { throw 'The generated artifact is not an invoice XML.' }
            $tax = $xml.factura.infoTributaria
            $info = $xml.factura.infoFactura
            if ([string]$tax.ambiente -ne '1' -or [string]$tax.claveAcceso -ne [string]$invoice.accessKey) {
                throw 'Invoice environment or access key mismatch.'
            }
            $fiscal = Api GET "$scope/branches/$($invoice.branchId)/configuration?environment=1" $null
            $lines = @($xml.SelectNodes('/factura/detalles/detalle'))
            $taxes = @($xml.SelectNodes('/factura/infoFactura/totalConImpuestos/totalImpuesto'))
            Write-Output '==== VISTA PREVIA FISCAL PRIVADA — NO COMPARTIR ESTA SALIDA NI EL XML ===='
            Write-Output "Estado factura: $($invoice.status); ambiente: PRUEBAS; fecha: $($info.fechaEmision)"
            Write-Output "Emisor (razon social): $($tax.razonSocial)"
            Write-Output "RUC emisor: $($tax.ruc)"
            Write-Output "Direccion matriz: $($tax.dirMatriz)"
            Write-Output "Direccion establecimiento: $($info.dirEstablecimiento)"
            Write-Output "Numero comprobante: $($tax.estab)-$($tax.ptoEmi)-$($tax.secuencial)"
            Write-Output "Obligado contabilidad: $($info.obligadoContabilidad)"
            Write-Output "Perfil fiscal declarado: $($fiscal.fiscalProfile) (desde: $($fiscal.fiscalValidFrom); hasta: $($fiscal.fiscalValidTo))"
            Write-Output "RUC proveedor software declarado: $($fiscal.providerRuc)"
            Write-Output "Tipo comprador: $($info.tipoIdentificacionComprador); comprador: $($info.razonSocialComprador)"
            Write-Output "Identificacion comprador: $($info.identificacionComprador)"
            Write-Output "Direccion comprador: $($info.direccionComprador)"
            Write-Output "Subtotal: $($info.totalSinImpuestos); descuento: $($info.totalDescuento); total: $($info.importeTotal) USD"
            foreach ($detail in $lines) {
                Write-Output "Detalle: $($detail.descripcion) | cantidad: $($detail.cantidad) | unitario: $($detail.precioUnitario) | subtotal: $($detail.precioTotalSinImpuesto)"
                foreach ($impuesto in @($detail.SelectNodes('impuestos/impuesto'))) {
                    Write-Output "  IVA: codigo=$($impuesto.codigo), porcentaje SRI=$($impuesto.codigoPorcentaje), tarifa=$($impuesto.tarifa), valor=$($impuesto.valor)"
                }
            }
            foreach ($summaryTax in $taxes) {
                Write-Output "Impuesto agregado: codigo=$($summaryTax.codigo), porcentaje SRI=$($summaryTax.codigoPorcentaje), base=$($summaryTax.baseImponible), valor=$($summaryTax.valor)"
            }
            foreach ($payment in @($xml.SelectNodes('/factura/infoFactura/pagos/pago'))) {
                Write-Output "Pago: codigo SRI=$($payment.formaPago), total=$($payment.total)"
            }
            Write-Output 'Revise personalmente cada valor contra RUC, documento del comprador, regimen, servicio real y tarifas vigentes.'
            Write-Output 'No se firmo, no se escribieron archivos y no se transmitio al SRI.'
            return
        }
        'Sign' {
            $result = Api POST "$path/sign" $null
            VerifySignedInvoice $path
            Write-Output "Estado: $($result.status). Firma local; no se solicito recepcion."
        }
        'Submit' {
            $stage = 'single transmission preflight'
            $processing = Api GET "$path/processing" $null
            if ($invoice.status -ne 'SIGNED' -or [int]$invoice.attempts -ne 0 -or
                $null -ne $processing.initiatedAt -or $null -ne $processing.initiatedBy) {
                throw 'This invoice has already entered processing or is not ready for first transmission. Do not submit again; check InvoiceStatus, Query and the attempt history.'
            }
            VerifySignedInvoice $path
            $raw = Invoke-WebRequest -Uri "$base/api/v1$path/artifacts/GENERATED" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0
            $xml = ReadInvoiceXml $raw.Content
            if ($xml.factura.infoTributaria.ambiente -ne '1' -or $xml.factura.infoTributaria.claveAcceso -ne $invoice.accessKey) { throw 'Invoice context mismatch.' }
            $fiscal = Api GET "$scope/branches/$($invoice.branchId)/configuration?environment=1" $null
            if($fiscal.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or !$fiscal.fiscalValidFrom){throw 'Confirm the supported fiscal profile before official submission.'}
            $invoiceDate=[datetime]::ParseExact([string]$xml.factura.infoFactura.fechaEmision,'dd/MM/yyyy',[Globalization.CultureInfo]::InvariantCulture)
            $validFrom=[datetime]::ParseExact([string]$fiscal.fiscalValidFrom,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture)
            if($invoiceDate -lt $validFrom -or ($fiscal.fiscalValidTo -and $invoiceDate -gt [datetime]::ParseExact([string]$fiscal.fiscalValidTo,'yyyy-MM-dd',[Globalization.CultureInfo]::InvariantCulture))){throw 'Invoice date is outside the declared fiscal interval.'}
            $ruc = [string]$xml.factura.infoTributaria.ruc
            Write-Output "AMBIENTE: PRUEBAS / CERTIFICACION; TIPO: FACTURA"
            Write-Output 'PERFIL DECLARADO: GENERAL; NO ESPECIAL; NO AGENTE DE RETENCION'
            Write-Output "RUC: $($ruc.Substring(0,3))*******$($ruc.Substring(10)); NUMERO: $($xml.factura.infoTributaria.estab)-$($invoice.emissionPoint)-$('{0:D9}' -f [long]$invoice.sequence)"
            Write-Output "CLAVE: $($invoice.accessKey); TOTAL: $($xml.factura.infoFactura.importeTotal) USD"
            Write-Output 'Confirme previamente regimen soportado, tarifas por vigencia, habilitacion y representacion del firmante. Esta accion puede transmitir datos al SRI.'
            $confirmation = Read-Host "Escriba EMITIR PRUEBAS $($invoice.accessKey) para autorizar"
            if ($confirmation -cne "EMITIR PRUEBAS $($invoice.accessKey)") { throw 'Transmission cancelled: confirmation did not match.' }
            # Recheck immediately before the only POST. A timeout after POST is
            # ambiguous: NEVER rerun Submit; query status/authorization instead.
            $latest = Api GET $path $null
            $latestProcessing = Api GET "$path/processing" $null
            if ($latest.status -ne 'SIGNED' -or [int]$latest.attempts -ne 0 -or
                $null -ne $latestProcessing.initiatedAt -or $null -ne $latestProcessing.initiatedBy) {
                throw 'Processing state changed during confirmation. No POST sent; inspect status.'
            }
            $stage = 'one-time SRI test submission'
            $result = Api POST "$path/process" $null
            Write-Output "Estado: $($result.status). RECIBIDA no equivale a AUTORIZADO. Use Query con el mismo InvoiceId."
        }
        'Query' {
            $result = Api POST "$path/authorization-query" $null
            Write-Output "Estado: $($result.status). Esta operacion nunca envia a recepcion. Respete nextAttempt antes de repetir."
            $history = Api GET "$path/attempts?page=0&size=20" $null
            foreach($attempt in $history) {
                Write-Output "Intento $($attempt.id): $($attempt.phase) / $($attempt.outcome); fecha=$($attempt.occurredAt); codigos=$($attempt.messageCodes -join ','); respuesta legible=$($attempt.responseReadable)"
            }
        }
        'Download' {
            if ($invoice.status -ne 'AUTHORIZED') { throw 'Official authorization is required for the evidence package.' }
            $folder = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) ('Facturacion/Certification/Evidence/'+[guid]::NewGuid().ToString('N'))
            New-Item -ItemType Directory -Path $folder | Out-Null
            foreach ($artifact in @('GENERATED','SIGNED','AUTHORIZATION')) {
                Invoke-WebRequest -Uri "$base/api/v1$path/artifacts/$artifact" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0 -OutFile (Join-Path $folder "$artifact.xml")
            }
            Invoke-WebRequest -Uri "$base/api/v1$path/ride" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0 -OutFile (Join-Path $folder 'ride.html')
            Invoke-WebRequest -Uri "$base/api/v1$path/ride.pdf" -Headers $headers -TimeoutSec 30 -MaximumRedirection 0 -OutFile (Join-Path $folder 'ride.pdf')
            Get-ChildItem -LiteralPath $folder -File | Get-FileHash -Algorithm SHA256 | Select-Object @{Name='File';Expression={Split-Path $_.Path -Leaf}},Hash | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $folder 'sha256.json')
            Write-Output "Evidencias privadas en $folder. No subirlas a Git ni adjuntarlas a chats."
        }
    }
} catch {
    # Do not print raw exception messages, URLs, HTTP bodies or certificate data.
    # Some HTTP exceptions include private request/response fields.
    $type = $_.Exception.GetType().Name
    $status = 'N/A'
    if ($null -ne $_.Exception.Response) {
        try { $status = [string][int]$_.Exception.Response.StatusCode } catch { }
    }
    $certificateStage = 'N/A'
    if ($null -ne $_.Exception.Response) {
        try {
            $candidate = @($_.Exception.Response.Headers.GetValues('X-Sri-Certificate-Stage'))[0]
            $allowedStages = @('PKCS12_OPEN','SIGNING_KEY','CERTIFICATE_VALIDITY',
                'CERTIFICATE_CHAIN','KEY_ALGORITHM','XML_SIGNATURE','SIGNATURE_SELF_CHECK')
            if ($candidate -cin $allowedStages) { $certificateStage = $candidate }
        } catch { }
    }
    Write-Warning "Fallo en etapa: $stage; tipo: $type; HTTP: $status; validacion PKCS12: $certificateStage."
    if ($Action -eq 'Certificate') {
        if ($stage -eq 'local PKCS12 import') {
            Write-Warning 'El archivo no pudo abrirse localmente o no permitio leer su certificado. Compruebe su clave, vigencia y formato SIN compartirlos.'
        } elseif ($stage -eq 'backend certificate upload') {
            Write-Warning 'La lectura local termino; el backend rechazo o no confirmo la importacion. Consulte CertificateStatus antes de otro intento.'
        } elseif ($stage -eq 'local public fingerprint storage') {
            Write-Warning 'La subida al backend pudo haber terminado, pero no pudo guardarse la huella publica local. NO vuelva a cargar el certificado antes de consultar CertificateStatus.'
        }
    }
    if ($stage -eq 'one-time SRI test submission') {
        Write-Warning 'Resultado de transmision INDETERMINADO: el POST pudo alcanzar el backend o el SRI. NO repita Submit. Consulte InvoiceStatus y, segun el estado, Query.'
    } elseif ($stage -eq 'single transmission preflight') {
        Write-Warning 'La operacion fallo antes de enviar el POST de proceso al backend. No se solicito recepcion SRI.'
    } elseif ($stage -eq 'backend login' -and $status -eq '401') {
        Write-Warning 'El backend rechazo las credenciales. Compruebe email y contraseña localmente antes de intentar iniciar sesion una sola vez. No comparta contraseñas ni pruebe varias combinaciones.'
    } elseif ($Action -eq 'Sign' -and $stage -ne 'backend login') {
        Write-Warning 'La firma pudo persistirse incluso si la verificacion local posterior fallo. Consulte InvoiceStatus y compruebe la evidencia, sin crear otra factura.'
    }
    Write-Error 'Operacion detenida. Verifique el estado actual antes de cualquier nueva accion. No publique logs ni archivos privados.' -ErrorAction Continue
    exit 1
} finally {
    if ($session) { try { Api POST '/auth/logout' $null | Out-Null } catch { } }
    $headers.Clear()
    if ($loginPassword) { $loginPassword.Dispose() }
    if ($certificatePassword) { $certificatePassword.Dispose() }
    $session=$null
}
