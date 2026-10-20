# Modelo de datos vigente

Esquema app, identificadores UUID, timestamps TIMESTAMPTZ y conexión Hibernate en UTC.
V1–V3 originales conservadas. Nuevas migraciones:

| Migración | Tablas / integridad |
|---|---|
| V4 | company_user_roles con FK a user_companies; índice único lower(trim(email)); auth_sessions; refresh_tokens; audit_events |
| V5 | user_branches.company_id, FK (branch_id,company_id) y (user_id,company_id) |
| V6 | login_attempts: hash de identidad, contador y expiración |
| V7 | customers: unicidad contextual de identificación, FK a empresa, versión optimista y permisos customer:read/write |
| V8 | Catálogo, vigencias tributarias, precios históricos, permisos operativos, auditoría con sucursal y detalles |
| V9 | Almacenes, stock, ledger e idempotencia |
| V10 | Proveedores, documentos comerciales, líneas y recepciones con FKs empresariales |
| V11 | Métodos de pago y pagos/reversos; control de saldo |
| V12 | Configuración/certificados cifrados SRI, secuenciales, XML e intentos |
| V13–V16 | Roles operativos, invitaciones, direcciones y auditor según las migraciones versionadas |
| V17 | Actor/fecha de inicio SRI, número/fecha de autorización e índice de reintentos iniciados |
| V18 | Índice empresarial del historial de intentos SRI por factura e identificador descendente |
| V19 | Perfil fiscal explícito e intervalo declarado en configuración SRI; históricos sin perfil inferido |
| V20 | Permiso sri:configure para administración fiscal/certificado, asignado solo a COMPANY_ADMIN |

```mermaid
erDiagram
    users ||--o{ user_companies : belongs
    companies ||--o{ user_companies : members
    companies ||--o{ branches : owns
    user_companies ||--o{ company_user_roles : grants
    roles ||--o{ company_user_roles : template
    roles ||--o{ role_permissions : permits
    permissions ||--o{ role_permissions : permission
    user_companies ||--o{ user_branches : scopes
    branches ||--o{ user_branches : assigns
    users ||--o{ auth_sessions : authenticates
    auth_sessions ||--o{ refresh_tokens : rotates
    companies ||--o{ audit_events : records
```

user_roles legacy permanece, sin efecto de autorización. No se migra a privilegios globales.
IDs de asociaciones JPA: records @Embeddable, Serializable y columnas explícitas.
V4 rechaza emails equivalentes preexistentes; V5 rechaza membresías inconsistentes.
No se corrigen esas inconsistencias concediendo permisos o borrando datos automáticamente.

Índices: empresa/código sucursal, membresía por empresa, roles por empresa, sesiones por
usuario/hash, refresh por sesión, auditoría por empresa/fecha e intentos por expiración.
Auditoría registra actor/empresa/operación/entidad/fecha y, desde V8, sucursal y detalles
JSON para nuevas operaciones sensibles. No se inventan detalles para eventos históricos.
Stock se bloquea por almacén/producto; documentos y pagos por documento; numeración SRI
por empresa/sucursal/ambiente/punto. Los snapshots no siguen cambios posteriores del catálogo.
