#requires -Version 7.0
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
if(!(Test-Path (Join-Path $root 'target/classes'))){throw 'Run ./mvnw.cmd clean test verify first.'}
$folder=Join-Path $root ('target/signature-crosscheck-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $folder | Out-Null
$pkcs12=Join-Path $folder 'synthetic.p12'
try {
    # Public, fixed password is ONLY for this newly generated synthetic test key.
    & keytool -genkeypair -alias synthetic -keyalg RSA -keysize 2048 -validity 2 -dname 'CN=Synthetic Crosscheck Only,O=Test,C=EC' -storetype PKCS12 -keystore $pkcs12 -storepass synthetic-test-only *> (Join-Path $folder 'keytool.log')
    if($LASTEXITCODE -ne 0){throw 'Synthetic key generation failed'}
    @'
import ec.com.prograwebs.facturacion.sri.infrastructure.Pkcs12Signer;
import java.nio.file.*;
import java.security.*;
class Generate {
 public static void main(String[] args)throws Exception{
  var folder=Path.of(args[0]);
  var bytes=Files.readAllBytes(folder.resolve("synthetic.p12"));
  var password="synthetic-test-only".toCharArray();
  var signed=new Pkcs12Signer().sign("<factura id=\"comprobante\"><value>original</value></factura>",bytes,password);
  Files.writeString(folder.resolve("signed.xml"),signed);
  Files.writeString(folder.resolve("tampered.xml"),signed.replace("original","altered"));
  Files.writeString(folder.resolve("duplicate.xml"),signed.replace("<value>","<value id=\"comprobante\">"));
  var store=KeyStore.getInstance("PKCS12");store.load(new java.io.ByteArrayInputStream(bytes),password);
  Files.writeString(folder.resolve("fingerprint.txt"),java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(store.getCertificate("synthetic").getEncoded())));
 }
}
'@ | Set-Content (Join-Path $folder 'Generate.java') -Encoding utf8NoBOM
    & java --class-path (Join-Path $root 'target/classes') (Join-Path $folder 'Generate.java') $folder *> (Join-Path $folder 'java.log')
    if($LASTEXITCODE -ne 0){throw 'Synthetic Java signing failed'}
    $fingerprint=Get-Content (Join-Path $folder 'fingerprint.txt')
    $verifier=Join-Path $PSScriptRoot 'verify-sri-signature.ps1'
    foreach($case in @('signed','tampered','duplicate','wrong-certificate')){
        $xml=if($case -eq 'wrong-certificate'){'signed'}else{$case}
        $pin=if($case -eq 'wrong-certificate'){'0'*64}else{$fingerprint}
        & pwsh -NoProfile -File $verifier -XmlPath (Join-Path $folder "$xml.xml") -ExpectedCertificateSha256 $pin *> (Join-Path $folder "$case.log")
        if(($case -eq 'signed' -and $LASTEXITCODE -ne 0) -or ($case -ne 'signed' -and $LASTEXITCODE -eq 0)){throw "Independent signature case failed: $case"}
    }
    @{cases=4;failures=0;engine='.NET SignedXml';signer='Java XMLDSig';officialSri=$false} | ConvertTo-Json | Set-Content (Join-Path $folder 'result.json') -Encoding utf8
    Write-Output "PASS INDEPENDENT SIGNATURE: 4 cases; synthetic certificate; no SRI network. Evidence: $folder"
} finally {
    # Delete only the exact synthetic key created by this invocation; preserve public evidence.
    if(Test-Path -LiteralPath $pkcs12){Remove-Item -LiteralPath $pkcs12}
}
