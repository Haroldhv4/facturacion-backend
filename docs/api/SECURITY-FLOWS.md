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
GET en `/api/v1/companies/{company}/members` y `/audit` requiere user:manage.
Estos listados y GET de branches usan `{content,page,size,totalElements}`;
page inicia en 0, size predeterminado 20, máximo 100. Orden estable por email/código/fecha.

Permisos: company:read, branch:read, branch:write, user:manage.
branch:read autoriza el directorio de sucursales de la empresa. user_branches prepara
restricciones operativas futuras. Invitación y recuperación de passwords pendientes.

## OpenAPI

GET /v3/api-docs y /swagger-ui/index.html públicos, sin datos empresariales.
Springdoc 3.1.1 según [compatibilidad oficial](https://springdoc.org/).
Los errores de autenticación y autorización usan el mismo ApiError que los servicios.
