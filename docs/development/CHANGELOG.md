# Cambios de la continuación ERP — 2026-10-07

Base preservada: c397502 y sus cinco commits previos. Rama main, sin reescritura.

- ff878d6: catálogo, servicios, tarifas por vigencia y precios históricos; V8.
- 003afb5: inventario, stock/costo, ledger, transferencias/idempotencia; V9.
- 5736965: proveedores y documentos comerciales/recepciones; V10.
- 84bfee0: pagos, saldos y reversos; V11.
- 87f2fb7: SRI doméstico, esquema oficial, firma, cifrado, SOAP y reintentos; V12.
- 1ebb91b: reportes y pruebas de aislamiento operativo.
- e3c6900: plantillas operativas, sesiones y cambio de contraseña; V13.
- 67a3630: estados/versiones organizativas e invitaciones con consentimiento; V14.
- 9b60ab5: direcciones múltiples y pruebas HTTP de RBAC; V15.
- 325fcc7: auditor por sucursal, detalle de cambios, contrato SOAP y upgrade V7 -> V16; V16.
- Cierre: procedimiento Docker/HTTP ampliado, OpenAPI exportado, Scrum, arquitectura,
  deuda real e informe de aceptación actualizado.

Evidencia final: 101 pruebas, cero fallos/errores/omitidas; 83,25 % líneas; Compose/HTTP PASS.
No se utilizaron certificados reales, no hubo envíos al SRI y no se operó producción.
