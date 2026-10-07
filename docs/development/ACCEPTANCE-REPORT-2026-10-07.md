# Informe de aceptación — 2026-10-07

Este informe sustituye el estado parcial del 2026-10-06. El backend dispone de un flujo
ERP operativo integrado y validado localmente. La validación oficial SRI y el despliegue
productivo requieren las dependencias externas indicadas; no se afirma homologación.

## Resultado verificable

| Verificación | Resultado |
|---|---|
| `mvn clean test verify` mediante wrapper | BUILD SUCCESS; 2 min 06 s |
| Suite automatizada | **101 pruebas; 0 fallos; 0 errores; 0 omitidas** |
| JaCoCo líneas | **83,25 %**, 969 cubiertas / 1.164; anterior 78,08 % |
| JaCoCo ramas | 63,62 %, 390 cubiertas / 613 |
| PostgreSQL vacío | V1–V16 aplicadas con Testcontainers PostgreSQL 18.6; Hibernate validate |
| Actualización con datos | V7 -> V16; empresa existente preservada; Flyway validate correcto |
| Docker Compose / HTTP | **PASS ERP, PASS HARDENING, PASS Compose**; proyecto desechable eliminado |
| OpenAPI | 62 rutas exportadas en `docs/api/openapi.json`; `/v3/api-docs` y Swagger activos |
| Historial | V1–V7 intactas; nuevos commits pequeños en main; sin force-push ni reescritura |

Evidencia local: `target-final-suite-retry.log`, `target-final-http.log`,
`target/surefire-reports`, `target/site/jacoco/index.html`. Los logs y binarios son artefactos
ignorados, no se suben como código fuente. Las cifras se obtuvieron del XML de Surefire/JaCoCo,
no del número de métodos escritos. Código de cierre funcional: commit `325fcc7` más documentos
y scripts de aceptación de cierre (`99a3d1b`).

Hubo un fallo nativo aislado de la JVM Windows durante una ejecución previa. Se conservó
el diagnóstico y se repitió toda la suite con el mismo stack, sin omitir pruebas; el resultado
anterior corresponde a la ejecución completa exitosa. Ver TECHNICAL-DEBT.

## Sprints y funcionalidades terminadas

| Sprint / módulo | Funcionalidad entregada |
|---|---|
| Organización y seguridad | Empresas/sucursales, estados y versión optimista; usuarios, membresías, invitaciones aceptadas por destinatario; BCrypt, sesiones opacas access/refresh revocables, rotación/replay, límites de login, CORS, roles contextuales y permisos granulares |
| Clientes | Identificación configurable, persona natural/jurídica, razón/nombre comercial, contacto, estado, filtros/paginación, edición optimista y múltiples direcciones |
| Productos | Productos y servicios, categorías, unidades, SKU por empresa, precio/historial, impuestos configurables por vigencia sin solapamiento y control optimista |
| Inventario | Almacenes por sucursal, stock/costo promedio, entradas/salidas, ajustes con motivo, transferencias atómicas, kardex, idempotencia y bloqueo concurrente |
| Compras | Proveedores, orden de compra, confirmación, recepciones parciales/totales, costos y actualización transaccional de stock |
| Comercial | Cotizaciones, pedidos y ventas, líneas, descuentos, impuestos, snapshots, estados y conversiones; salida de stock al confirmar venta |
| Pagos | Métodos configurables, pagos parciales/totales de venta o compra recibida, saldo, referencias, reversos e idempotencia; no sobrepago concurrente |
| SRI | Factura doméstica 2.1.0, secuencia y clave, validación XSD oficial, XAdES-BES PKCS12, cifrado de certificados, SOAP de pruebas/producción, recepción/autorización, persistencia, reintentos durables y RIDE imprimible |
| Reportes | Ventas/compras, productos, clientes/proveedores, impuestos y stock; filtros temporales y contexto de sucursal |
| Auditoría / hardening | Actor/empresa/sucursal, cambios relevantes, eventos de stock/pago/SRI, rol AUDITOR filtrado por sucursal, pruebas negativas por recurso, revocaciones y preservación de migraciones |
| Aceptación | Instalación desechable, actualización desde V7, suite, Docker/HTTP real, OpenAPI exportado, procedimiento manual y documentación sincronizada |

Los sprints de desarrollo y aceptación local quedan cerrados con este alcance. La aceptación
tributaria externa permanece abierta. No se solicita que el usuario haga la aceptación manual
para sustituir las verificaciones automatizadas realizadas.

## Migraciones

| Versión | Contenido |
|---|---|
| V1 | Esquema inicial app |
| V2 | Empresas y sucursales |
| V3 | Usuarios, roles, permisos y asociaciones originales |
| V4 | Roles por empresa, sesiones, refresh y auditoría |
| V5 | Integridad de membresía de sucursales |
| V6 | Límite persistente de intentos de login |
| V7 | Clientes |
| V8 | Catálogo, precios, impuestos, permisos operativos y detalle de auditoría |
| V9 | Almacenes, stock, movimientos e idempotencia |
| V10 | Proveedores, compras/documentos comerciales y recepciones |
| V11 | Métodos de pago y pagos |
| V12 | Configuración/certificados SRI cifrados, secuencias, documentos e intentos |
| V13 | Plantillas de roles operativos |
| V14 | Versiones/estados organizativos e invitaciones |
| V15 | Direcciones de clientes |
| V16 | Rol de auditor e índice de eventos por sucursal |

Se verificó ausencia de cambios en V1–V7 contra `c397502`. No se utilizó ddl-auto=update
ni se modificó una migración aplicada para cambiar su significado.

## Seguridad, aislamiento y concurrencia

- Autenticación para SPA mediante bearer opaco: access de 10 minutos, refresh rotativo de
  hasta 7 días. Persistencia solo de hashes; revocación y cambio de contraseña probados.
- Cada operación valida membresía/permiso; las operaciones con sucursal validan asignación
  o branch:all. Conocer el UUID no autoriza acceso. Roles son plantillas globales con
  asignaciones por empresa, documentadas en ADR-006/007.
- Tests de empresa ajena y de usuario administrador de **ambas** empresas impiden cambiar
  el companyId para leer producto, proveedor, documento, stock, pago o reporte ajeno.
  La aceptación HTTP extiende el recorrido también a documentos SRI.
- HTTP negativo para catálogo, compras, comercial, inventario, pagos, reportes y SRI demuestra
  que una membresía sin permisos no basta. Auditor sin asignación a una sucursal no ve sus eventos.
- Pruebas concurrentes de salida de stock, recepción de compras, pagos y emisión SRI para una
  venta. Se verifica rollback, no sobre-recepción/sobrepago y ausencia de duplicados por replay.
- FK compuestas y restricciones de base refuerzan el contexto. Transacciones/bloqueos, SQL
  parametrizado, listas permitidas de columnas, DTO y validación evitan asignación masiva.
- XML sin DTD/entidades externas; firma sintética verificable y alteración detectada. AES-GCM
  vincula el certificado cifrado a la empresa; intentos de descifrar bajo otro tenant fallan.
- Certificados y passwords no se devuelven ni se incluyen en auditoría. Logs de restricciones
  Hibernate con datos personales se suprimen; API devuelve errores de conflicto saneados.

## SRI: estado exacto

Implementación local funcional de factura doméstica con IVA explícito. Fuentes oficiales:
[portal SRI](https://www.sri.gob.ec/facturacion-electronica), ficha 2.34 de julio 2026,
XSD factura 2.1.0 y esquema XMLDSig W3C; procedencia/SHA256 en recursos y ADR-008.

El flujo es venta confirmada -> secuencia/clave -> XML/XSD -> firma -> recepción -> espera ->
autorización -> artefactos/RIDE. Tras timeout se consulta autorización antes de reenviar el
mismo XML. La cola usa next_attempt y SKIP LOCKED, con worker opcional. La red y producción
están desactivadas por defecto. El RIDE se sirve únicamente para documentos autorizados.

Las pruebas verifican componentes criptográficos con PKCS12 efímero, payload/URLs SOAP con
transporte simulado, workflow/idempotencia con gateway simulado y persistencia PostgreSQL.
**No se envió ningún comprobante real ni se usó un certificado de contribuyente.**

Requiere externamente: certificado legítimo, emisor habilitado, datos tributarios y RUC del
proveedor; prueba oficial de recepción/autorización y revisión del RIDE con el contribuyente.
El alcance no incluye ICE/IRBPNR, exportación, RIMPE, notas de crédito u otros comprobantes.
El generador rechaza impuestos no soportados; no inventa su cálculo ni homologación.

## Contratos principales

Base `/api/v1`. Contrato íntegro: [openapi.json](../api/openapi.json).
Flujos y campos: [ERP-FLOWS](../api/ERP-FLOWS.md), [SECURITY-FLOWS](../api/SECURITY-FLOWS.md).

- `/auth/login|refresh|logout`; `/me/companies|sessions|invitations`, `/me/password`.
- `/companies`, `/{companyId}/settings`, `/{companyId}/branches`.
- `/companies/{company}/members|roles|invitations|audit`.
- `/companies/{company}/customers`, `.../{customer}/addresses`.
- `/companies/{company}/catalog/lookups|tax-rates|products`.
- `/companies/{company}/inventory/warehouses|transfers` y stock/kardex/adjustments.
- `/companies/{company}/suppliers` y `/documents`, con confirm/receipts/convert/cancel.
- `/companies/{company}/payments/methods`, `/payments/documents/{document}`, `/{id}/void`.
- `/companies/{company}/reports/totals|products|parties|taxes|inventory`.
- `/companies/{company}/sri/branches/{branch}/configuration`, `/sri/certificate`,
  `/sri/invoices`, `/{id}/process|ride`, `/{id}/artifacts/{type}`.

## Git y commits relevantes

Se conservaron los seis commits previos sin push y se continuó en main. Se consultó origin/main;
no había divergencia remota. Publicación ordinaria, sin force-push. La entrega final verifica
árbol limpio y diferencia 0/0 con origin/main mediante `git status` y `git rev-list`.

- `ff878d6`: catálogo e impuestos por vigencia.
- `003afb5`: inventario y concurrencia.
- `5736965`: compras/comercial.
- `84bfee0`: pagos y reversos.
- `87f2fb7`: SRI offline, firma y cifrado.
- `1ebb91b`: reportes y aislamiento.
- `e3c6900`: roles operativos y sesiones.
- `67a3630`: organización e invitaciones.
- `9b60ab5`: direcciones y permisos por módulo.
- `325fcc7`: auditoría por sucursal, SOAP y actualización de migraciones.

## Cómo ejecutar y aceptar

Instalación exacta y variables: [README](../../README.md), plantilla `.env.example`.
Procedimiento completo, con 22 pasos de revisión y validación oficial separada:
[ACCEPTANCE.md](ACCEPTANCE.md). Despliegue: [DEPLOYMENT.md](DEPLOYMENT.md).

```powershell
.\mvnw.cmd clean test verify
.\scripts\acceptance.ps1
```

Ambos deben terminar correctamente. Para instalación persistente seguir README/ACCEPTANCE,
retirar bootstrap después del primer inicio y conservar el volumen de PostgreSQL.
No reemplazar credenciales de un volumen existente esperando que cambien su password.

## Riesgos y deuda real

[TECHNICAL-DEBT.md](TECHNICAL-DEBT.md) detalla límites tributarios, devoluciones/compensaciones,
reportes no contables, RIDE HTML, MFA/recuperación por correo, límites distribuidos, retención,
respaldo/rotación de secretos, carga real y el incidente JVM. No se ocultó una prueba fallida ni
se usó una omisión para obtener el build final. La puesta en producción exige resolver los
controles operativos y completar las pruebas oficiales aplicables.
