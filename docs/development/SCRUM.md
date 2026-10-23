# Scrum — estado vigente

## Sprint G — Onboarding de certificado por empresa (propuesto, 2026-10-19)

**Historia:** como administrador quiero registrar el archivo .p12 y su contraseña una sola vez
y que las siguientes facturas reutilicen la firma cifrada sin volver a pedirla.

**Incremento preparado:** GET privado certificate/status protegido por sri:configure,
script de consulta/alta/reemplazo confirmado y reutilización sin copiar el certificado,
corrección de fechas en preparación de factura y pruebas de permisos/2 facturas.
La aceptación sintética del asistente *antes de estos cambios* está aprobada; las nuevas
regresiones requieren ejecución en Windows. Consulte
[CERTIFICATE-ONBOARDING-2026-10-19.md](CERTIFICATE-ONBOARDING-2026-10-19.md).

**Dependencias:** frontend PR #2 apilado sobre su PR #1. Homologación SRI real, certificado
legítimo y RUC autorizado siguen bajo aprobación/operación del propietario. Sin pruebas
nuevas PASS no se cierra este sprint ni se declara listo para producción.

**Criterios de salida:** suite Java focalizada, aceptación sintética de fecha incorrecta,
instalación persistente conservando secretos/volumen, importación y firma offline legítima,
evidencia oficial SRI de aceptación/rechazo sin compartir datos personales.


## Dependencias y ciclo de vida Windows verificados (E/F), 2026-10-19

[Auditoría de dependencias](../security/DEPENDENCIES-2026-10-19.md): parches Jackson
y Tomcat, 112 paquetes runtime sin avisos conocidos en la consulta posterior.
132 pruebas Java, 0 fallos/errores/omitidas; 85,34 % líneas, 66,37 % ramas.
Docker/HTTP, cuatro casos .NET y smoke de 40 solicitudes: PASS.
[Historia E/F, A11–A12 y retrospectiva](WINDOWS-LIFECYCLE-2026-10-19.md): ciclo de
vida Windows/DPAPI real PASS; datos y clave preservados tras reinicio interrumpido.
Sprint A cerrado localmente. B sigue parcial por devoluciones/compensaciones;
C/D/E pendientes de validación oficial; F conserva pendientes operativos documentados.
No se equiparan estos incrementos a cierre total del ERP o habilitación productiva.

## Administración SRI verificada (F), 2026-10-19

[Hallazgo A10, criterios y regresión](SRI-ADMINISTRATION-2026-10-19.md).
V20 agrega sri:configure sin concederlo a operadores. 132 pruebas sin fallos/errores/
omitidas, 85,34 % líneas y 66,37 % ramas; Docker/HTTP PASS y OpenAPI exportado.
La revisión de dependencias detectó avisos y su remediación se verifica por separado.

## Perfil fiscal explícito verificado (C/E), 2026-10-19

Declaración empresarial requerida para nuevas facturas, vigencia y preservación
de XML históricos. V19 aditiva; no asigna perfiles automáticamente.
[Historia, criterios y cambio de contrato](FISCAL-PROFILE-2026-10-19.md).
130 pruebas, cero fallos/errores/omitidas; líneas 85,34 %, ramas 66,37 %.
V1–V19 y upgrade V7–V19; Docker/HTTP PASS, OpenAPI exportado. Certificación oficial pendiente.

## Diagnóstico SRI verificado 2026-10-19

126 pruebas sin fallos/errores/omitidas, 85,30 % líneas y 65,77 % ramas.
V18 aplicada desde vacío y upgrade V7; Docker/HTTP PASS y OpenAPI actualizado.
[Historia, criterios, resultados y retrospectiva](SRI-DIAGNOSTICS-2026-10-19.md).
Sprints D/E avanzan; aceptación oficial permanece pendiente.

## Incremento firma y respuestas SRI verificado 2026-10-19

122 pruebas Java, 0 fallos/errores/omitidas; 85,21 % líneas y 65,54 % ramas.
Cuatro casos de verificación independiente .NET aprobados con certificado sintético.
[Cambios, defecto de interoperabilidad, pruebas y retrospectiva](SRI-CROSSCHECK-2026-10-19.md).
C/D siguen abiertos para la validación oficial. Sin nuevas migraciones: V17 vigente.
El propietario declara régimen general, sin contribuyente especial ni agente de
retención. Esta declaración delimita la primera factura de certificación; no configura
otras empresas ni sustituye comprobar el registro vigente del emisor localmente.

## Incremento RIDE verificado 2026-10-19

117 pruebas, 0 fallos/errores/omitidas; 85,04 % líneas y 64,84 % ramas.
Docker/HTTP y smoke local de 40 reportes concurrentes: PASS.
[Historias, cambios, defectos, evidencia y retrospectiva](RIDE-INCREMENT-2026-10-19.md).
C/D y F avanzan; no se cierran los pendientes generales ni la validación oficial.

## Incremento verificado 2026-10-19

Sprint A completado localmente; C/D, B, E y F continúan abiertos.
[Evidencia, criterios, pruebas y retrospectiva](CERTIFICATION-INCREMENT-2026-10-19.md):
111 pruebas sin fallos/errores/omitidas, 84,25 % líneas, 64,08 % ramas; Docker/HTTP PASS.
No se ejecutó certificación oficial ni CI remoto.

## Reapertura para certificación — 2026-10-18

Backlog prioritario, hallazgos y criterios: [auditoría actual](AUDIT-2026-10-18.md).
Sprints A, C/D, B, E y F abiertos. Los cierres históricos siguientes no constituyen
aceptación del encargo ampliado. V1–V16 inmutables; producción SRI debe permanecer
bloqueada incluso ante configuración accidental. Certificado legítimo y transmisión
oficial requieren intervención explícita del propietario, fuera del chat y de Git.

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



