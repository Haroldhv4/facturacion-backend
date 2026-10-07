# Scrum

## Continuación autónoma desde c397502

Orden: Productos -> Inventario -> Compras -> Comercial -> Pagos -> SRI -> Reportes ->
Hardening -> Aceptación. V1–V7 inmutables. Cada incremento requiere clean test verify.

Sprint Productos IMPLEMENTADO Y PROBADO (39 pruebas; clean test verify correcto): categorías/unidades activables; impuestos versionados por
vigencia sin superposición; producto/servicio, SKU contextual, precio decimal/historial,
actualización optimista; permisos catalog:read/write. Criterios: integridad contextual,
RBAC, API validada, precios históricos y regresión previa sin fallos.

## Incrementos verificados de la continuación

- Inventario: almacenes, ajustes, transferencias, kardex, costo promedio y concurrencia; suite integrada 53/53 correcta.
- Compras y comercial: proveedores, recepciones parciales, cotizaciones, pedidos, ventas y conversiones; suite 53/53 correcta.
- Pagos: saldos, pagos parciales, reversos, aislamiento e idempotencia; clean test verify 57/57, 0 fallos/errores/omitidas (2026-10-06).
- SRI y reportes: implementados y probados; clean test verify 78/78, 0 fallos/errores/omitidas.
  Se validaron XSD oficial, firma sintética, cifrado, numeración, reintentos durables,
  aislamiento y reportes. Red SRI real no invocada; homologación externa pendiente.
- Hardening y aceptación integral en ejecución. No se declara aceptación final.

## Replanificación del 2026-10-06

La evidencia histórica se conserva abajo; no equivale a aceptación actual.
Auditoría: [AUDIT-2026-10-06.md](AUDIT-2026-10-06.md).
Sprint 1 permanece EN PROGRESO. Los demás sprints están PENDIENTES.
No se cierra un sprint sin `mvn clean test`, migraciones desde vacío y sus pruebas de aceptación.

### Product Backlog priorizado y objetivos

| Sprint | Objetivo / historias | Criterios de aceptación | Estado |
|---|---|---|---|
| 1 correctivo | IDs JPA; identidad; tokens revocables; RBAC contextual; aislamiento; bootstrap seguro | PostgreSQL desechable; login/refresh/logout; anónimo 401; empresa ajena denegada; permiso insuficiente 403; claves persistibles | Aceptado en alcance correctivo |
| 2 | Administración empresas, sucursales, miembros, roles; auditoría; OpenAPI y errores | Gestión autorizada sin escalamiento; auditoría de actor; contratos consumibles; paginación y CORS probados | Parcial; ver deuda |
| 3 | Clientes, proveedores, catálogo, unidades, categorías, impuestos y precios | CRUD por empresa; unicidad contextual; filtros; parámetros tributarios configurables; pruebas negativas | Parcial: clientes |
| 4 | Almacenes, stock, movimientos, transferencias, ajustes y kardex | Bloqueo/actualización atómica; concurrencia sin stock inconsistente; idempotencia; conciliación kardex | Pendiente |
| 5 | Órdenes de compra, recepción y costos | Estados válidos; recepción parcial; integración inventario; transacción y duplicados probados | Pendiente |
| 6 | Cotizaciones, pedidos, ventas y pagos | Conversión trazable; cálculos decimales; pagos parciales/saldos; inventario; concurrencia y reversos | Pendiente |
| 7 | Comprobantes SRI | Fuentes oficiales vigentes; XML/XSD; clave; firma PKCS12 segura; recepción/autorización; reintentos; artefactos y RIDE | Pendiente |
| 8 | Reportes, despliegue y aceptación integral | Reportes aislados; Compose backend+DB; documentación desde cero; cobertura; procedimiento reproducible | Pendiente |

### Sprint Backlog correctivo

- [x] Leer repositorio y ejecutar suite inicial (2/2 correctas).
- [x] Corregir wrapper Windows y verificar clean test.
- [x] Hacer explícitos IDs embebidos y probar persistencia/igualdad.
- [x] Sustituir acceso anónimo/Basic por autenticación SPA revocable.
- [x] Contextualizar permisos y validar pertenencia en servicios.
- [x] Probar autenticación, autorización, aislamiento y migraciones en PostgreSQL limpio.
- [x] Documentar decisiones, contratos, resultados y deuda; commit revisable.

### Dependencias y riesgos

No hay aprobación para datos destructivos, gastos, producción ni secretos reales.
Los roles globales heredados no deben traducirse automáticamente a privilegios en todas las empresas.
SRI requiere verificación oficial antes de implementar reglas; ninguna regla tributaria está certificada.

### Evidencia del bloque correctivo

- Suite inicial: 2/2. Tras autenticación/aislamiento: 13/13. FKs/concurrencia: 17/17.
- OpenAPI/contexto: 20/20; cobertura de líneas 290/407 (71,25 %).
- Límites de login y errores uniformes: 22/22. Ninguna omitida.
- Imagen Docker construida; aceptación HTTP aislada PASS (bootstrap, creación de empresa,
  sucursal y usuario, RBAC, aislamiento, refresh/replay y OpenAPI). Script scripts/acceptance.ps1.
- Administración de roles/sucursales y paginación: suite 26/26, clean test verify exitoso,
  0 fallos/errores/omitidas, empaquetado JAR correcto (2026-10-06 17:49 America/Guayaquil).
- Migraciones nuevas V4 (roles contextuales, sesiones, auditoría, email), V5 (FKs de sucursal),
  V6 (límite persistente de login). V1–V3 conservadas sin cambios.
- Commits: e1c726e (wrapper/auditoría), 31db771 (identidad/aislamiento).

La aceptación de este bloque no completa los módulos ERP ni SRI; no existe impedimento
externo para implementar sus componentes locales. Su estado sigue pendiente de desarrollo.

El Sprint correctivo de seguridad queda aceptado en su alcance anterior. El Sprint 1
histórico y Sprint 2 completo mantienen deuda: auditoría detallada, actualización/baja de
organización, catálogo administrable de roles y filtros/ordenamientos completos.

### Incremento Clientes (Sprint 3, parcial)

Implementado y validado: alta, consulta, modificación y desactivación de clientes,
identificación configurable, datos de contacto, filtros, paginación, ordenamiento permitido,
unicidad por empresa y control optimista de actualización.
Criterios: CRUD autenticado; empresa ajena 404; permiso insuficiente 403; duplicado contextual
409; actualización obsoleta 409; filtros acotados; Flyway desde vacío; clean test correcto.
Productos, proveedores, catálogo tributario e inventario continúan pendientes.
Evidencia: clean test, 33 pruebas, 0 fallos/errores/omitidas, 2026-10-06 17:53.
V7__customers.sql validada desde base vacía; 7 pruebas nuevas de clientes.
Este incremento no cierra Sprint 3 completo.

### Verificación consolidada

2026-10-06 17:57:48 America/Guayaquil: `.\mvnw.cmd clean test verify`, BUILD SUCCESS,
35 pruebas, 0 fallos, 0 errores, 0 omitidas. Incluye CORS y prevención de escalamiento.
JaCoCo: 431/552 líneas (78,08 %), 60/112 ramas (53,57 %).
Compose actual con clientes: aceptación HTTP PASS y limpieza exclusiva del proyecto temporal.
Informe detallado: [ACCEPTANCE-REPORT-2026-10-06.md](ACCEPTANCE-REPORT-2026-10-06.md).
Deuda explícita: [TECHNICAL-DEBT.md](TECHNICAL-DEBT.md).
No se considera finalizado el proyecto integral.

## Sprint 0 - Configuración técnica

Estado: COMPLETADO

### Resultado

Se completó la preparación técnica del backend y se validó Java 25, Maven, Spring Boot, PostgreSQL, Docker, Flyway, JPA, Security, Actuator, compilación, pruebas y conexión con PostgreSQL.

---

# Sprint 1 - Fundaciones del backend

Estado: EN PROGRESO

## Objetivo

Construir la base arquitectónica, empresarial y de seguridad sobre la cual se desarrollarán los módulos posteriores.

## Backlog

- [x] Definir arquitectura modular inicial
- [x] Definir convenciones de código
- [x] Definir estándar inicial de respuestas y errores API
- [ ] Definir manejo completo global de errores
- [ ] Definir estrategia de auditoría completa
- [x] Definir estrategia inicial de identificadores
- [x] Diseñar Company
- [x] Diseñar Branch
- [x] Diseñar User
- [x] Diseñar Role
- [x] Diseñar Permission
- [x] Diseñar relación usuario-empresa
- [x] Diseñar relación usuario-sucursal
- [x] Crear migraciones de Company y Branch
- [x] Crear entidades Company y Branch
- [x] Crear repositories de Company y Branch
- [x] Crear service de Company y Branch
- [x] Crear DTOs de Company y Branch
- [x] Crear controllers iniciales
- [x] Crear primera prueba automatizada de UserService
- [ ] Completar pruebas automatizadas de dominio/API
- [x] Documentar convenciones iniciales de API
- [ ] Preparar contrato completo para frontend

## Entregado en esta iteración

### Company

- Registro mediante `POST /api/v1/companies`.
- Consulta mediante `GET /api/v1/companies/{companyId}`.
- RUC único.
- Estado ACTIVE/INACTIVE.
- Identificador UUID.
- Marcas de creación y actualización en UTC.

### Branch

- Creación mediante `POST /api/v1/companies/{companyId}/branches`.
- Listado mediante `GET /api/v1/companies/{companyId}/branches`.
- Código de tres dígitos único dentro de la empresa.
- Relación obligatoria con Company.
- Estado ACTIVE/INACTIVE.
- Identificador UUID.

### Seguridad y usuarios

- Usuario con email único y contraseña almacenada mediante hash BCrypt.
- Asociación explícita usuario-empresa mediante `app.user_companies`.
- Modelo inicial de roles y permisos con tablas `app.roles`, `app.permissions`, `app.user_roles` y `app.role_permissions`.
- Asociación usuario-sucursal mediante `app.user_branches`, pendiente de exponer en API.
- Autenticación HTTP Basic respaldada por usuarios persistidos.

### Base de datos

- Migración `V2__create_companies_and_branches.sql`.
- Esquema `app`.
- Restricciones de unicidad.
- Clave foránea Company -> Branch.
- Índice para consultas por empresa.

## Criterios de aceptación

El Sprint 1 se considerará terminado cuando:

1. Una empresa pueda registrarse.
2. Una empresa pueda tener varias sucursales.
3. Un usuario pueda estar asociado a una empresa.
4. Los permisos puedan modelarse.
5. Las consultas respeten el aislamiento empresarial.
6. Existan pruebas automatizadas.
7. Las APIs tengan respuestas consistentes.
8. Las migraciones sean reproducibles.
9. La documentación esté actualizada.
10. El frontend pueda consumir los primeros endpoints.

Los criterios 1, 2, 7, 8 y parte del 9 están en implementación/validación. Los criterios relacionados con usuarios, permisos, aislamiento y contrato final quedan pendientes.

