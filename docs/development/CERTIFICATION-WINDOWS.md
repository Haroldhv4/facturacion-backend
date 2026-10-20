# Certificación SRI controlada en Windows

Requisitos: Windows 11, PowerShell **7**, JDK 25, Git y Docker Desktop Linux.
Ejecutar desde la raíz del backend. No usar certificados del propietario en la suite.
Los scripts no habilitan producción. El worker queda apagado para controlar cada paso.

## Verificaciones sin secretos

```powershell
.\mvnw.cmd clean test verify
if ($LASTEXITCODE -ne 0) { throw 'Java suite failed' }
pwsh -File .\scripts\acceptance.ps1
pwsh -NoProfile -File .\scripts\acceptance-certification-environment.ps1
```

La suite incluye PostgreSQL 18.6, migraciones, aislamiento, stock/pagos concurrentes,
firma sintética, SOAP simulado, interrupción del procesamiento, autorización alterada
y backup/restauración dentro de Testcontainers. Ninguna llama al SRI oficial.
Surefire y JaCoCo producen sus informes bajo target. La aceptación usa otro proyecto
aleatorio y elimina exclusivamente ese proyecto; nunca la instalación de certificación.

## Instalación persistente separada

```powershell
pwsh -File .\scripts\certification-environment.ps1 -Action Start
pwsh -File .\scripts\certification-environment.ps1 -Action Status
```

Proyecto fijo `facturacion-certification-local`, API loopback 18081, PostgreSQL loopback
55441, base `certification`. No comparte volumen con desarrollo. Si esos puertos están
ocupados, resolver el conflicto sin detener instalaciones ajenas. El primer inicio pide
email y contraseña de administrador. Genera una clave AES de 32 bytes estable y guarda
secretos cifrados mediante DPAPI del usuario Windows en
`%LOCALAPPDATA%/Facturacion/Certification/secrets.clixml`, fuera del repositorio.
No imprime valores. Retira bootstrap después de health y confirmación del usuario
persistido; también recupera una interrupción entre ese commit y el registro local.
El [ensayo automatizado Windows](WINDOWS-LIFECYCLE-2026-10-19.md) verifica DPAPI,
persistencia y recuperación con datos sintéticos y un proyecto desechable distinto.

DPAPI protege frente a otros usuarios; no frente a un proceso malicioso del mismo usuario.
Docker recibe secretos en variables de proceso: administradores de Docker pueden verlas.
Este procedimiento es local de certificación, no un gestor de secretos de producción.
No ejecutar `docker inspect`, transcripciones de PowerShell ni logs HTTP de cuerpos
al compartir diagnósticos. Respaldar la clave maestra en un gestor seguro separado de DB:
copiar solamente el archivo DPAPI a otra cuenta/equipo no garantiza recuperarla.
Nunca borrar el almacén y regenerar la clave para resolver un problema de descifrado.

## Preparar una factura

Perfil declarado por el propietario el 2026-10-19 para la primera certificación:
**régimen general, no contribuyente especial y no agente de retención**. No se ha
verificado el registro del contribuyente desde este entorno. Contrastar estos datos
localmente antes de emitir; no incorporar RUC ni evidencias privadas al repositorio.
Esta declaración no es un valor predeterminado para las demás empresas del SaaS.
No añadir leyendas RIMPE, número de contribuyente especial ni resolución de agente
de retención a esta factura. Las tarifas aplicables y la obligación de llevar
contabilidad se configuran por separado; no se deducen del régimen general.

Usar OpenAPI `http://localhost:18081/swagger-ui/index.html` y los flujos ERP-FLOWS.
Configurar empresa, sucursal, catálogo y tarifas por vigencia, comprador, venta confirmada,
método de pago y configuración SRI **environment=1**. Emitir una sola intención con
requestId estable; conservar invoiceId. No crear otra factura para resolver un timeout.

La configuración SRI requiere `fiscalProfile=GENERAL_NON_SPECIAL_NON_WITHHOLDING`
y `fiscalValidFrom` con la fecha desde la que se haya comprobado el perfil del emisor;
`fiscalValidTo` es opcional. No atribuir vigencia histórica a partir de la declaración
actual. GET de la ruta de configuración permite verificar los datos guardados.
Ver [contrato y actualización del frontend](FISCAL-PROFILE-2026-10-19.md).

Antes de usar datos reales el propietario debe confirmar su habilitación en SRI, régimen,
establecimiento/punto, tarifas y RUC proveedor. El adaptador actual soporta factura doméstica
general con IVA explícito. No usar para RIMPE, ICE/IRBPNR, exportación, retenciones ni otras
operaciones especiales. No se infiere régimen a partir del RUC. Estas restricciones no
están sustituidas por la validación XSD, que solo comprueba estructura.

## Certificado legítimo y firma offline — intervención del propietario

No proporcionar certificado ni contraseña a Codex. Mantener el archivo fuera del repositorio.
Certificate y la modificación de configuración requieren `sri:configure` (administrador
de la empresa desde V20). Un SRI_OPERATOR mantiene la operación de facturas en su sucursal,
pero no puede reemplazar el certificado ni modificar el perfil fiscal.

```powershell
$company = 'UUID-DE-LA-EMPRESA'
$invoice = 'UUID-DE-LA-FACTURA'
pwsh -File .\scripts\sri-certification.ps1 -Action Certificate -CompanyId $company
pwsh -File .\scripts\sri-certification.ps1 -Action Sign -CompanyId $company -InvoiceId $invoice
```

Certificate pide ruta local y contraseña con `Read-Host -AsSecureString`; no se pasan
por argumentos ni historial. El backend valida la capacidad de firma, vigencia y cadena
suministrada, cifra el paquete con AES-GCM y AAD de empresa. Sign valida XSD y verifica
criptográficamente el resultado antes de persistirlo; no invoca el gateway ni inicia cola.
Una cadena criptográficamente consistente no demuestra confianza pública/revocación,
habilitación ni representación legal. La titularidad o representación autorizada debe ser
comprobada por el propietario con los datos del emisor y la entidad certificadora.

## Transmisión oficial opt-in

Solo el propietario debe ejecutar este paso después de aprobar la factura y sus datos:

```powershell
pwsh -File .\scripts\certification-environment.ps1 -Action Start -EnableCertificationNetwork
pwsh -File .\scripts\sri-certification.ps1 -Action Submit -CompanyId $company -InvoiceId $invoice
```

Submit muestra ambiente, tipo, RUC parcialmente oculto, establecimiento/punto/secuencia,
clave y total; exige escribir `EMITIR PRUEBAS` seguido de la clave exacta. No transmite si
no coincide. Primero se consulta autorización, también en la primera llamada: una caída
no puede generar otra firma ni otra clave. RECIBIDA **no** significa AUTORIZADO.

Tras la espera indicada por nextAttempt (60 segundos predeterminados):

```powershell
pwsh -File .\scripts\sri-certification.ps1 -Action Query -CompanyId $company -InvoiceId $invoice
```

Query jamás llama recepción ni genera otra factura. Si queda RETRY_PENDING, investigar
antes de ejecutar Submit de nuevo con confirmación; el mismo XML firmado se conserva.
No automatizar Submit en CI ni en tareas programadas.

Query muestra los últimos veinte intentos con fase, resultado y códigos numéricos SRI.
La consulta de historial `GET .../invoices/{id}/attempts` y metadatos
`GET .../invoices/{id}/processing` es local, sin conexión externa. Los mensajes SOAP
de texto libre no se vuelcan a consola porque pueden contener datos del contribuyente.
Consultar [contrato y límites del diagnóstico](SRI-DIAGNOSTICS-2026-10-19.md).

Solo después de AUTHORIZED:

```powershell
pwsh -File .\scripts\sri-certification.ps1 -Action Download -CompanyId $company -InvoiceId $invoice
```

Guarda GENERATED, SIGNED, AUTHORIZATION, RIDE HTML/PDF y hashes en una carpeta privada local
fuera del repositorio. El PDF se genera en servidor y requiere estado AUTHORIZED y permisos.
La aceptación debe comprobar número/fecha de autorización, ambiente PRUEBAS y coincidencia
del comprobante firmado. Respuesta alterada, incompleta o de otro ambiente no autoriza.
Las evidencias contienen datos personales: no adjuntarlas a chats ni subirlas a Git.

## Detener y recuperar

```powershell
pwsh -File .\scripts\certification-environment.ps1 -Action Stop
```

No elimina contenedores ni volúmenes. Reiniciar sin `-EnableCertificationNetwork` desactiva
la red. V17 mantiene XML y secuencias; trabajos históricos sin iniciador explícito requieren
una nueva llamada process del operador. No se inventa el iniciador con el creador de factura.

Backup manual: seguir DEPLOYMENT con el proyecto/base de certificación. Restaurar únicamente
en una instalación nueva; conservar también la clave maestra. La prueba automatizada usa
datos sintéticos y no constituye un respaldo ni una restauración de esta instalación.

## Estado de validación

Sintaxis PowerShell comprobada; la carga del certificado legítimo, titularidad, conexión,
recepción y autorización oficiales **no se han ejecutado**. Son acciones locales del
propietario. Tampoco se declara validación del régimen ni preparación productiva del ERP.

## Verificación criptográfica independiente antes de transmitir

Certificate conserva únicamente la huella pública SHA256 en PublicPins dentro de
la carpeta local de certificación. La importación local utiliza EphemeralKeySet;
no se escribe la clave privada en el almacén de Windows. Sign y Submit descargan el
XML firmado a una carpeta privada de evidencia y lo verifican con .NET SignedXml
contra esa huella antes de continuar. Submit sigue exigiendo confirmación explícita.
No se infiere confianza en la CA, revocación ni representación del contribuyente.
Conservar la huella anterior si se rota el certificado: una factura ya firmada no se
vuelve a firmar con el certificado nuevo.

Prueba reproducible sin secretos reales (requiere Java 25, keytool y PowerShell 7):

```powershell
.\mvnw.cmd clean test verify
pwsh -NoProfile -File .\scripts\test-signature-offline.ps1
```

Genera un PKCS12 sintético, firma con Java y verifica mediante .NET; exige rechazo de
XML alterado, IDs duplicados y certificado distinto. Elimina solamente ese PKCS12
sintético. Conserva evidencia pública de pruebas en target/signature-crosscheck-*.
Para un XML propio, después de conocer la huella pública correcta:

```powershell
pwsh -File .\scripts\verify-sri-signature.ps1 -XmlPath C:\ruta-privada\SIGNED.xml -ExpectedCertificateSha256 HUELLA_SHA256_SIN_DOS_PUNTOS
```

No introducir contraseña en ese comando: solo necesita el certificado público incluido
en XML y la huella previamente fijada desde el PKCS12. Los XML antiguos con KeyInfo que
contenga retornos de carro pueden verse afectados por la incompatibilidad conocida de
.NET; no modificar XML firmado para hacer pasar una prueba. Investigar con el verificador
Java y el procedimiento oficial, conservando siempre los bytes originales.
