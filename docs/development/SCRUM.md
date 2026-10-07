# Scrum — estado vigente

Actualizado: 2026-10-07. Historial anterior conservado en
[SCRUM-HISTORY-2026-10-06.md](SCRUM-HISTORY-2026-10-06.md); sus estados pendientes
históricos no sustituyen esta tabla. Desarrollo directamente en main, V1–V7 intactas.

## Product Backlog y objetivos de sprint

| Sprint | Entrega / criterios de aceptación | Estado y evidencia |
|---|---|---|
| Correctivo | Identificadores JPA válidos, sesiones revocables, BCrypt, RBAC empresarial, aislamiento | Implementado; regresión conservada |
| Organización/clientes | Empresas/sucursales/usuarios, clientes, permisos, auditoría | Completado localmente; suite final 101/101 |
| Productos | Categorías, unidades, producto/servicio, impuestos por vigencia, precio/historial, versión | Completado; suite 39/39 |
| Inventario | Almacenes, stock, ajustes, transferencias y kardex; concurrencia y rollback | Completado; suite integrada 53/53 |
| Compras | Proveedores, órdenes, recepción parcial, costo promedio; no sobre-recepción | Completado; suite integrada 53/53 |
| Comercial | Cotización -> pedido -> venta; snapshots, estados, stock e idempotencia | Completado; suite integrada 53/53 |
| Pagos | Parciales/totales, saldo, reversos; no sobrepago concurrente | Completado; suite 57/57 |
| SRI | Clave, secuencia, XML/XSD oficial, XAdES PKCS12, cifrado, SOAP, estados, retry, RIDE | Implementado y probado localmente; suite integrada 78/78; aceptación oficial externa pendiente |
| Reportes | Ventas, compras, clientes/proveedores, productos, impuestos y stock; contexto empresarial/sucursal | Completado; suite integrada 78/78 |
| Hardening | Roles limitados, revocación, organización, seguridad por recurso y regresión | Completado; suite final 101/101 |
| Aceptación | PostgreSQL vacío, suite final, Docker/HTTP, OpenAPI, documentación y Git | Completado localmente; V1–V16, upgrade V7, Docker/HTTP PASS y OpenAPI exportado |

Cada cifra registra una ejecución de la suite completa en ese incremento, no la suma de
casos independientes. Ninguna prueba omitida en las ejecuciones aprobadas. Antes de cerrar
cada incremento: `mvn clean test verify`, migraciones y pruebas específicas correctas.

## Sprint Backlog de cierre

- [x] Roles operativos sin branch:all ni user:manage implícitos.
- [x] Sesiones propias y cambio de contraseña con revocación total.
- [x] Bloqueo de identidad para serializar login/cambio de contraseña.
- [x] Empresa y sucursal con versión optimista, inactivación y reactivación autorizada.
- [x] Invitaciones aceptadas por identidad destinataria, sin conceder roles automáticamente.
- [x] Regresión: invitación consumida no restaura membresía retirada.
- [x] Direcciones múltiples con contexto y actualización optimista.
- [x] Permisos negativos HTTP en todos los módulos nuevos.
- [x] Revisión final de auditoría y contratos SOAP.
- [x] Suite y cobertura final, Docker/HTTP sobre última revisión.
- [x] Documentación e informe final sincronizados; commits preservados y push ordinario verificado al entregar.

## Reorganización y decisiones

Compras/comercial se implementaron juntos sobre documentos y snapshots compartidos;
comparten transacción con inventario. Pagos depende de esos documentos. Reportes se
completó junto a SRI porque sus consultas no dependen del transporte externo.
El cierre organizativo se incorpora a hardening para resolver deuda de los sprints iniciales.
ADR-007 y ADR-008 documentan persistencia operativa, firma, reintentos y límites tributarios.

## Dependencias externas

Certificado válido y datos reales del emisor/proveedor; habilitación y aceptación oficial
SRI; infraestructura productiva, TLS, secretos y políticas de respaldo. No se operó producción,
no se enviaron comprobantes reales y no se incorporaron secretos al repositorio.

