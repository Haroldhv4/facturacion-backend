# ADR-008 — Comprobantes SRI offline

Fecha: 2026-10-06. Estado: implementado; validación oficial externa pendiente.

## Fuentes

Portal https://www.sri.gob.ec/facturacion-electronica, ficha técnica 2.34, julio 2026,
secciones 5–7, anexo XAdES y anexo 26. Esquemas oficiales de factura 2.1.0;
procedencia y SHA256 en `src/main/resources/sri/PROVENANCE.md`.

## Decisiones

- Factura doméstica generada desde snapshot de venta confirmada, con clasificación
  IVA explícita por línea. No se infieren tarifas, códigos de IVA, régimen especial,
  exenciones, consumidor final ni RUC del proveedor del software.
- RUC Proveedor obligatorio en configuración y `infoAdicional`, conforme anexo 26.
- Un comprobante por venta/ambiente. Numeración atómica por empresa/sucursal/ambiente/
  punto; transacción y restricción única. Clave de 49 dígitos con módulo 11.
- XML generado inmutable, XML firmado persistido una vez, respuestas e intentos
  conservados. Repetir una operación conserva clave y documentos.
- XAdES-BES con RSA >=2048 y SHA1 exclusivamente por compatibilidad con sección 6.8
  de la ficha. No se usa SHA1 para contraseñas ni tokens. Prueba criptográfica con
  certificado efímero y detección de alteración; no equivale a certificación SRI.
- PKCS12 y password cifrados juntos mediante AES-256-GCM; AAD de empresa impide
  intercambiar secretos entre tenants. Clave maestra externa; nunca se devuelve el
  certificado ni se registra su password en auditoría. Respaldar la clave maestra
  separada de la base; perderla impide recuperar los certificados.
- SOAP con URLs fijas oficiales, TLS del JDK, sin redirects, tiempos límite y tamaño
  de respuesta acotado. XML sin DTD, entidades externas ni acceso a red para XSD.
- Recepción y autorización en pasos separados; espera configurable. Tras un timeout
  ambiguo consultar autorización antes de reenviar el mismo XML.
- Activar `/process` inicia el flujo autorizado. Reintentos posteriores son trabajos
  durables con `next_attempt`; worker opcional cada 30 segundos, 10 por ciclo,
  `FOR UPDATE SKIP LOCKED`. La auditoría conserva al usuario solicitante original.
  El worker no crea comprobantes ni inicia envíos de facturas nunca procesadas.
- Por simplicidad operativa el bloqueo de una factura permanece durante la llamada
  SOAP (máximo 30 segundos por llamada). No bloquea numeración de otras facturas;
  dimensionar pool/worker. Una caída revierte la transacción; la próxima consulta
  recupera autorización por la misma clave. Evolución posible: leases/outbox separado.
- RIDE mediante puerto independiente y HTML imprimible, solo autorizado. Contenido
  escapado y CSP restrictiva; código de barras opcional según numeral 9.20.

## Configuración segura y límites

`SRI_ENCRYPTION_KEY`: 32 bytes aleatorios en Base64 suministrados externamente.
`SRI_NETWORK_ENABLED=false`, `SRI_PRODUCTION_ENABLED=false`,
`SRI_WORKER_ENABLED=false` por defecto. `SRI_RETRY_DELAY_SECONDS=60`.
No se envió ningún comprobante al SRI durante el desarrollo.

El adaptador inicial rechaza impuestos distintos de IVA en vez de generar una factura
incorrecta. Exportaciones, ICE/IRBPNR, reembolsos, retenciones, RIMPE, notas de crédito,
anulación tributaria y otros comprobantes requieren extensiones por tipo de documento.
Validación oficial, titularidad del certificado y régimen concreto dependen del emisor.
