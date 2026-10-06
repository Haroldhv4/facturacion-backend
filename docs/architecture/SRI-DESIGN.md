# SRI — diseño propuesto, implementación pendiente

Consulta oficial: 2026-10-06. El [portal SRI](https://www.sri.gob.ec/facturacion-electronica)
publica ficha 2.34, julio 2026; distingue pruebas sin validez tributaria de producción.
También advierte que no debe imponerse un algoritmo universal de validación a todos los RUC.

[Ficha oficial 2.34](https://www.sri.gob.ec/o/sri-portlet-biblioteca-alfresco-internet/descargar/f8d9bb36-5632-4f96-b463-b9265b55338c/FICHA%20TE%CC%81CNICA%20COMPROBANTES%20ELECTRO%CC%81NICOS%20ESQUEMA%20OFFLINE%20Versio%CC%81n%202.34.pdf):
secciones 5–8 (clave, firma y servicios), anexos de XML/RIDE y anexo 26 sobre información
del proveedor de sistemas. Se debe revisar íntegramente cada sección aplicable antes
de implementar; la consulta inicial no constituye revisión tributaria completa.

## Decisiones de diseño propuestas (no funcionalidades existentes)

- Dominio electronicdocument separado de ventas; snapshot inmutable de importes/detalles.
- Puertos XmlGenerator, SchemaValidator, CertificateProvider, XmlSigner, SriGateway,
  ArtifactStore y RideRenderer, con adaptadores independientes.
- TaxPolicy versionada por fecha de vigencia, sin tarifas universales hardcodeadas.
- Numeración por empresa/ambiente/tipo/establecimiento/punto de emisión, bloqueo DB;
  restricciones únicas y clave de idempotencia por solicitud con hash de contenido.
- Outbox en la misma transacción que emisión. Worker con leases, backoff y consulta de
  autorización tras timeout ambiguo. No generar otra clave para reintentar el mismo documento.
- Persistir XML generado, firmado, respuestas de recepción/autorización, hashes, intentos,
  referencias de almacenamiento y versión de esquema; acceso siempre contextual.
- PKCS12 desde secret manager/volumen cifrado; contraseña por referencia de secreto,
  nunca DB en claro ni logs. Permisos de filesystem mínimos y password como char[] efímero.
- Parseo XML sin DTD/entidades externas; endpoints configurados por ambiente, sin URL del cliente.
- Estados internos propuestos: DRAFT, GENERATED, SIGNED, SENT, RECEIVED, AUTHORIZED,
  REJECTED, RETRY_PENDING; conservar historial y no confundirlos con respuestas oficiales.

## Pruebas y dependencias

Fixtures contra XSD oficial, firma con certificado sintético, WS simulado con timeouts,
replay idempotente y concurrencia de numeración antes de pruebas oficiales.
Faltan código, migraciones, XSD versionados, firma, SOAP, RIDE y todas esas pruebas.
Solo la validación oficial con emisor habilitado/certificado real depende del contribuyente.
No existen credenciales ni certificados reales en el repositorio ni se ha enviado al SRI.
