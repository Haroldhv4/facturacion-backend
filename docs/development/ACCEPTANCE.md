# Aceptación reproducible del ERP

Resultados vigentes: [informe 2026-10-19](ACCEPTANCE-REPORT-2026-10-19.md) y [Scrum](SCRUM.md); el
[informe 2026-10-07](ACCEPTANCE-REPORT-2026-10-07.md) conserva la aceptación histórica.
La aceptación local no equivale a autorización tributaria del SRI.

## Verificación automatizada desde cero

Requisitos: Git, JDK 25, Docker Desktop con motor Linux, PowerShell y acceso a Maven
Central/Docker Hub. Ejecutar en la raíz del repositorio:

```powershell
.\mvnw.cmd clean test verify
if ($LASTEXITCODE -ne 0) { throw 'Suite fallida' }
.\scripts\acceptance.ps1
```

En Linux la suite se ejecuta con `./mvnw clean test verify`; el recorrido HTTP suministrado
usa PowerShell (`pwsh -File scripts/acceptance.ps1`). Puertos predeterminados de aceptación:
18089 para API y 55439 para PostgreSQL; cambiarlos con `-AppPort` y `-DbPort` si están ocupados.

La suite inicia PostgreSQL 18.6 desechable, aplica V1–V20 y valida Hibernate. Una prueba
adicional crea otra base en V7, inserta una empresa y aplica V8–V20 conservando los datos.
Se prueban sesiones, RBAC, empresas, sucursales, documentos, inventario concurrente, pagos,
numeración/idempotencia SRI, firma sintética, XML/XSD, SOAP simulado y auditoría.

El script HTTP crea un proyecto Compose con nombre aleatorio, genera credenciales efímeras,
construye la imagen y prueba los flujos reales. Elimina únicamente su propio proyecto y
volumen al terminar. No utiliza ni borra la base local de desarrollo. No envía documentos al SRI.
Debe mostrar las tres líneas `PASS ERP`, `PASS HARDENING` y `PASS: Compose`.

Resultados: `target/surefire-reports`, `target/site/jacoco/index.html` y `target/site/jacoco/jacoco.xml`.
El Dockerfile empaqueta después de la suite; no ejecuta Testcontainers durante la construcción.

## Instalación persistente para revisión manual

Seguir las instrucciones exactas del README con un proyecto y puertos nuevos. Ejemplo:

```powershell
$env:DB_USERNAME = 'facturacion_user'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password DB nuevo' -AsSecureString)).Password
$env:DB_PORT = '55432'
$env:APP_PORT = '18080'
$env:APP_BOOTSTRAP_ENABLED = 'true'
$env:APP_BOOTSTRAP_EMAIL = 'admin@example.test'
$env:APP_BOOTSTRAP_NAME = 'Administrador'
$env:APP_BOOTSTRAP_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password admin de al menos 12 caracteres' -AsSecureString)).Password
docker compose -p facturacion-revision --profile app up --build -d
Invoke-RestMethod http://localhost:18080/actuator/health
$env:APP_BOOTSTRAP_ENABLED = 'false'
Remove-Item Env:APP_BOOTSTRAP_PASSWORD
docker compose -p facturacion-revision --profile app up -d backend
```

Health debe indicar UP. No ejecutar `down -v` en este proyecto si se quieren conservar datos.
Bootstrap solo crea la primera identidad. Para detener conservando datos:
`docker compose -p facturacion-revision --profile app down`.

## Recorrido manual paso a paso

1. Abrir http://localhost:18080/swagger-ui/index.html. POST `/api/v1/auth/login` y usar
   el accessToken en Authorize. El OpenAPI completo también está en `docs/api/openapi.json`.
2. Crear empresa A, sucursales 001/002 y consultar `/me/companies`. Comprobar que el RUC
   duplicado y código de sucursal duplicado se rechazan con 409.
3. Crear usuario operador en A. Iniciar sesión como operador: pertenecer a A sin rol
   no permite operar sus recursos (403). Como administrador asignar el rol apropiado
   y la sucursal 001; la sucursal 002 debe permanecer inaccesible para operaciones.
4. Probar CATALOG_MANAGER, STOCK_MANAGER, PURCHASER, SALES_OPERATOR, CASHIER,
   SRI_OPERATOR, REPORT_VIEWER y AUDITOR según las tareas, sin otorgar branch:all.
   COMPANY_ADMIN tiene administración empresarial completa.
5. Crear empresa B y, con una identidad administradora de ambas, sustituir A por B en
   URLs de productos, proveedores, documentos, stock, pagos y SRI de A: esperar 404.
6. Editar empresa/sucursal enviando su versión actual. Repetir versión antigua: 409.
   Inactivar empresa bloquea datos empresariales; su administrador conserva acceso a
   `/companies/{id}/settings` y PUT para reactivarla, sin conceder acceso a terceros.
7. Invitar una identidad existente por email. La identidad destinataria ve `/me/invitations`
   y acepta por ID. Otra identidad obtiene 404. Aceptar no concede roles automáticamente.
   Retirar membresía invalida invitaciones; repetir aceptación no restaura acceso.
8. Crear cliente y proveedor con datos de prueba. Agregar direcciones Billing/Shipping
   al cliente. Actualizar una dirección con versión antigua: 409. El campo `customer.address`
   sigue siendo la dirección fiscal usada en snapshots; las adicionales son complementarias.
9. Crear categoría, unidad y una clasificación tributaria explícita con vigencia. Para
   datos sintéticos locales puede utilizarse el fixture cero del script; no presupone
   que una operación real esté gravada a cero. Configurar las tarifas reales según el emisor.
10. Crear producto PRODUCT y servicio SERVICE, asignando unidad/categoría/impuestos.
    Modificar precio y consultar historial; actualizar con versión antigua: 409.
11. Crear almacenes en sucursales autorizadas. Un servicio no admite movimientos de stock.
12. Crear PURCHASE con proveedor, almacén, fecha y líneas; confirmar. Recibir parcialmente;
    revisar saldo de cantidades y stock. Recibir el resto; estado RECEIVED. Recepción
    superior al saldo debe fallar con 409 sin cambiar inventario.
13. Repetir exactamente requestId y contenido de recepción: no duplica movimiento.
    Mismo requestId con contenido distinto: 409.
14. Transferir stock entre dos almacenes autorizados. Verificar salida/entrada conciliadas
    y mismo operationId en kardex. Transferencia excesiva no modifica ninguno de los almacenes.
15. Ajustar stock con motivo. Kardex mantiene delta, saldo, costo y fecha UTC; no se edita
    ni elimina el historial. Las pruebas automáticas cubren salidas concurrentes.
16. Crear QUOTE, confirmar, convertir a ORDER; confirmar, convertir a SALE. Confirmar venta
    descuenta stock una vez. Venta sin stock: 409 y permanece DRAFT. Los snapshots conservan
    precios/impuestos aunque cambie el catálogo después.
17. Crear método de pago y pagar parcialmente la venta. Comprobar paid/balance, repetir
    requestId sin duplicación y rechazar sobrepago. Reversar con motivo devuelve saldo una vez.
18. Consultar reportes de ventas/compras, productos, clientes/proveedores, impuestos e inventario.
    Los totales deben coincidir con documentos confirmados/recibidos y pagos. Rango máximo:
    366 días. Compras muestra valor ordenado confirmado; no es contabilidad general.
19. Consultar auditoría: actor, empresa, sucursal cuando corresponda, operación y detalles.
    AUDITOR asignado solo a 001 no debe recibir eventos operativos de 002.
20. Configurar SRI ambiente 1, punto de emisión, direcciones, contabilidad y RUC del proveedor
    del software. Emitir desde venta confirmada: estado GENERATED y clave de 49 dígitos.
    Descargar GENERATED; repetir requestId conserva ID/clave/secuencia.
21. Consultar `/me/sessions`; revocar una sesión y comprobar 401 con su token. Cambiar
    contraseña exige la anterior y revoca todas las sesiones. El refresh anterior no revive acceso.
22. Revisar XML/JSON/logs: no se devuelven hashes de contraseña, PKCS12 ni passwords.

## Firma y pruebas oficiales SRI

Las pruebas automáticas ya generan un PKCS12 efímero y verifican la firma y la detección
 de alteraciones. Los servicios SRI se simulan en la suite. Para validación oficial se requiere
un certificado legítimo, emisor habilitado y configuración tributaria real fuera del repositorio.

Seguir [CERTIFICATION-WINDOWS](CERTIFICATION-WINDOWS.md): instalación separada, entrada
segura, firma offline, resumen y confirmación explícita antes de Submit. Worker apagado.
Consultar la misma clave con Query; nunca crear otra factura por un timeout. Producción
permanece bloqueada en código incluso si el flag se configura accidentalmente en true.

El generador inicial admite factura doméstica con IVA explícito. Ver ADR-008 para límites
tributarios y TECHNICAL-DEBT para riesgos operativos. No usarlo para regímenes no soportados.

## CI opt-in

Se incluye `.github/workflows/acceptance.yml` con Java 25, Testcontainers PostgreSQL,
aceptación HTTP Docker y evidencias sintéticas (Surefire, JaCoCo, RIDE). Las acciones
oficiales se fijan por SHA; permisos solo lectura y credenciales de checkout no persistidas.
No recibe secretos ni habilita SRI. No se ejecuta al hacer push: solo workflow_dispatch.
El propietario debe comprobar su cuota/costo de GitHub Actions antes de iniciarlo.
La definición preparada no se cuenta como ejecución aprobada de CI remoto.

## Smoke de carga local (PowerShell 7)

`pwsh -NoProfile -File scripts/acceptance.ps1 -LoadSmoke` añade 40 lecturas de reportes,
con cuatro clientes concurrentes, al entorno desechable. Verifica total 20 y un documento
persistido en cada respuesta; escribe percentiles y errores en target/acceptance-load.json.
Solo acepta loopback, no se usa contra producción. No prueba dimensionamiento con grandes
volúmenes ni promete un SLA. CI preparado no lo ejecuta por defecto.
