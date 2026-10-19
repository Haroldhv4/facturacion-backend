# Despliegue y operación

Java 25, PostgreSQL 18.6, imagen con usuario 10001. Instalación desde cero:
[README](../../README.md) y [ACCEPTANCE](ACCEPTANCE.md). Variables completas en README y
`.env.example`. Este procedimiento no se ejecutó sobre producción.

## Requisitos de despliegue

- Suministrar DB_USERNAME/DB_PASSWORD fuera de Git; bootstrap solo para la primera identidad.
- Mantener Hibernate ddl-auto=validate. Flyway aplica migraciones al inicio; no editar migraciones aplicadas (V1–V17).
- Publicar mediante ingreso HTTPS y orígenes CORS explícitos. Compose liga puertos a loopback.
- Restringir acceso a PostgreSQL, certificados, clave maestra y respaldos; evitar imprimir entorno.
- Definir límites por IP/volumen, métricas, alarmas y retención acordes con la operación.
- Para SRI: certificado legítimo y clave AES externa estable; primero ambiente de pruebas.
  SRI_PRODUCTION_ENABLED permanece false. Esta versión rechaza ambiente 2 incluso con el flag true.

## Actualizar una instalación

1. Leer notas de migración/ADR y realizar respaldo comprobable. Revisar MIGRATION-PREFLIGHT
   para instalaciones anteriores a V4/V5. No actualizar una base ajena o productiva sin autorización.
2. Obtener main mediante `git pull --ff-only`; ejecutar `mvn clean test verify` con el wrapper.
3. Ejecutar aceptación en un proyecto desechable: `./scripts/acceptance.ps1`.
4. Con las variables del proyecto de destino disponibles, ejecutar:
   `docker compose -p NOMBRE --profile app up --build -d`.
5. Revisar health, logs de Flyway y consultas del recorrido manual. Mantener respaldos y evidencia.
6. No intentar rollback cambiando el significado de migraciones; preparar migración correctiva
   o restauración ensayada. No ejecutar `down -v` sobre una instalación con datos.

## Respaldo y restauración

Respaldar PostgreSQL y, por un canal separado, la clave maestra de certificados. Un dump con
certificados cifrados sin esa clave no permite recuperarlos. Elegir almacenamiento cifrado y
control de acceso según la política del operador.

Ejemplo manual de dump binario sin redirección de PowerShell:

```powershell
$projectName = 'facturacion-revision'
docker compose -p $projectName exec -T postgres pg_dump -U $env:DB_USERNAME -d facturacion_db -Fc -f /tmp/facturacion.dump
$dbContainer = docker compose -p $projectName ps -q postgres
docker cp "${dbContainer}:/tmp/facturacion.dump" ./facturacion.dump
```

Comprobar códigos de salida y proteger el archivo. Ensayar restauración en un proyecto y
volumen **nuevos**, levantando primero solo PostgreSQL, copiando el dump y usando pg_restore
con el usuario/base de ese proyecto. Después iniciar backend y ejecutar la aceptación manual.
No se afirma que se haya ensayado un respaldo/restauración de datos productivos.

## Operación SRI

`SRI_NETWORK_ENABLED` habilita únicamente certificación; producción está bloqueada en código. `SRI_WORKER_ENABLED` activa reintentos y permanece false en la prueba oficial controlada. `/process` inicia una factura firmada;
la cola no inicia automáticamente facturas que nunca se procesaron. Espera predeterminada:
60 segundos; máximo de backoff implementado 3.600 segundos. Worker: cada 30 segundos,
hasta 10 tareas por ciclo. Una fila bloqueada no es reclamada por otro worker.

Conservar XML generado/firmado y respuestas. No eliminar una factura para resolver un timeout:
se consulta la autorización por su misma clave. Investigar rechazos permanentes y atenderlos
según el procedimiento del SRI. El RIDE solo aparece con AUTHORIZED.

## Observabilidad y límites

Health se expone sin detalles de credenciales. Auditoría empresarial se consulta por API con
permiso audit:read y contexto de sucursal. No activar logs de cuerpos de login, refresh,
certificados o variables de entorno. Las consultas de reporte están acotadas a 366 días y
listas a 100 elementos por página. Ver TECHNICAL-DEBT para dimensionamiento y revisión
independiente previa a comercialización.
