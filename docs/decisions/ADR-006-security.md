# ADR-006 — Identidad y autorización contextual

Estado: aceptada para el sprint correctivo, 2026-10-06.

## Decisión

Identidad global por email normalizado con Locale.ROOT. Password BCrypt, entre 12 caracteres
y 72 bytes UTF-8 al crear. Usuario inactivo no autentica ni conserva acceso con sesiones previas.

Roles como catálogo global de plantillas, permisos globales; asignaciones exclusivamente
en `(user_id, company_id, role_id)`. Una asignación requiere membresía por FK. La tabla
legacy `user_roles` se conserva para revisión manual y NO otorga permisos.
El creador autenticado de una empresa recibe administración únicamente en esa empresa.
Los nuevos usuarios creados por un administrador reciben membresía sin permisos por defecto.

Los servicios autorizan identidad -> membresía activa -> permiso contextual antes de leer
o escribir. Empresa ajena/inactiva responde 404, miembro sin permiso 403, anónimo 401.
Esto no sustituye filtros por empresa en los próximos módulos ni prueba su aislamiento futuro.

## Tokens para SPA

Se eligen tokens opacos aleatorios de 256 bits frente a JWT: este despliegue utiliza una DB
central y necesita revocación inmediata. Cada petición consulta sesión y estado del usuario.
DB almacena SHA-256, nunca tokens en claro. Access: 10 minutos; refresh: máximo absoluto de
7 días, rotación por uso. Renovar invalida el access anterior. Reutilizar cualquier refresh
consumido revoca toda la familia. SELECT FOR UPDATE serializa renovaciones concurrentes.
La revocación por replay confirma su transacción aunque la respuesta sea 401.

Authorization: Bearer, sin cookies de autenticación, sin HTTP Basic y sin sesión HTTP.
CSRF se desactiva porque el navegador no adjunta automáticamente esta credencial.
CORS requiere lista explícita; no admite credenciales ni wildcard por defecto.
React debe guardar tokens en memoria, serializar refresh y volver a login tras cerrar la
página o perder tokens. No usar localStorage. TLS obligatorio en despliegue.

## Bootstrap y migraciones

Bootstrap opt-in mediante variables APP_BOOTSTRAP_*, solo con tabla de usuarios vacía;
bloqueo transaccional PostgreSQL evita dos inicializaciones. No hay registro público.
Desactivar bootstrap y retirar password del entorno después de crear la identidad inicial.
En una instalación existente se usa la identidad ya registrada; no reiniciar ni borrar datos.

V4 puede fallar ante emails equivalentes preexistentes. V5 puede fallar ante sucursales
asignadas sin membresía. Esto es intencional: remediación revisada, sin borrado ni concesión
automática de permisos. Conservar backup y resolver conflictos antes del despliegue.

## Consecuencias / deuda

Consulta DB por petición; limpieza periódica de sesiones expiradas pendiente. Login limita
a 10 intentos fallidos por identidad en 15 minutos, persistidos en PostgreSQL y compartidos
entre instancias; éxito reinicia el contador. Se necesita además limitación por IP/proxy
para ataques distribuidos y controlar el crecimiento de identidades inexistentes.
Falta recuperación de contraseña, MFA, gestión completa del catálogo de
roles y pruebas de carga. No se presenta esta primera base como seguridad de producción terminada.
