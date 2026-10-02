# Facturación Electrónica Backend

Backend del sistema ERP multiempresa y multisucursal para Ecuador.

## Descripción

Plataforma backend para gestión empresarial y facturación electrónica orientada al mercado ecuatoriano.

El sistema está diseñado desde el inicio como:

- Multiempresa.
- Multisucursal.
- Modular.
- Seguro.
- Auditable.
- API REST.
- Integrable con frontend React.
- Preparado para integración con servicios de facturación electrónica del SRI.

## Stack

- Java 25
- Spring Boot 4.1.1
- Spring Web MVC
- Spring Data JPA
- Spring Security
- Bean Validation
- PostgreSQL 18
- Flyway
- Maven
- Docker / Docker Compose
- Actuator

## Arquitectura

La arquitectura está organizada por dominios con separación conceptual entre API, aplicación, dominio e infraestructura.

Documentación:

- [Arquitectura](docs/architecture/ARCHITECTURE.md)
- [Decisiones arquitectónicas](docs/decisions/ADR.md)
- [Convenciones API](docs/api/API-CONVENTIONS.md)
- [Seguimiento Scrum](docs/development/SCRUM.md)

## Base de datos

PostgreSQL es la base de datos principal.

Hibernate utiliza `ddl-auto=validate`. Las modificaciones estructurales se realizan exclusivamente mediante migraciones Flyway ubicadas en:

`src/main/resources/db/migration`

## API inicial

Base URL local:

`http://localhost:8080`

### Actuator

- `GET /actuator/health`
- `GET /actuator/info`

### Empresas

- `POST /api/v1/companies`
- `GET /api/v1/companies/{companyId}`

### Sucursales

- `POST /api/v1/companies/{companyId}/branches`
- `GET /api/v1/companies/{companyId}/branches`

La autenticación y autorización definitiva de las operaciones empresariales se implementarán durante el Sprint 1.

## Desarrollo local

Iniciar PostgreSQL:

```powershell
docker compose up -d
```

Verificar:

```powershell
docker compose ps
```

Ejecutar el backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Ejecutar pruebas:

```powershell
.\mvnw.cmd test
```

## Estado del proyecto

### Sprint 0 — Configuración técnica

**COMPLETADO**

Se validó el entorno Java/Maven, Spring Boot, PostgreSQL, Docker, Flyway, JPA, Security, Actuator, compilación, pruebas y conexión con PostgreSQL.

### Sprint 1 — Fundaciones del backend

**EN PROGRESO**

Actualmente se está implementando la primera base empresarial:

- Company.
- Branch.
- UUID.
- Migraciones Flyway.
- Repositories.
- Services.
- DTOs.
- Controllers.
- Manejo inicial de errores.
- Convenciones API.

Pendientes principales:

- Usuarios.
- Roles.
- Permisos.
- Relaciones usuario-empresa/sucursal.
- Aislamiento empresarial basado en identidad autenticada.
- Pruebas automatizadas de los casos de uso.
- Contrato completo para frontend.

## Regla de desarrollo

No realizar cambios estructurales de base de datos directamente en PostgreSQL. Todo cambio debe existir primero como migración Flyway versionada.

No utilizar credenciales generadas por defecto de Spring Security en producción.
