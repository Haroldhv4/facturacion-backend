# SRI — arquitectura implementada

La arquitectura vigente y sus fuentes oficiales se encuentran en
[ADR-008](../decisions/ADR-008-sri-offline.md), y los contratos en
[ERP-FLOWS](../api/ERP-FLOWS.md).

Implementación: factura doméstica 2.1.0 desde venta confirmada, numeración transaccional,
clave de acceso, XSD oficial, PKCS12/XAdES-BES, cifrado AES-GCM por empresa, SOAP separado
por ambiente, persistencia de XML e intentos, consulta de autorización, reintentos durables
y RIDE HTML imprimible. Los tests criptográficos usan certificados sintéticos efímeros.

Solo una respuesta autorizada con la clave correcta habilita RIDE. RECIBIDA no equivale a
AUTORIZADO. Errores permanentes de recepción rechazan; códigos 43/70 requieren consultar
la autorización; código 50 permite reintento. No generar una segunda clave para reintentar.

No se afirma homologación oficial. ICE, IRBPNR, exportación, regímenes especiales y otros
tipos de comprobante son extensiones separadas; este generador los rechaza. El módulo
no sustituye la validación tributaria del emisor ni la habilitación del SRI.
