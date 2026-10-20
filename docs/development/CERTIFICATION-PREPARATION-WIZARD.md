# Preparación guiada de una factura SRI — Windows

**Estado:** preflight y aceptación HTTP sintética ejecutados satisfactoriamente en Windows 11 el 2026-10-19, según la salida remitida por el propietario. El recorrido con datos reales, certificado legítimo y autorización oficial SRI **sigue pendiente**. No equivale a autorización tributaria.

## Qué hace

El nuevo archivo scripts/prepare-certification-invoice.ps1 automatiza mediante la API local:

1. Preflight de health y validación de los tres interruptores SRI apagados.
2. Solicitud interactiva de datos tributarios previamente contrastados por el propietario.
3. Confirmación explícita de régimen, tarifas, datos fiscales y monto estimado.
4. Creación de empresa, sucursal, cliente, catálogo, tasa IVA, servicio, almacén, forma de pago, configuración de certificación, venta confirmada y factura GENERATED.
5. Guardado de los UUID creados en un informe local fuera de Git.

**No importa certificados, no firma, no envía datos al SRI y no habilita red/producción.** La base es la instalación de certificación independiente en localhost:18081. Los secretos del administrador solo se usan en memoria durante el inicio de sesión. Nunca compartir respuestas con tokens.

## Requisitos tributarios antes de ejecutar

Comprobar independientemente en fuentes oficiales: RUC y estado del emisor, perfil fiscal y vigencia, establecimiento y punto, obligación de contabilidad, RUC del proveedor de software, identificación del comprador, códigos de IVA/porcentaje y forma de pago, tasa aplicable y fecha. El adaptador inicial admite únicamente factura doméstica del perfil GENERAL_NON_SPECIAL_NON_WITHHOLDING. No presumir régimen, tasas, códigos ni titularidad del certificado.

El asistente solicita todos esos valores **localmente**; no los almacena en el repositorio. La cifra del total mostrada antes del envío local es estimada; el backend vuelve a calcular el documento.

## Preflight solo lectura — primer paso recomendado

Antes de capturar datos fiscales o crear registros, ejecutar:

~~~powershell
pwsh -NoProfile -File .\scripts\preflight-certification-local.ps1
~~~

El preflight no inicia ni detiene contenedores, no necesita login y no lee ni imprime secretos.
Comprueba Docker Linux, aislamiento, puerto loopback, los tres flags SRI apagados,
salud, presencia del almacén de claves y rutas principales de OpenAPI.
**No crea empresa ni factura, no importa .p12, no firma y no envía al SRI.**

Resultados esperados: PASS PREFLIGHT, PASS BARRERAS y PASS SECRETOS.
No avanzar al asistente de escritura si falla esta lectura.
**Evidencia real del propietario, 2026-10-19:** `PASS PREFLIGHT`, `PASS BARRERAS`, `PASS SECRETOS`. Comprobó la instalación persistente de certificación; no realizó cambios.

## Prueba integrada sin datos reales — obligatoria antes de preparar el emisor

El nuevo script de aceptación **no usa** el proyecto persistente del propietario.
Crea un proyecto aleatorio con nombre facturacion-certification-test-..., API en 18881,
PostgreSQL en 55451, y un almacén DPAPI sintético bajo target. El simulador responde
a las preguntas con datos inventados exclusivamente para pruebas internas y comprueba
por HTTP la creación de empresa, servicio, venta confirmada y XML GENERATED.
Confirma la ausencia de firma y el bloqueo de red/producción/worker.

~~~powershell
pwsh -NoProfile -File .\scripts\acceptance-certification-wizard.ps1
~~~

**Esperar las tres líneas PASS WIZARD, PASS SRI OFFLINE y PASS ISOLATION.**
La ejecución puede reconstruir la imagen Docker del backend y tardar varios minutos.
La prueba elimina exclusivamente su proyecto y volumen efímeros, nunca
facturacion-certification-local ni sus secretos. Si falla, no crear la factura real:
conservar la salida saneada para diagnóstico y corregir el problema.

**Evidencia real del propietario, 2026-10-19 (rama feat/certification-local-wizard, commit d5f28b9):**
- PASS PARSE: tres scripts sintácticamente válidos, antes de crear Docker.
- PASS WIZARD: empresa, sucursal, servicio, venta confirmada, factura GENERATED y XML por HTTP real.
- PASS SRI OFFLINE: ambiente 1, firma aún ausente y tres flags SRI desactivados.
- PASS ISOLATION: proyecto `facturacion-certification-test-c209d6686607` y PostgreSQL aislados.
- Docker Compose `down -v` eliminó contenedores, red y volumen **únicamente del proyecto efímero**.
- Prueba sintética: subtotal 10,00 USD, tarifa fixture IVA 0 %, total 10,00 USD. **Ese porcentaje es solo un dato de prueba, no una recomendación tributaria ni la tarifa del emisor real.**
- Identificadores del fixture perdieron validez al eliminarse su volumen. No reutilizarlos en la instalación persistente.

La ejecución original de un commit anterior falló por un encabezado PowerShell duplicado; fue corregido antes de la ejecución PASS. Esta evidencia se fundamenta en la salida de PowerShell enviada por el propietario, **no** en una ejecución independiente realizada por GitHub Actions o por el asistente.

## Cómo se ejecuta

Desde la raíz de facturacion-backend, con PowerShell 7 y Docker Desktop Linux iniciados:

~~~powershell
pwsh -NoProfile -File .\scripts\certification-environment.ps1 -Action Start
pwsh -NoProfile -File .\scripts\prepare-certification-invoice.ps1
~~~

No añadir -EnableCertificationNetwork en esta etapa.

Al finalizar, revisar en Swagger la empresa, venta y XML GENERATED. Anotar los CompanyId e InvoiceId y seguir el procedimiento CERTIFICATION-WINDOWS.md para certificado y firma offline:

~~~powershell
$company = 'UUID-DE-LA-EMPRESA'
$invoice = 'UUID-DE-LA-FACTURA'
pwsh -NoProfile -File .\scripts\sri-certification.ps1 -Action Certificate -CompanyId $company
pwsh -NoProfile -File .\scripts\sri-certification.ps1 -Action Sign -CompanyId $company -InvoiceId $invoice
~~~

Certificate pide el archivo .p12 local y la contraseña oculta. Sign verifica la firma independientemente. El propietario autoriza de forma expresa cualquier posterior Submit a ambiente de pruebas; Query nunca realiza recepción.

## Reanudación y fallos

Este asistente es **de un solo intento**. Algunas altas no tienen requestId idempotente; un fallo de red puede ocurrir después de persistir un registro. No se reintenta ningún POST automáticamente. El progreso y los UUID se guardan en %LOCALAPPDATA%/Facturacion/Certification/Preparation/preparation-*.json. Si queda INCOMPLETE, el script impide otra preparación hasta revisar y conciliar los registros: **no borrar informes para saltarse el control**, ni repetir altas a ciegas.

No ejecutar down -v ni borrar el archivo protegido secrets.clixml. La base de desarrollo y la clave de cifrado deben permanecer intactas.

## Pruebas pendientes

El asistente incorpora un modo aislado `-AcceptanceId`, restringido al proyecto de prueba aleatorio creado por el harness. **La aceptación integrada sintética se ejecutó y pasó en Windows**, pero el flujo con datos reales y el certificado legítimo todavía no se ha ejecutado. Antes de fusionar, revisar riesgos e incorporar, cuando corresponda, pruebas de cancelación, reanudación y errores HTTP. No asumir que una ejecución exitosa de GENERATED demuestra validez tributaria ni autorización oficial.

Riesgos pendientes: validación independiente de códigos/impuestos SRI, revisión humana de datos, fallo entre respuesta HTTP y guardado de ID, recuperación de altas incompletas. No se ha hecho ningún envío a servicios oficiales.
