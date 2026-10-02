# Scrum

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
- [ ] Diseñar User
- [ ] Diseñar Role
- [ ] Diseñar Permission
- [ ] Diseñar relación usuario-empresa
- [ ] Diseñar relación usuario-sucursal
- [x] Crear migraciones de Company y Branch
- [x] Crear entidades Company y Branch
- [x] Crear repositories de Company y Branch
- [x] Crear service de Company y Branch
- [x] Crear DTOs de Company y Branch
- [x] Crear controllers iniciales
- [ ] Crear pruebas automatizadas de dominio/API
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
