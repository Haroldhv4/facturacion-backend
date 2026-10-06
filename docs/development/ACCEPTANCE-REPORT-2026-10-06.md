# Informe de aceptación parcial — 2026-10-06

**La definición de terminado del ERP integral NO se ha alcanzado.** Se completó la
auditoría, un sprint correctivo de seguridad y un incremento de clientes. Los demás
módulos siguen siendo desarrollo pendiente, no bloqueos externos inventados.

## Alcance implementado

- Auditoría completa del estado inicial y suite base (2 pruebas).
- Wrapper Windows corregido; Java 25 / Spring Boot 4.1.1 conservados.
- IDs compuestos JPA explícitos y verificados en PostgreSQL.
- Autenticación SPA con tokens opacos, BCrypt, renovación rotativa, revocación,
  detección de replay y límite de login persistente.
- RBAC con roles globales y asignaciones por empresa, comprobación de membresía
  activa en servicios, revocación sin dejar la empresa sin administrador y protección
  contra concesión de permisos que el actor no tenga.
- Empresas/sucursales iniciales, usuarios, contexto empresarial, roles y asignación
  de sucursales; listados paginados de sucursales, miembros y eventos de auditoría.
- Clientes naturales/jurídicos: alta, consulta, edición, desactivación, contacto,
  identificación configurable, unicidad contextual, filtros y actualización optimista.
- OpenAPI/Swagger, errores de seguridad uniformes, CORS explícito, health sin detalles.
- Dockerfile con usuario no root, Compose backend/DB, bootstrap opt-in y aceptación HTTP.
- Scrum, arquitectura, modelo, ADR, contratos React, preflight, ejecución y deuda.

## Resultados exactos

Entorno: Windows, Java 25.0.4.1, Maven 3.9.16, PostgreSQL 18.6, Docker 29.7.2.

| Verificación | Resultado |
|---|---|
| `.\mvnw.cmd clean test verify` | BUILD SUCCESS, exit 0, 2026-10-06 17:57:48 America/Guayaquil |
| Suite | 35 pruebas, 0 fallos, 0 errores, 0 omitidas |
| Desglose | 26 seguridad/API, 7 clientes, 1 arranque, 1 unidad UserService |
| Migraciones vacías | V1–V7 aplicadas por Testcontainers; Hibernate validate correcto |
| JAR | target/facturacion-backend-0.0.1-SNAPSHOT.jar generado |
| Docker Compose + HTTP | PASS; bootstrap, login, creación de empresa/sucursal/usuario/cliente, RBAC, aislamiento, paginación, refresh/replay y OpenAPI |
| Cobertura de líneas | 431 cubiertas / 552 = 78,08 % |
| Cobertura de ramas | 60 cubiertas / 112 = 53,57 % |
| Migraciones históricas | V1–V3 sin modificaciones |

Surefire está en target/surefire-reports; JaCoCo en target/site/jacoco/index.html.
La cobertura mide código existente, no módulos ausentes. No demuestra por sí sola seguridad.
Maven evita repetir Surefire al recorrer test y verify en la misma invocación; no se
desactivaron pruebas para obtener el resultado. Docker empaqueta con skipTests después de
la suite independiente. Advertencias no fatales: instrumentación dinámica Mockito y API
deprecada en test Jackson; quedan por modernizar.

## Migraciones creadas

- V4__scoped_roles_and_sessions.sql: roles por empresa, unicidad normalizada de email,
  sesiones, refresh y auditoría.
- V5__enforce_branch_membership.sql: coherencia entre usuario, sucursal y empresa.
- V6__login_attempt_limits.sql: contadores persistentes de intentos.
- V7__customers.sql: clientes y permisos correspondientes.

Solo se aplicaron las nuevas migraciones sobre bases desechables. La base original se
usó únicamente durante el baseline, cuando V1–V3 ya estaban aplicadas. No se borraron
sus datos ni se cambió su esquema. Los volúmenes eliminados pertenecían a pruebas nuevas.

## API principal

Todos bajo /api/v1 salvo OpenAPI y Actuator:

| Rutas | Función |
|---|---|
| POST /auth/login, /auth/refresh, /auth/logout | Sesiones |
| GET /me/companies | Contexto y permisos |
| POST /companies; GET /companies/{companyId} | Empresas |
| POST/GET /companies/{companyId}/branches | Sucursales |
| POST /users | Usuario miembro sin rol implícito |
| GET /companies/{company}/members | Miembros paginados |
| PUT /companies/{company}/members/{user}/roles | Conceder rol contextual |
| DELETE /companies/{company}/members/{user}/roles/{code} | Revocar rol |
| PUT /companies/{company}/members/{user}/branches/{branch} | Asignar sucursal |
| GET /companies/{company}/audit | Auditoría paginada |
| POST/GET /companies/{company}/customers | Alta/listado de clientes |
| GET/PUT /companies/{company}/customers/{id} | Consulta/edición de cliente |
| GET /v3/api-docs; /swagger-ui/index.html | Contrato OpenAPI/Swagger |
| GET /actuator/health | Estado sin detalles internos |

## Seguridad y aislamiento

Pruebas reales de PostgreSQL/API demuestran denegación por empresa, por recurso de
cliente, por permiso y por sucursal; no solo mocks. Incluyen usuario inactivo, expiración,
logout, refresh concurrente/replay, roles legacy sin autorización, escalamiento, CORS
y FK empresariales. No se afirma aislamiento de dominios que aún no existen.

No se utilizaron secretos reales ni se enviaron comprobantes al SRI. Hay límite por
identidad; faltan defensa por IP, retención/limpieza, recuperación de password, protección
operativa, auditoría detallada y otros puntos de [deuda](TECHNICAL-DEBT.md).

## SRI y módulos pendientes

SRI: **solo diseño documentado y consulta oficial inicial de ficha 2.34**. No están
implementados XML, firma, transporte SOAP, autorización, almacenamiento ni RIDE.
No hay pruebas de idempotencia SRI ni concurrencia de numeración todavía.

Pendientes: productos, servicios, proveedores, compras, inventario/kardex, cotizaciones,
pedidos, ventas, pagos, impuestos configurables, reportes e integración SRI completa.
Los sprints 2 y 3 son parciales; 4–8 pendientes. Clientes no incorpora aún múltiples
direcciones ni confirmación tributaria oficial. El ERP no es apto para aceptación integral.

El contribuyente deberá aportar emisor/certificado y datos reales para las pruebas
oficiales; no es necesario aportarlos para continuar la implementación local pendiente.

## Commits de implementación

- e1c726e — wrapper Windows y auditoría inicial.
- 31db771 — identidad, sesiones y aislamiento empresarial.
- 49415b0 — administración, límites de login y aceptación reproducible.
- 7c95015 — clientes contextualizados y actualización optimista.

Commits locales sobre main, sin ramas adicionales, sin reescritura ni push.

## Cómo levantar y aceptar

1. Requisitos y configuración completa de variables: [README](../../README.md).
2. Desde PowerShell en raíz, Docker activo: `.\mvnw.cmd clean test verify`.
3. Aceptación automática aislada:
   `powershell -NoProfile -File scripts/acceptance.ps1`.
   Crea proyecto aleatorio, usa passwords efímeras y limpia únicamente sus recursos.
4. Para instalación persistente, ejecutar el bloque completo del README con variables
   DB_USERNAME, DB_PASSWORD, DB_PORT, APP_PORT y APP_BOOTSTRAP_*; luego
   `docker compose -p facturacion-nueva --profile app up --build -d`.
5. Verificar `http://localhost:18080/actuator/health`; retirar bootstrap/password como
   indica README y reiniciar backend.
6. Abrir `http://localhost:18080/swagger-ui/index.html`; seguir los 12 pasos de
   [aceptación manual](ACCEPTANCE.md), incluida la prueba A/B entre empresas.
7. Clientes: crear, consultar, editar con version, repetir versión antigua (409), consultar
   id desde otra empresa (404), filtrar/listar y desactivar. Ver [contrato](../api/CUSTOMERS.md).
8. Bases existentes: ejecutar primero [preflight](MIGRATION-PREFLIGHT.md); no usar
   bootstrap, clean, repair ni eliminar volúmenes para resolver inconsistencias.

Este procedimiento acepta únicamente el alcance implementado y probado arriba.
