# Diagnóstico de procesamiento SRI

Sprint D/E. Objetivo: investigar rechazos y esperas desde la API sin acceso directo
a PostgreSQL ni exposición automática de XML privados.

## Historia y criterios

Como operador autorizado puedo consultar quién inició el procesamiento, cuándo,
el número/fecha de autorización y los intentos de mi factura. Un usuario de otra
empresa o sin autorización de sucursal no puede consultar esos datos conociendo UUID.
La consulta no transmite, no firma, no cambia estados y no reintenta operaciones.

## Implementación

- `GET /api/v1/companies/{company}/sri/invoices/{id}/processing`: iniciador/fecha
  y número/fecha de autorización persistidos por V17; valores null antes del evento.
- `GET /api/v1/companies/{company}/sri/invoices/{id}/attempts?page=0&size=20`:
  lista descendente por id, paginación 1–100 elementos, página 0–100000.
  Incluye fase, resultado, fecha, códigos numéricos oficiales presentes en la
  respuesta y bandera responseReadable. Respuesta ausente o XML inválido: false.
  Hasta veinte códigos distintos de hasta seis dígitos. No interpreta códigos nuevos.
- Ambos requieren sri:read y acceso a la sucursal; Cache-Control: no-store.
- No se devuelve SOAP ni mensajes de texto libre: pueden reflejar datos tributarios
  o personales. Los XML originales siguen preservados en la base. Los códigos son
  información diagnóstica, no una conclusión automática sobre la causa del rechazo.
- V18 agrega índice (company_id, invoice_id, id DESC) para el filtro y orden reales.
  V1–V17 no se modifican. Las páginas con offset pueden desplazarse si se insertan
  nuevos intentos entre consultas; consultar página cero para la situación más reciente.
- Query del procedimiento Windows muestra los últimos veinte intentos después de
  consultar autorización; nunca llama recepción.

## Verificación

`target-sri-diagnostics-20261019.log`: clean test verify BUILD SUCCESS, 3:40,
2026-10-19 09:36:35 -05:00. **126 pruebas, 0 fallos/errores/omitidas**.
JaCoCo: 1195/1401 líneas (85,30 %), 511/777 ramas (65,77 %).
V1–V18 desde vacío y actualización V7–V18 con datos preservados verificadas.
`target-http-diagnostics-20261019.log`: aceptación Docker/HTTP PASS, salida 0,
OpenAPI exportado desde el backend levantado. Proyecto temporal
facturacion-acceptance-8b3a0f590c77 limpiado por el script; base de desarrollo intacta.
Casos añadidos: paginación, ausencia de cuerpos privados, permisos y sucursales,
aislamiento entre empresas, metadatos persistidos y XML histórico con DTD prohibido.
No se utiliza un certificado legítimo ni se contacta al SRI.

Retrospectiva: exponer códigos y metadatos permite diagnóstico básico sin reflejar
texto privado. La investigación detallada de un rechazo real conserva como pendiente
el acceso controlado del propietario a evidencias privadas y la documentación oficial.
CI remoto y flujo interactivo con certificado legítimo no ejecutados.
