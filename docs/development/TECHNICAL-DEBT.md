# Deuda técnica y riesgos — 2026-10-07

Los módulos básicos de catálogo, inventario, compras, comercial, pagos, reportes y factura
SRI doméstica ya están implementados. Esta lista sustituye el inventario de módulos ausentes
del informe parcial. No equivale a autorización de operación productiva.

## Dependencias externas reales

- Pruebas oficiales SRI con emisor habilitado, certificado legítimo y datos tributarios reales.
- Régimen declarado por el propietario: general, sin contribuyente especial ni agente
  de retención. Falta contraste local con registro vigente y RUC del proveedor del software.
- Aprovisionamiento estable de secretos, TLS, DNS, respaldos y políticas de recuperación.
- Retención legal/operativa de documentos, auditoría y datos personales; no se borraron datos
  de instalaciones existentes ni se impuso una política de purga sin decisión del responsable.

## Límites funcionales explícitos

- SRI inicial: factura doméstica con IVA. ICE/IRBPNR, exportación, reembolsos, RIMPE, retenciones,
  notas de crédito/débito y anulación tributaria requieren adaptadores/reglas adicionales.
  No se simulan ni se generan documentos silenciosamente incorrectos.
- Ventas confirmadas y compras recibidas no se cancelan borrando stock/deuda. Las devoluciones
  y compensaciones tributarias se implementarán con sus documentos específicos.
- Reportes son operativos: compras representa importe ordenado confirmado y stock es actual.
  No se implementó contabilidad general, conciliación bancaria ni cierre fiscal.
- RIDE HTML y PDF servidor para certificación; falta evaluación oficial del formato con
  el emisor. PDF no habilita otros regímenes ni producción.
- Las direcciones adicionales no sustituyen automáticamente la dirección fiscal del cliente.
- Roles son plantillas globales inmutables mediante API, asignadas por empresa. No existe edición
  libre de plantillas globales por clientes; se evita alterar permisos de otras empresas.

## Endurecimiento operativo antes de comercializar

- Configurar límites por IP/volumen en el ingreso. Ya existen límites persistentes de login por
  identidad, pero no una política distribuida frente a ataques de muchas identidades.
- MFA y recuperación de contraseña por correo no forman parte de este corte. Cambio de
  contraseña autenticado, sesiones visibles/revocables e invitaciones con aceptación sí existen.
- Separar credenciales de migración/runtime en despliegue y aplicar mínimos privilegios.
- Restore automatizado sintético verificado (2026-10-19); falta ensayo operativo con un respaldo completo de instalación y recuperación externa de clave maestra.
- Definir retención/limpieza de sesiones vencidas, operation_keys, intentos SRI y auditoría;
  la implementación conserva historial. Medir crecimiento y planificar particiones/archivado.
- Medir carga real, latencia y dimensionamiento. Consultas tienen índices, límites y paginación,
  pero no se realizó una certificación de capacidad para un número determinado de empresas.
- El procesamiento SRI mantiene bloqueo de una factura durante SOAP; para alto volumen migrar
  a leases/worker dedicado. Timeouts acotados y reintentos con SKIP LOCKED están implementados.
- Renovación/rotación de clave maestra requiere reenrolar certificados o una migración segura;
  no hay consola de rotación automática. No perder la clave externa.
- Notificaciones por correo, recuperación no autenticada y alertas operativas necesitan un canal
  confiable adicional; no se enviaron mensajes ni se incorporaron credenciales de un proveedor.
- Completar revisión independiente de seguridad y dependencias antes de operar datos reales.
  Una suite verde y cobertura no prueban ausencia de vulnerabilidades.

## Incidente del entorno de pruebas

Una ejecución en Temurin 25.0.4.1 para Windows se interrumpió por EXCEPTION_ACCESS_VIOLATION
nativo en jvm.dll, hilo G1. La repetición completa pasó 101 pruebas sin cambiar colector, stack,
ni omitir pruebas. La causa del fallo nativo no está determinada. El diagnóstico local se conserva
como log ignorado; vigilar recurrencia y validar el JDK de la plataforma de despliegue.

## Migraciones de instalaciones existentes

V1–V7 se conservaron. Hay prueba de actualización V7 -> V20 con datos preservados y validación
Flyway. Para instalaciones anteriores revisar MIGRATION-PREFLIGHT; inconsistencias históricas
no se corrigen concediendo permisos o borrando datos automáticamente.

