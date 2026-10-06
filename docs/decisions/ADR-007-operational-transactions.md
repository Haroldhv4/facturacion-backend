# ADR-007 — Persistencia de operaciones ERP

Los dominios existentes conservan JPA. Catálogo y operaciones contables de inventario,
documentos y pagos usan repositories JDBC explícitos dentro de transacciones Spring,
compartiendo el mismo DataSource y gestor transaccional. Esto permite expresar bloqueos,
actualizaciones condicionales y SQL PostgreSQL sin ocultar sus garantías.

Nunca se interpola un identificador del cliente en SQL. Los nombres de tablas dinámicos
se limitan a enums internos cerrados. Los valores se enlazan como parámetros. Los controllers
solo validan y delegan; los servicios autorizan y coordinan; repositorios persisten.

Identificadores principales UUID, FKs compuestas empresa/recurso y cantidades NUMERIC.
Documentos confirmados conservarán snapshots de precio e impuesto, sin recalcular historia
cuando se modifica el catálogo. No se precargan tarifas tributarias sin una fuente verificada.
Los códigos y porcentajes configurados deben validarse para el caso de uso SRI antes de emitir.
