# Arquitectura del Backend

## Actualización 2026-10-06

La sección histórica de seguridad al final de este documento queda sustituida por
[ADR-006](../decisions/ADR-006-security.md). HTTP Basic y acceso anónimo empresarial
se han retirado. Sesiones opacas revocables, permisos contextualizados y comprobación
de membresía en servicios. Ningún companyId de cliente autoriza por sí mismo.
Las pruebas se ejecutan contra PostgreSQL desechable con Testcontainers.
El estado de módulos pendientes se registra en Scrum, no en declaraciones de intención.

## Objetivo

Backend ERP multiempresa y multisucursal para Ecuador, organizado por dominios funcionales y con separación clara entre API, aplicación, dominio e infraestructura.

## Principios

1. **Multiempresa por diseño.** Toda entidad empresarial deberá estar asociada a una empresa cuando corresponda.
2. **Multisucursal.** Las operaciones que dependan de establecimiento/sucursal deberán conservar ese contexto.
3. **Aislamiento.** Los servicios y repositorios no deben permitir consultas fuera del contexto autorizado.
4. **Migraciones versionadas.** Todo cambio estructural usa Flyway.
5. **UUID como identificador técnico.** Se evita exponer IDs secuenciales como identificadores públicos.
6. **UTC en persistencia.** Las marcas de tiempo se almacenan en UTC.
7. **API consistente.** Errores y respuestas siguen un contrato común.
8. **Auditoría progresiva.** Las operaciones críticas incorporarán created/updated metadata y posteriormente trazabilidad de actor.

## Estructura de paquetes

```text
ec.com.prograwebs.facturacion
├── common
│   ├── api
│   ├── exception
│   └── persistence
├── company
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── security
└── FacturacionBackendApplication
```

Cada nuevo módulo funcional seguirá esta misma separación.

## Capas

```text
Controller/API
      |
      v
Application Service
      |
      v
Domain
      |
      v
Repository / Infrastructure
      |
      v
PostgreSQL
```

Los controllers no contienen reglas de negocio. Los services coordinan casos de uso. Las entidades representan estado y reglas propias del dominio. Los repositories abstraen persistencia.

## Primer dominio: Company y Branch

- `Company` representa la empresa legal que utiliza el ERP.
- `Branch` representa una sucursal/establecimiento perteneciente a una empresa.
- Una empresa puede tener múltiples sucursales.
- El RUC identifica la empresa en el ámbito ecuatoriano y será único.
- El código de sucursal será único dentro de una empresa.

## Multiempresa

En la primera implementación el contexto empresarial se obtiene de la entidad solicitada y de las relaciones persistidas. Cuando exista autenticación multiempresa, el contexto deberá derivarse exclusivamente de las empresas autorizadas al usuario y no de un identificador enviado por el cliente sin validación.

## Base de datos

El esquema principal es `app`. Hibernate utiliza `ddl-auto=validate`; por tanto, Hibernate no crea ni modifica tablas.

Flyway es la única fuente de cambios estructurales versionados.

## API versionada

Los endpoints públicos de negocio comienzan en:

`/api/v1`

Los contratos deberán documentarse en `docs/api`.

## Seguridad

Spring Security se conserva como base de autenticación y autorización.

La primera iteración incorpora:

- usuarios persistidos en PostgreSQL;
- email único como identificador de autenticación;
- contraseñas almacenadas mediante BCrypt;
- asociación explícita usuario-empresa;
- modelo inicial de roles y permisos;
- asociación usuario-sucursal;
- HTTP Basic para desarrollo inicial.

El endpoint de creación inicial de usuarios permanece abierto durante esta etapa para permitir bootstrap local. Esta excepción deberá eliminarse cuando exista un flujo de administración autenticado.

La autorización multiempresa definitiva deberá derivar el contexto exclusivamente de las asociaciones persistidas del usuario. Un `companyId` enviado por el cliente nunca será suficiente por sí solo para autorizar acceso a datos empresariales.

## Decisiones relacionadas

Las decisiones importantes se registran en `docs/decisions/ADR.md`.
