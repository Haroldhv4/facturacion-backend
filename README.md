Electronic Invoicing Backend (Ecuador)

Multi-company / multi-branch ERP backend for Ecuador, with domestic electronic invoicing for the SRI (Servicio de Rentas Internas). Status: under active development, not production-ready. There is no tax homologation yet.

Stack: Java 25, Spring Boot 4.1.1, Maven, PostgreSQL 18, Flyway, JPA/Hibernate (ddl-auto=validate), Spring Security, Testcontainers, JaCoCo, OpenAPI/Swagger.

Implemented modules: organization and security (company-scoped roles), customers, catalog, inventory, suppliers, purchases/receipts, quotes/orders/sales, payments, reports, and offline domestic SRI invoices.

Why this project exists: small and mid-size businesses in Ecuador have very few open, auditable options for electronic invoicing and ERP. This project aims to provide a documented, tested and self-hostable foundation that developers and accountants can inspect, run and extend.

Quick start: see "Instalación desde cero" below (PowerShell + Docker). Run the full suite with ./mvnw clean test verify (Docker required for Testcontainers).

Contributing: see CONTRIBUTING.md. Security reports: see SECURITY.md. Spanish is the primary documentation language; English issues and PRs are welcome.

License: see LICENSE.

# Facturación Electrónica Backend

ERP multiempresa/multisucursal para Ecuador. **En desarrollo, no listo para producción.**
Java 25, Spring Boot 4.1.1, Maven 3.9.16, PostgreSQL 18.6, Flyway, JPA y Security.
Hibernate mantiene ddl-auto=validate. No reescribir migraciones aplicadas.

## Estado y documentación

- [Scrum y Product Backlog](docs/development/SCRUM.md)
- [Auditoría inicial](docs/development/AUDIT-2026-10-06.md)
- [Arquitectura](docs/architecture/ARCHITECTURE.md)
- [Decisión de seguridad](docs/decisions/ADR-006-security.md)
- [Flujos React y contratos](docs/api/SECURITY-FLOWS.md)
- [API de clientes](docs/api/CUSTOMERS.md)
- [Aceptación reproducible](docs/development/ACCEPTANCE.md)
- [Informe de aceptación técnica y pendientes actuales](docs/development/ACCEPTANCE-REPORT-2026-10-19.md)
- [Auditoría reproducible de dependencias](docs/security/DEPENDENCIES-2026-10-19.md)
- [Despliegue](docs/development/DEPLOYMENT.md)
- [OpenAPI exportado](docs/api/openapi.json)
- [Deuda técnica y módulos pendientes](docs/development/TECHNICAL-DEBT.md)
- [Certificación local controlada en Windows](docs/development/CERTIFICATION-WINDOWS.md)
- [Auditoría de certificación y backlog vigente](docs/development/AUDIT-2026-10-18.md)

Implementados: organización/seguridad, clientes, catálogo, inventario, proveedores,
compras/recepciones, cotizaciones/pedidos/ventas, pagos, reportes y facturas SRI domésticas
offline. Ver [flujos operativos](docs/api/ERP-FLOWS.md) y
[decisión SRI](docs/decisions/ADR-008-sri-offline.md). No existe homologación tributaria.

## Instalación desde cero (PowerShell)

Requisitos: Git, JDK 25, Docker Linux y acceso a Maven Central/Docker Hub.
Elegir proyecto y puertos nuevos para preservar cualquier instalación existente.

```powershell
$env:DB_USERNAME = 'facturacion_user'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password DB nuevo' -AsSecureString)).Password
$env:DB_PORT = '55432'
$env:APP_PORT = '18080'
$env:APP_BOOTSTRAP_ENABLED = 'true'
$env:APP_BOOTSTRAP_EMAIL = 'admin@example.test'
$env:APP_BOOTSTRAP_NAME = 'Administrador'
$env:APP_BOOTSTRAP_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password administrador (12 caracteres mínimo)' -AsSecureString)).Password
docker compose -p facturacion-nueva --profile app up --build -d
docker compose -p facturacion-nueva --profile app ps
Invoke-RestMethod http://localhost:18080/actuator/health
```

Tras el primer arranque correcto, retirar bootstrap:

```powershell
$env:APP_BOOTSTRAP_ENABLED = 'false'
Remove-Item Env:APP_BOOTSTRAP_PASSWORD
docker compose -p facturacion-nueva --profile app up -d backend
```

No ejecutar `down -v` sobre instalaciones con datos. Cambiar DB_PASSWORD no cambia
la contraseña de un volumen ya inicializado. Bases existentes requieren backup y revisión
previa de V4 (emails equivalentes) y V5 (asignaciones sin membresía).

Para Java fuera de Docker, levantar solo postgres y configurar:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:55432/facturacion_db'
.\mvnw.cmd spring-boot:run
```

## Pruebas

```powershell
.\mvnw.cmd clean test verify
.\scripts\acceptance.ps1
```

Testcontainers utiliza PostgreSQL 18.6 desechable; no necesita credenciales locales ni
utiliza datos de desarrollo. Docker es obligatorio, no se omiten tests si falta.
Linux: `./mvnw clean test verify`. Resultados en `target/surefire-reports` y cobertura HTML en
`target/site/jacoco/index.html`. El Dockerfile empaqueta sin ejecutar tests: ejecutar la
suite por separado antes de construir/desplegar.

## API

Base `/api/v1`. OpenAPI `/v3/api-docs`. Swagger `/swagger-ui/index.html`.
Authorization: Bearer accessToken.

- POST /auth/login, /auth/refresh, /auth/logout.
- GET /me/companies: empresas y permisos activos.
- POST /companies; GET /companies/{companyId}.
- POST y GET /companies/{companyId}/branches.
- POST /users: miembro nuevo sin permisos iniciales.
- PUT /companies/{company}/members/{user}/roles: rol contextual.
- POST/GET /companies/{company}/customers y GET/PUT /companies/{company}/customers/{id}.
- Catálogo `/companies/{company}/catalog`, inventario `/inventory`, proveedores `/suppliers`.
- Documentos `/documents`: PURCHASE/QUOTE/ORDER/SALE, confirmación, recepción y conversión.
- Pagos `/payments`, reportes `/reports`, facturación `/sri`; ver contratos operativos.
- Diagnósticos SRI `/sri/invoices/{id}/processing` y `/attempts`: lectura autorizada
  por empresa/sucursal, sin transmitir al SRI ni exponer cuerpos SOAP.
- Sesiones `/me/sessions` y cambio de contraseña `/me/password`.

Bootstrap crea solo la primera identidad. Al crear su empresa recibe COMPANY_ADMIN.
Usuarios existentes no reciben privilegios contextuales automáticamente.

## Variables

| Variable | Uso / predeterminado |
|---|---|
| DB_URL | JDBC; localhost:5432/facturacion_db; Compose usa postgres |
| DB_USERNAME / DB_PASSWORD | Obligatorias, sin secretos por defecto |
| DB_NAME | Compose: facturacion_db |
| DB_PORT | Puerto local PostgreSQL: 5432 |
| APP_PORT | Puerto local backend Compose: 8080 |
| APP_CORS_ALLOWED_ORIGINS | Orígenes exactos separados por coma; vacío |
| APP_BOOTSTRAP_ENABLED | false; solo una vez, sin usuarios existentes |
| APP_BOOTSTRAP_EMAIL / NAME / PASSWORD | Identidad inicial; retirar password después |
| SRI_ENCRYPTION_KEY | 32 bytes aleatorios en Base64; obligatoria para guardar/usar PKCS12 |
| SRI_NETWORK_ENABLED | false; habilita llamadas oficiales solo al activarlo |
| SRI_PRODUCTION_ENABLED | false; barrera adicional de producción |
| SRI_WORKER_ENABLED | false; procesa reintentos de facturas ya iniciadas |
| SRI_RETRY_DELAY_SECONDS | 60; espera entre recepción y autorización/reintentos |

Producción requiere TLS, secretos administrados, backup/restauración y monitoreo,
además de pruebas oficiales SRI con datos/certificado del emisor. El adaptador inicial
solo genera facturas domésticas con IVA explícito; no simula regímenes especiales.
No almacenar certificados, passwords ni tokens en Git o logs.

Desde V19, configurar explícitamente el perfil fiscal soportado y su vigencia antes
de emitir nuevas facturas. Las configuraciones antiguas no se completan por inferencia.
Ver [compatibilidad del contrato](docs/development/FISCAL-PROFILE-2026-10-19.md).
