# Evidencias de aceptación técnica — 2026-10-19

Complementa el informe histórico del 7 de octubre. **Aceptación oficial SRI pendiente;
ERP ampliado todavía parcial; no listo para producción.** No se utilizaron certificados
legítimos ni se transmitieron comprobantes a servicios oficiales.

## Resultado ejecutado

| Comprobación | Resultado real |
|---|---|
| Java `mvnw.cmd clean test verify` | BUILD SUCCESS, 5:16; 132 pruebas, 0 fallos, 0 errores, 0 omitidas |
| JaCoCo líneas | 1199/1405, 85,34 % |
| JaCoCo ramas | 529/797, 66,37 % |
| PostgreSQL 18.6 / Flyway | V1–V20 desde vacío y actualización V7–V20 con datos preservados |
| Docker / HTTP real | PASS; flujos ERP, permisos, persistencia, OpenAPI exportado |
| Firma Java verificada por .NET | 4 casos PASS: válida, alterada, IDs duplicados, certificado distinto |
| Windows / DPAPI / Stop-Start | PASS; clave y empresa preservadas; recuperación de bootstrap interrumpido |
| Backup/restauración | Prueba sintética Testcontainers incluida en las 132 |
| Smoke HTTP reportes | 40 solicitudes, concurrencia 4, 0 fallos, p95 2111,63 ms |
| Dependencias runtime / OSV | 112 paquetes, 0 avisos conocidos después de parches; alcance limitado al inventario |
| CI remoto | No ejecutado; workflow opt-in preparado |
| SRI oficial / certificado legítimo | No ejecutado; requiere acción local del propietario |

Logs locales ignorados: target-runtime-security-20261019.log,
target-http-runtime-security-20261019.log, target-independent-security-20261019.log,
target-certification-lifecycle-20261019.log. Informes Java bajo target/surefire-reports
y target/site/jacoco. Un próximo clean sustituye estos artefactos locales.
Las correcciones y ejecuciones fallidas anteriores permanecen descritas en los informes
de cada incremento; no se ocultaron ni se deshabilitaron pruebas.

## Alcance funcional y sprints

| Área | Estado y evidencia / límite |
|---|---|
| A: auditoría y críticos | Correcciones locales verificadas; inventario en AUDIT-2026-10-18 |
| Organización / seguridad | Sesiones revocables, RBAC por empresa, sucursales, invitaciones, cambio autenticado de contraseña; recuperación por correo/MFA pendientes |
| Catálogo / inventario | Catálogo, tarifas, almacenes, movimientos y transferencias; regresión de stock concurrente e idempotencia |
| Compras / comercial / pagos | Recepciones, conversiones, ventas y pagos persistidos; concurrencia/rollback probados; B parcial por devoluciones y compensaciones |
| Reportes | Operativos; no equivalen a contabilidad, conciliación ni cierre fiscal |
| C: XML / firma | Factura doméstica 2.1.0, XSD oficial, XAdES sintética y verificación independiente; aceptación de certificado legítimo pendiente |
| D: procesamiento SRI | Evidencia durable, consulta antes de recepción, reintentos con misma clave/firma, respuestas simuladas y recuperación verificadas; autorización oficial pendiente |
| E: operación Windows | Scripts seguros, resumen/confirmación de envío, descarga y DPAPI probados parcialmente con datos sintéticos; emisión oficial no ejecutada |
| F: seguridad / operación | Permisos SRI separados, parches runtime, restore y smoke verificados; capacidad, rotación operativa y revisión independiente pendientes |

El aislamiento incluye recursos de otra empresa, usuarios en varias empresas y perfiles
restringidos por sucursal. SRI distingue `sri:read`, `sri:write` y `sri:configure`;
un operador no puede sustituir el certificado ni el perfil fiscal. Las pruebas de
concurrencia cubren inventario, pagos, numeración/idempotencia y bloqueo de configuración
fiscal. No se afirma cubrir todas las combinaciones posibles de roles y operaciones.

## Cambios y migraciones

V1–V16 conservadas: estructura inicial, organización, seguridad, clientes, catálogo,
inventario, compras/comercial, pagos, SRI, roles y ciclo de vida organizativo.
Nuevas aditivas: V17 evidencia de procesamiento; V18 índice de intentos; V19 perfil
fiscal explícito y vigencia; V20 permiso de administración SRI.

Commits relevantes: 8538632 (durabilidad), 87fa44d (firma), d13eaa6 (RIDE PDF),
73c4ba2 (verificación independiente), 5b33029 (diagnóstico), 0269b05 (perfil fiscal),
0e06c0d (permisos), fc2d677 (dependencias), e72748e (ciclo de vida Windows).
Sin reescritura de historial. El estado y sincronización Git deben comprobarse al
entregar con `git status --short` y `git log --oneline -12`.

## API y compatibilidad

Contrato completo: [OpenAPI](../api/openapi.json), disponible también en
`/v3/api-docs` y `/swagger-ui/index.html`. Base REST `/api/v1`.
[Flujos ERP](../api/ERP-FLOWS.md) documentan compras, ventas, pagos y configuración.
SRI bajo `/companies/{companyId}/sri`: configuración, certificado y facturas;
facturas ofrecen firma, procesamiento, consulta de autorización, intentos, metadatos,
artefactos y RIDE. UUID nunca sustituye autorización empresarial/sucursal.

Cambio de validación V19: PUT de configuración exige fiscalProfile y fiscalValidFrom;
no se asigna automáticamente un régimen a datos existentes. El frontend debe enviar
estos campos y respetar sri:configure para administración. Repetir una intención
histórica no regenera XML ni cambia su numeración.

## Reproducción en Windows 11

Instalar Git, JDK 25, PowerShell 7 y Docker Desktop Linux. Desde el repositorio:

```powershell
.\mvnw.cmd clean test verify
if ($LASTEXITCODE -ne 0) { throw 'Suite Java fallida' }
pwsh -NoProfile -File scripts/acceptance.ps1 -ExportOpenApi -LoadSmoke
if ($LASTEXITCODE -ne 0) { throw 'Aceptación HTTP fallida' }
pwsh -NoProfile -File scripts/test-signature-offline.ps1
if ($LASTEXITCODE -ne 0) { throw 'Firma independiente fallida' }
pwsh -NoProfile -File scripts/acceptance-certification-environment.ps1
if ($LASTEXITCODE -ne 0) { throw 'Ciclo de vida Windows fallido' }
```

Usar una ejecución a la vez. Las aceptaciones usan proyectos desechables y eliminan
solo sus recursos. No reutilizan desarrollo ni la instalación persistente del propietario.
Auditoría online reproducible en [dependencias](../security/DEPENDENCIES-2026-10-19.md).

## Procedimiento de aceptación oficial pendiente

1. Seguir [CERTIFICATION-WINDOWS](CERTIFICATION-WINDOWS.md) para crear la instalación
   persistente separada, inicialmente sin red SRI. No ejecutar down -v sobre ella.
2. Contrastar localmente el perfil declarado: general, no especial y no agente de
   retención; habilitación del emisor, establecimiento, punto, vigencia, impuestos y
   obligación contable. No deducir esas condiciones únicamente del RUC.
3. Preparar empresa, sucursal, comprador, catálogo, venta y configuración fiscal por
   los contratos documentados. Crear una sola intención con requestId estable.
4. Ejecutar Certificate y Sign localmente con el script seguro. La contraseña se
   solicita como SecureString; no se escribe en comandos, Git ni chats. Comprobar
   el preflight independiente y conservar evidencia privada.
5. Solo el propietario habilita red de certificación y ejecuta Submit. Revisar el
   resumen y escribir la confirmación exacta. Producción sigue bloqueada.
6. Consultar la misma factura mediante Query. RECIBIDA no es AUTORIZADO. Ante ambigüedad
   no crear otra intención ni cambiar clave/firma; investigar códigos e intentos.
7. Solo si AUTORIZADO, Download conserva XML, autorización, RIDE y hashes. Verificar
   número/fecha/ambiente y coincidencia de valores. Un rechazo no aprueba aceptación.
8. Respaldar base y clave externa conforme a DEPLOYMENT; detener con Action Stop.

## Pendientes y riesgos explícitos

Sin evidencia oficial no se confirma interoperabilidad final con SRI ni identidad,
representación, confianza/revocación del certificado o habilitación del emisor.
Otros regímenes, notas de crédito/débito, retenciones, guías y liquidaciones no están
operativos. Devoluciones/compensaciones requieren desarrollo adicional; las operaciones
confirmadas no se cancelan destruyendo stock o saldos. Contabilidad/conciliación/cierres
son ampliaciones pendientes. Ver [deuda técnica](TECHNICAL-DEBT.md) para recuperación
por correo, rotación de claves, retención, límites distribuidos y capacidad real.
El smoke no constituye prueba de rendimiento a escala SaaS. No se certifica producción
ni se marca terminado el encargo completo por haber pasado esta aceptación local.
