# Contrato de identidad para React

1. POST /api/v1/auth/login: `{ "email": "...", "password": "..." }`.
2. Respuesta: accessToken, refreshToken, tokenType=Bearer, expiresIn en segundos.
3. Guardar tokens en memoria; adjuntar Authorization: Bearer a peticiones de negocio.
4. GET /api/v1/me/companies devuelve `{id,legalName,permissions}` por empresa activa.
5. La selección de empresa en UI no autoriza: el backend vuelve a verificar cada operación.
6. POST /api/v1/auth/refresh: `{ "refreshToken": "..." }`; reemplazar ambos tokens.
   Serializar renovaciones. Repetir un refresh consumido revoca la sesión completa.
7. POST /api/v1/auth/logout con Bearer revoca la sesión actual, 204.
8. 401 requiere login; 403 carece de permiso; 404 no existe o no es visible.

Sin cookies ni localStorage. Un reload exige login. CORS solo para orígenes configurados.
HTTPS obligatorio fuera de localhost. Solo respuestas de autenticación entregan tokens.

## Administración

POST /api/v1/companies: `{ruc,legalName,tradeName}`; creador recibe administración contextual.
RUC solo valida formato de 13 dígitos, no validez tributaria oficial.
POST /api/v1/users: `{email,password,fullName,companyId}` requiere user:manage;
crea usuario miembro sin permisos iniciales.
PUT /api/v1/companies/{company}/members/{user}/roles: `{roleCode:"COMPANY_ADMIN"}`.
Solo admite miembros de esa empresa y permisos que el actor ya tenga.
DELETE en `/api/v1/companies/{company}/members/{user}/roles/{code}` revoca el rol,
excepto el último administrador activo (409). La autorización se revalida tras el bloqueo.
PUT en `/api/v1/companies/{company}/members/{user}/branches/{branch}` asigna sucursal
solo si miembro y sucursal pertenecen a la empresa.
GET en `/api/v1/companies/{company}/members` requiere user:manage. GET `/audit` requiere audit:read; filtra eventos por sucursales asignadas salvo branch:all.
Estos listados y GET de branches usan `{content,page,size,totalElements}`;
page inicia en 0, size predeterminado 20, máximo 100. Orden estable por email/código/fecha.

Permisos: company:read, branch:read, branch:write, user:manage.
branch:read autoriza el directorio de sucursales de la empresa. user_branches aplica
restricciones operativas en inventario, documentos, pagos, reportes y SRI. Recuperación por correo pendiente.

## OpenAPI

GET /v3/api-docs y /swagger-ui/index.html públicos, sin datos empresariales.
Springdoc 3.1.1 según [compatibilidad oficial](https://springdoc.org/).
Los errores de autenticación y autorización usan el mismo ApiError que los servicios.

## Cuenta, roles e invitaciones

GET `/api/v1/me/sessions` lista sesiones propias; DELETE en esa ruta revoca todas,
o DELETE `/{id}` una sesión propia. PUT `/api/v1/me/password` recibe
`{currentPassword,newPassword}` y revoca todas las sesiones; volver al login tras 204.
GET `/api/v1/companies/{company}/roles` devuelve plantillas y permisos disponibles.
Las asignaciones son por empresa; los roles operativos requieren asignación de sucursal.
DELETE `/companies/{company}/members/{user}/branches/{branch}` retira la asignación;
DELETE `/companies/{company}/members/{user}` retira membresía, preservando el último administrador.
Estas rutas abreviadas mantienen el prefijo `/api/v1`.

POST `/companies/{company}/invitations` recibe `{email}`. El destinatario autenticado
consulta GET `/me/invitations` y acepta con POST `/me/invitations/{id}/accept`.
La invitación vence en siete días y no concede roles. No se envían correos automáticamente.
DELETE `/companies/{company}/invitations/{id}` revoca la invitación. Una invitación
consumida no restaura una membresía retirada.

## Estado organizativo

PUT `/companies/{company}` y `/companies/{company}/branches/{branch}` requieren versión
optimista y campos definidos en OpenAPI. GET `/companies/{company}/settings` permite
administrar/reactivar la empresa inactiva con company:write; operaciones de negocio
requieren empresa y sucursal activas. RUC y código de sucursal son inmutables.
