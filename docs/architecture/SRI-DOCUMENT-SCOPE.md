# Tipos de comprobante y extensiones pendientes

Referencia: ficha oficial SRI offline 2.34, tabla 3 y anexos específicos, enlazada desde
https://www.sri.gob.ec/facturacion-electronica (verificación del 18 de octubre de 2026).
Esta matriz es inventario de dependencias; no marca como operativo un generador inexistente.

| Tipo / código | Estado real | Datos y dependencias antes de implementar |
|---|---|---|
| Factura / 01 | Generador doméstico 2.1.0, XSD y firma sintética; certificación oficial pendiente | Perfil fiscal del emisor, tarifas vigentes y correspondencia del firmante; casos especiales separados |
| Liquidación de compra / 03 | Ausente | Causal y sujeto aplicables, compra/proveedor, esquema propio y reglas oficiales de identificación |
| Nota de crédito / 04 | Ausente | Comprobante modificado, motivo, valores a compensar, vínculo comercial y límites acumulados concurrentes; XSD propio |
| Nota de débito / 05 | Ausente | Comprobante modificado, motivos/cargos e impuestos; cuentas por cobrar y XSD propio |
| Guía de remisión / 06 | Ausente | Transportista, vehículo, destinatarios, origen/destino, fechas y motivos; integración logística y XSD propio |
| Retención / 07 | Ausente | Calidad del agente, documento sustento, período fiscal, códigos y porcentajes aplicables por vigencia; esquema ATS correspondiente |

Reutilizar transporte, cifrado y verificación criptográfica; no reutilizar el XML de factura
cambiando únicamente codDoc. La numeración futura deberá incluir tipo documental: las
secuencias actuales son exclusivamente de factura. Añadir modelo/migración posterior antes
de admitir otro tipo. La clave también debe generarse con el tipo real, no con invoice().

Una devolución física no anula una factura autorizada ni implica una devolución de efectivo.
Las compensaciones comerciales deben tener documentos auditables propios, cantidades y
valores acumulados limitados al origen, movimientos opuestos y reglas de saldo/reembolso.
La anulación tributaria y la nota de crédito requieren el procedimiento oficial aplicable.
Hasta implementar esas reglas, se conserva el rechazo de cancelaciones confirmadas; no se
ofrece editar/eliminar el documento ni ajustar directamente su historia para simular devolución.

Contabilidad general, conciliación bancaria, cierres fiscales y logística completa son
ampliaciones identificadas; los reportes existentes no se presentan como esas capacidades.
