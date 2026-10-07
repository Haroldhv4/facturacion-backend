# Catálogo e inventario

Catálogo: `/api/v1/companies/{company}/catalog`.
POST/GET `lookups/{categories|units}`, PUT `lookups/{kind}/{id}`; POST/GET `tax-rates`;
POST/GET `products`, GET/PUT `products/{id}`, GET `products/{id}/prices`.
Ver esquemas y validaciones exactas en OpenAPI. Listados aceptan page/size (máximo 100).
Impuestos inmutables por intervalo de vigencia y código; no se precargan tarifas.
Productos: PRODUCT o SERVICE, categoría/unidad de empresa, SKU único, precio decimal USD,
impuestos de empresa, estado activo y versión optimista. Historia de precios preservada.

Inventario: `/api/v1/companies/{company}/inventory`.
POST `warehouses`; GET `warehouses?branchId=...`; GET `warehouses/{id}/stock`;
GET `warehouses/{id}/kardex/{product}`; POST `warehouses/{id}/adjustments`;
POST `transfers`. requestId UUID es obligatorio para movimientos y transferencias.
Repetir el mismo requestId/payload devuelve el resultado persistido; cambiarlo da 409.
Los ajustes usan delta firmado, costo no negativo y motivo obligatorio. Servicios no tienen stock.

Permisos catalog:read/write e inventory:read/write. Operaciones por sucursal requieren
asignación user_branches o permiso explícito branch:all. Transferencia exige ambas sucursales.
Bloqueos de saldos, orden de bloqueo por UUID en transferencias, saldo no negativo y kardex
por secuencia técnica. Costeo promedio ponderado de entradas; salidas usan costo promedio.
Documentos de compra/venta que impacten stock requieren además inventory:write.
No se modifica historial de movimientos: correcciones mediante nuevos ajustes auditados.
