# Deuda y riesgos pendientes — 2026-10-06

## Impiden declarar el ERP terminado

- Productos/servicios, categorías, unidades, precios e impuestos configurables.
- Proveedores, compras/recepción/costos, inventario/almacenes/kardex y concurrencia de stock.
- Cotizaciones, pedidos, ventas, conversiones, pagos parciales y saldos.
- Reportes y métricas; SRI ejecutable completo (actualmente solo diseño y fuentes).
- Administración completa de empresas/sucursales: modificación/estado y filtros avanzados.
- Administración de catálogo de roles/permisos, invitaciones y membresías de identidades
  existentes; recuperación de password y ciclo de vida de usuarios.
- Clientes: múltiples direcciones, reglas por tipo de contribuyente y confirmación oficial.
- Auditoría de cambios antes/después y sucursal, eventos de seguridad y retención inmutable.

## Endurecimiento antes de producción

- TLS y límites por IP en ingreso; login tiene límite por identidad, pero falta defensa
  frente a muchas identidades distintas y renovación masiva. Evitar confianza en X-Forwarded-For.
- Limpieza programada de sesiones y contadores vencidos, retención y observabilidad.
- Secret manager, separar credenciales de migración y runtime, privilegios mínimos en DB.
- Backup/restauración probados, políticas de continuidad, métricas, alertas y pruebas de carga.
- MFA opcional y sesiones visibles/revocación de todas las sesiones por usuario.
- Cobertura aún parcial: no equivale a prueba de ausencia de vulnerabilidades.
- La suite usa fixtures PostgreSQL y pruebas HTTP; no hay aún pruebas de aceptación de
  módulos ausentes ni análisis completo de dependencias/CVE.
- Algunos DTOs de contexto/administración están definidos en infraestructura; trasladarlos
  a contratos de aplicación al extender el módulo, sin exponer entidades JPA.

## Migración de instalaciones existentes

Emails equivalentes y asignaciones históricas inválidas pueden impedir V4/V5. Ver
[preflight](MIGRATION-PREFLIGHT.md). Los roles globales históricos no se convierten
automáticamente en permisos empresariales. Requieren revisión administrativa explícita.
La base local original no se actualizó con las nuevas migraciones durante esta intervención.

## Dependencias externas reales

Validación oficial SRI requiere emisor habilitado y certificado válido proporcionado de forma
segura; datos tributarios reales del emisor y del proveedor de software deben confirmarse.
No hay credenciales o certificados reales en Git ni envíos a producción.
Estas dependencias NO bloquean desarrollar los módulos locales pendientes; siguen siendo
trabajo no realizado, no bloqueos externos.
