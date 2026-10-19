# Arquitectura del Backend

## Actualización 2026-10-06

La sección histórica de seguridad al final de este documento queda sustituida por
[ADR-006](../decisions/ADR-006-security.md). HTTP Basic y acceso anónimo empresarial
se han retirado. Sesiones opacas revocables, permisos contextualizados y comprobación
de membresía en servicios. Ningún companyId de cliente autoriza por sí mismo.
Las pruebas se ejecutan contra PostgreSQL desechable con Testcontainers.
El estado de módulos pendientes se registra en Scrum, no en declaraciones de intención.

Dominios operativos implementados: catalog, inventory, purchase, commercial, payment,
sri y report. API -> application -> repositorios JDBC transaccionales para controles
atómicos; JPA permanece en organización/identidad/clientes. Flyway es la única fuente
de esquema. Ver [ADR-007](../decisions/ADR-007-operational-transactions.md) y
[ADR-008](../decisions/ADR-008-sri-offline.md). Los controllers solo adaptan HTTP;
los casos de uso autorizan empresa/sucursal y coordinan reglas/persistencia/auditoría.

SRI separa generación XML, firma, gateway SOAP, cifrado y RIDE mediante componentes
específicos. Los reintentos usan una cola persistida y SKIP LOCKED. Red de SRI y worker
desactivados por defecto. Las pruebas no acceden al SRI real.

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

El contexto empresarial se valida contra el UUID del usuario autenticado, su membresía
activa y sus permisos para esa empresa, antes de consultar o modificar datos. Los clientes
se buscan por id y companyId conjuntamente, incluso si el actor pertenece a varias empresas.

## Base de datos

El esquema principal es `app`. Hibernate utiliza `ddl-auto=validate`; por tanto, Hibernate no crea ni modifica tablas.

Flyway es la única fuente de cambios estructurales versionados.

## API versionada

Los endpoints públicos de negocio comienzan en:

`/api/v1`

Los contratos deberán documentarse en `docs/api`.

## Seguridad

Spring Security se conserva como base de autenticación y autorización.

La implementación vigente incorpora:

- usuarios persistidos en PostgreSQL;
- email único como identificador de autenticación;
- contraseñas almacenadas mediante BCrypt;
- asociación explícita usuario-empresa;
- modelo inicial de roles y permisos;
- asociación usuario-sucursal con integridad empresarial en PostgreSQL;
- tokens opacos de acceso/renovación con hashes en DB, rotación y revocación;
- permisos de roles asignados por empresa y protección contra escalamiento;
- límites persistentes de login y errores de autenticación uniformes.

No hay creación anónima de usuarios. Bootstrap es opt-in por configuración, solo en base
sin usuarios. La administración requiere user:manage dentro de la empresa autorizada.

Un `companyId` recibido del cliente nunca basta para autorizar datos empresariales.
Las pruebas actuales cubren además catálogo, inventario, compras, comercial, pagos,
reportes y facturación doméstica SRI. Cada consulta de factura y de su historial exige
permiso empresarial y acceso a sucursal. Ver DATA-MODEL.md, ADR-006, ADR-007,
ADR-008 y los incrementos recientes enlazados desde development/SCRUM.md.
La cobertura local no sustituye la certificación oficial ni una evaluación de producción.

## Decisiones relacionadas

Las decisiones importantes se registran en `docs/decisions/ADR.md`.
