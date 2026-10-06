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

Permisos: company:read, branch:read, branch:write, user:manage.
branch:read autoriza el directorio de sucursales de la empresa. user_branches prepara
restricciones operativas futuras. Revocación, invitación y recuperación de passwords pendientes.

## OpenAPI

GET /v3/api-docs y /swagger-ui/index.html públicos, sin datos empresariales.
Springdoc 3.1.1 según [compatibilidad oficial](https://springdoc.org/).
Los errores del filtro de seguridad todavía pueden usar el formato del contenedor:
pendiente unificación con ApiError antes de aceptación integral.
