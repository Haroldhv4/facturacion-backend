#requires -Version 7.0
param(
    [Parameter(Mandatory)][string]$XmlPath,
    [Parameter(Mandatory)][ValidatePattern('^[A-Fa-f0-9]{64}$')][string]$ExpectedCertificateSha256
)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Security.Cryptography.Xml
$certificate=$null
try {
    $file=Get-Item -LiteralPath $XmlPath
    if($file.Length -gt 4000000){throw 'XML too large'}
    $settings=[Xml.XmlReaderSettings]::new()
    $settings.DtdProcessing=[Xml.DtdProcessing]::Prohibit
    $settings.XmlResolver=$null
    $settings.MaxCharactersInDocument=4000000
    $reader=[Xml.XmlReader]::Create($file.FullName,$settings)
    try {
        $document=[Xml.XmlDocument]::new();$document.PreserveWhitespace=$true;$document.XmlResolver=$null
        $document.Load($reader)
    } finally { $reader.Dispose() }
    if($document.DocumentElement.Name -ne 'factura' -or $document.DocumentElement.GetAttribute('id') -ne 'comprobante'){throw 'Invalid root'}
    $namespace=[Xml.XmlNamespaceManager]::new($document.NameTable)
    $namespace.AddNamespace('ds','http://www.w3.org/2000/09/xmldsig#')
    $signatures=$document.SelectNodes('//ds:Signature',$namespace)
    if($signatures.Count -ne 1 -or $signatures[0].ParentNode -ne $document.DocumentElement){throw 'Invalid signature count'}
    $ids=[Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    foreach($element in $document.SelectNodes('//*')){
        foreach($name in @('id','Id','ID')){
            if($element.HasAttribute($name) -and !$ids.Add($element.GetAttribute($name))){throw 'Duplicate XML ID'}
        }
    }
    $certificates=$signatures[0].SelectNodes('ds:KeyInfo/ds:X509Data/ds:X509Certificate',$namespace)
    if($certificates.Count -ne 1){throw 'Exactly one signing certificate expected'}
    $certificate=[Security.Cryptography.X509Certificates.X509Certificate2]::new([Convert]::FromBase64String($certificates[0].InnerText))
    if($certificate.GetCertHashString([Security.Cryptography.HashAlgorithmName]::SHA256) -ine $ExpectedCertificateSha256){throw 'Certificate mismatch'}
    $signed=[Security.Cryptography.Xml.SignedXml]::new($document)
    $signed.Resolver=$null
    $signed.LoadXml($signatures[0])
    if($signed.SignedInfo.SignatureMethod -ne 'http://www.w3.org/2000/09/xmldsig#rsa-sha1' -or
       $signed.SignedInfo.CanonicalizationMethod -ne 'http://www.w3.org/TR/2001/REC-xml-c14n-20010315'){throw 'Unsupported algorithm'}
    $targets=[Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    foreach($reference in $signed.SignedInfo.References){
        if(!$reference.Uri.StartsWith('#') -or !$ids.Contains($reference.Uri.Substring(1)) -or !$targets.Add($reference.Uri)){throw 'Invalid local reference'}
        if($reference.DigestMethod -ne 'http://www.w3.org/2000/09/xmldsig#sha1'){throw 'Unsupported digest'}
        if($reference.Uri -eq '#comprobante'){
            if($reference.TransformChain.Count -ne 1 -or $reference.TransformChain[0].Algorithm -ne 'http://www.w3.org/2000/09/xmldsig#enveloped-signature'){throw 'Unsupported invoice transform'}
        } elseif($reference.TransformChain.Count -ne 0){throw 'Unsupported transform'}
    }
    if($targets.Count -ne 3 -or !$targets.Contains('#comprobante')){throw 'Missing references'}
    # true verifies signature/references only. Trust, revocation and representation remain separate.
    if(!$signed.CheckSignature($certificate,$true)){throw 'Invalid cryptographic signature'}
    Write-Output 'PASS: .NET verified the signature and all references against the pinned certificate. No network request; CA trust and taxpayer representation not asserted.'
} catch {
    throw 'Offline signature verification failed. XML, certificate details and secrets were not printed.'
} finally {
    if($certificate){$certificate.Dispose()}
}
