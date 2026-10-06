# Aceptación reproducible

Aceptación parcial del bloque correctivo; no entrega integral del ERP.

## Automatizada

1. Docker Desktop con motor Linux y JDK 25.
2. En raíz: `.\mvnw.cmd clean test` (Linux: `./mvnw clean test`).
3. Exigir exit code 0, cero fallos/errores/omitidas en `target/surefire-reports`.
4. Cobertura: `target/site/jacoco/index.html`. JaCoCo 0.8.14 soporta Java 25:
   [historial oficial](https://www.jacoco.org/jacoco/trunk/doc/changes.html).
5. `.\mvnw.cmd verify` debe empaquetar sin omitir pruebas.

Testcontainers inicia PostgreSQL 18.6 vacío. Flyway aplica todas las migraciones;
Hibernate valida entidades. No se utilizan credenciales ni datos de desarrollo.

## Manual sobre una instalación nueva

1. Seguir README con proyecto Compose/puertos nuevos; health debe ser UP.
2. Retirar bootstrap/password del entorno y reiniciar backend.
3. Abrir Swagger, login con usuario inicial, autorizar con accessToken.
4. Crear empresa A y consultar /me/companies.
5. Crear sucursal 001 de A; repetir código: 409.
6. Crear usuario B en A. Login B, consultar A: 403 (sin permiso).
7. Como B crear empresa B; recibe administración solo en B.
8. Como usuario inicial consultar B, listar/crear sucursales y crear usuario en B: 404.
9. Como usuario inicial asignar COMPANY_ADMIN a B en A; B ahora puede acceder A y B.
10. Renovar sesión; access anterior: 401. Reusar refresh anterior: 401 y revoca nuevo access.
11. Login y logout; reutilizar access: 401. Anónimo y HTTP Basic: 401.
12. Comprobar ausencia de password_hash, certificados y secretos en JSON/logs.

Automatización de este recorrido sobre una instalación desechable:
`powershell -NoProfile -File scripts/acceptance.ps1`.
Construye imagen, crea proyecto Compose de nombre aleatorio y elimina solo los recursos
de ese proyecto al terminar. No usar sus credenciales efímeras para desarrollo.

## Pendiente integral

Administración completa, auditoría de cambios, paginación, límites de intentos, módulos ERP,
reportes, SRI real y pruebas oficiales. No se afirma homologación ni autorización SRI.
