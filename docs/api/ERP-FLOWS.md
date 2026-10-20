# Contratos operativos y flujos React

Base empresarial: `/api/v1/companies/{company}`. Bearer token obligatorio; UUID no
autoriza acceso. Recursos operativos requieren permiso y sucursal asignada, salvo
`branch:all`. DTO/validaciones completos en `/v3/api-docs`.

## Catálogo e inventario

La configuración SRI requiere perfil fiscal y vigencia explícitos desde V19. Los
clientes que enviaban únicamente ambiente/punto/direcciones deben añadir los campos
descritos en [perfil fiscal](../development/FISCAL-PROFILE-2026-10-19.md). No asignar
valores predeterminados sin declaración del responsable de la empresa.
Desde V20, editar configuración y reemplazar certificado requiere `sri:configure`;
`sri:write` conserva las operaciones de facturas. Consultar permisos en el contexto
autenticado, no deducirlos de conocer un UUID ni de administrar otra empresa.

Ver [CATALOG-INVENTORY.md](CATALOG-INVENTORY.md). Configurar categorías, unidades,
impuestos por vigencia y productos antes de documentos. No hay tarifas tributarias
universales sembradas. Precio e impuestos se congelan en cada documento.

## Compras y comercial

- `/suppliers`: POST, GET paginado; `/{id}` GET/PUT con versión optimista.
- `/documents`: POST con requestId, warehouseId, kind PURCHASE/QUOTE/ORDER/SALE,
  partyId, documentDate, lines(productId, quantity, unitPrice, discount).
- GET `/documents?branchId=...&kind=...&page=0&size=20`; GET `/{id}`.
- POST `/{id}/confirm`, `/{id}/cancel`: `{requestId}`.
- POST `/{id}/convert`: `{requestId,targetKind}`. QUOTE -> ORDER/SALE; ORDER -> SALE.
- POST `/{id}/receipts`: `{requestId,lines:[{lineId,quantity}]}`.

Flujo: borrador -> confirmar -> operar. Venta confirmada descuenta stock; compra
confirmada permite recepción parcial y actualiza costo promedio. Las conversiones
crean borrador y consumen el documento origen una sola vez. Cantidades duplicadas,
recepción excesiva y stock insuficiente producen 409 y rollback completo.
Cancelar venta confirmada o compra recibida requiere un documento compensatorio;
no se permite cambiar stock o deuda borrando historia.

## Pagos

- POST/GET `/payments/methods`, código SRI configurable.
- POST `/payments/documents/{document}` con requestId, methodId, amount, reference.
- GET misma ruta para historial paginado.
- POST `/payments/{id}/void` con requestId y reason.

Pago parcial/total de venta confirmada o compra totalmente recibida. La respuesta
del documento contiene paid y balance. Bloqueo de documento evita sobrepago concurrente;
reverso auditado resta el pago una vez. No modificar el importe de un pago histórico.

## SRI

- PUT `/sri/branches/{branch}/configuration`: environment (1 pruebas, 2 producción),
  emissionPoint, matrixAddress, branchAddress, accountingRequired, providerRuc.
- PUT `/sri/certificate` multipart: file (PKCS12), password. HTTPS obligatorio fuera de loopback.
- GET `/sri/certificate/status`: `{configured:boolean}`, sin material secreto y `Cache-Control: no-store`; requiere `sri:configure`. Tras cargarlo por empresa, el backend lo reutiliza cifrado para nuevas firmas, sin pedir la contraseña por factura. Sustituirlo requiere confirmación en cliente y autorización administrativa.
- POST `/sri/invoices`: requestId, saleId, environment, paymentMethodId.
- GET `/sri/invoices?branchId=...`; GET `/sri/invoices/{id}`.
- POST `/sri/invoices/{id}/process`: firma/inicia transmisión o consulta pendiente.
- POST `/sri/invoices/{id}/sign`: firma local y validación, sin red ni inicio de cola.
- POST `/sri/invoices/{id}/authorization-query`: consulta por la misma clave, nunca recepción.
- GET `/sri/invoices/{id}/artifacts/GENERATED|SIGNED|AUTHORIZATION`.
- GET `/sri/invoices/{id}/ride`: HTML imprimible solo tras autorización.

React debe mostrar claramente ambiente y estado; GENERATED/SIGNED/RECEIVED no
equivalen a autorizado. Consultar estado sin generar otra factura al perder conexión.
No guardar certificado, password o refresh tokens en logs. Descargar artefactos con
Authorization y abrir como blob; no colocar el token en la URL.

La entrega de certificación bloquea transporte a producción incluso con el flag true.
Process confirma firma e intención antes de la red y consulta autorización antes de recepción.
Una autorización exige número, fecha, ambiente y comprobante coherentes con el XML firmado.
V17 persiste iniciador y metadatos; jobs históricos requieren reactivación explícita.
Los esquemas OpenAPI CustomerAddressRequest, SupplierRequest e InvitationRequest sustituyen
la colisión Request; sus campos JSON HTTP no cambian.

## Reportes

GET `/reports/totals|products|parties|taxes` con branchId, kind SALE/PURCHASE,
from/to (ISO fecha, máximo 366 días), page/size para listas. `parties` corresponde a
clientes para SALE y proveedores para PURCHASE. Solo documentos confirmados/recibidos;
compras agregan valor ordenado confirmado, no gasto contable reconocido.
GET `/reports/inventory?branchId=...` muestra stock/costo actual, no histórico al corte.
No constituye una declaración tributaria ni contabilidad general.

## Reintentos y errores

Generar UUID requestId una sola vez por acción y conservarlo durante reintentos.
Reutilizarlo con contenido distinto produce 409. Nueva intención requiere nueva clave.
Validación 400, sin autenticación 401, permiso/sucursal insuficiente 403,
recurso fuera del contexto 404, conflicto de estado/version/saldo 409.
Listas con page >=0 y size 1..100; orden estable documentado en cada endpoint.

## Direcciones y auditoría

POST/GET `/customers/{customer}/addresses` y PUT en `/{id}` gestionan direcciones
adicionales con versión optimista. La dirección fiscal principal del cliente permanece
en su ficha; una dirección adicional no sustituye automáticamente el snapshot fiscal.
GET `/audit` requiere audit:read y devuelve eventos paginados con actor, fecha, operación,
entidad, sucursal y detalles. Sin branch:all solo muestra sucursales asignadas y eventos
del ámbito de empresa. Consultar SECURITY-FLOWS para roles, sesiones e invitaciones.

## RIDE PDF de certificación

`GET /api/v1/companies/{company}/sri/invoices/{id}/ride.pdf` devuelve application/pdf
como adjunto y Cache-Control: no-store. Conserva permisos sri:read, pertenencia y
restricción de sucursal; UUID solo no autoriza. Requiere AUTHORIZED (409 antes),
y rechaza ambiente distinto de pruebas. El endpoint HTML existente se conserva.

PDFBox 3.0.8 genera páginas sin navegador, JavaScript ni descargas externas, con fuente
Liberation Sans incluida y embebida. Fuente de versión: https://pdfbox.apache.org/3.0/getting-started.html
Se conservan valores del XML y autorización; cada página indica pruebas y número de factura.
La clave permanece textual. Ficha SRI 2.34, numerales 9.19–9.21: código de barras opcional.
No se presenta la revisión visual sintética como aprobación tributaria oficial.
# Diagnósticos SRI sin retransmisión

`GET /api/v1/companies/{company}/sri/invoices/{id}/processing` consulta actor/fecha
de inicio y número/fecha de autorización. `GET .../attempts?page=0&size=20` devuelve
intentos en orden descendente con fase, resultado, fecha y códigos oficiales presentes.
Requieren `sri:read` y acceso a la sucursal; no cambian estado ni invocan servicios SRI.
No contienen cuerpos SOAP ni mensajes libres potencialmente privados. `responseReadable`
es false si no hubo XML o era inválido. Los detalles están en
[diagnósticos](../development/SRI-DIAGNOSTICS-2026-10-19.md).
