# Architecture Decision Records

- [ADR-006 — Identidad, sesiones y autorización contextual](ADR-006-security.md)

## ADR-001 — Arquitectura modular orientada al dominio

**Estado:** Aceptada

Se utilizará una organización por dominio funcional con separación API, aplicación, dominio e infraestructura.

**Motivo:** el ERP crecerá con múltiples módulos y se necesita evitar un paquete global de controllers/services/repositories difícil de mantener.

## ADR-002 — PostgreSQL + Flyway como fuente de esquema

**Estado:** Aceptada

PostgreSQL será la base de datos principal y Flyway gestionará todas las modificaciones estructurales.

**Motivo:** las migraciones deben ser reproducibles entre desarrollo, pruebas y producción.

## ADR-003 — UUID para identificadores públicos

**Estado:** Aceptada

Las entidades principales utilizarán UUID como identificador técnico.

**Motivo:** evita exponer secuencias predecibles y facilita generación distribuida de identificadores.

## ADR-004 — Contexto multiempresa obligatorio

**Estado:** Aceptada

Las entidades empresariales deberán conservar una relación explícita con `company` cuando el dominio lo requiera.

**Motivo:** el aislamiento entre empresas es un requisito fundamental del ERP.

## ADR-005 — API bajo /api/v1

**Estado:** Aceptada

Las APIs de negocio se versionarán mediante el prefijo `/api/v1`.

**Motivo:** permite evolucionar contratos sin romper inmediatamente clientes existentes.
