# Arquitectura del Backend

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

Durante el desarrollo inicial se conserva Spring Security. La autenticación definitiva, usuarios, roles, permisos y selección de empresa serán implementados antes de exponer operaciones empresariales a usuarios finales.

## Decisiones relacionadas

Las decisiones importantes se registran en `docs/decisions/ADR.md`.
