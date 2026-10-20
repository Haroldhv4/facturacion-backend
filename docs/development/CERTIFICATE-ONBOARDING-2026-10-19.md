# Onboarding SRI: una carga de certificado por empresa

**Estado 2026-10-19:** cambios en borrador dentro de `feat/certification-local-wizard`. La aceptación sintética anterior del asistente estaba aprobada; **las nuevas rutas y pruebas de reutilización todavía no han sido ejecutadas** en Windows. No existe autorización oficial SRI en este proyecto.

## Flujo para negocios

1. Un administrador registra la empresa y su establecimiento SRI (código 3 dígitos) y confirma régimen, dirección fiscal, punto de emisión, impuestos y obligación contable. Los parámetros persisten por empresa/sucursal.
2. El administrador carga un certificado legítimo `.p12` / `.pfx` y su contraseña una sola vez. `PUT /api/v1/companies/{company}/sri/certificate` acepta multipart `file` y `password`.
3. El backend valida formato, vigencia y capacidad técnica de firma y almacena **el paquete PKCS12 y la contraseña cifrados** mediante AES-256-GCM y AAD de empresa, con clave maestra externa al repositorio. El certificado nunca se escribe en Git; no se imprime su contraseña. Una auditoría identifica sustituciones.
4. `GET /api/v1/companies/{company}/sri/certificate/status` responde solo con `{ "configured": true|false }`, encabezado `Cache-Control: no-store`. Requiere `sri:configure`; no devuelve material privado ni siquiera datos públicos del certificado. Es existencia técnica, no vigencia ni habilitación oficial.
5. El frontend muestra **Configurado** cuando existe; oculta/bloquea la nueva carga salvo reemplazo explícito. El script local ofrece `-Action CertificateStatus`, `-Action Certificate` y `-Action Sign` separados.
6. En futuras ventas, el backend recupera el certificado cifrado por empresa y firma el XML, **sin que el negocio vuelva a proporcionar el `.p12` o contraseña**. La identidad, permisos y sucursal se validan en cada emisión.
7. Solo en ambiente de certificación y con autorización de un operador se permite `Submit`. No se automatiza transmisión al SRI ni se habilita ambiente productivo con esta entrega.

La contraseña del PKCS12 no es la contraseña de inicio de sesión de Actúa ni las credenciales de un servicio SOAP: los servicios del SRI reciben el **XML firmado**. La clave del certificado solo interviene localmente durante la firma.

## Procedimiento local en Windows

Tras obtener el `CompanyId` de un alta válida, el propietario puede consultar y cargar certificado mediante:

~~~powershell
$company='UUID-REAL-DE-SU-EMPRESA'
pwsh -NoProfile -File .\scripts\sri-certification.ps1 -Action CertificateStatus -CompanyId $company
pwsh -NoProfile -File .\scripts\sri-certification.ps1 -Action Certificate -CompanyId $company
~~~

`Certificate` pide por consola la ruta del PKCS12 situado **fuera del repositorio** y su contraseña oculta; no se introducen en argumentos ni en chats. Si ya existe certificado, exige escribir `REEMPLAZAR CERTIFICADO` antes de actualizarlo. No compartir certificados ni evidencias con números de identidad.

Una vez generada y revisada una factura en estado `GENERATED`, firmarla:

~~~powershell
$invoice='UUID-LOCAL-DE-LA-FACTURA'
pwsh -NoProfile -File .\scripts\sri-certification.ps1 -Action Sign -CompanyId $company -InvoiceId $invoice
~~~

`Sign` usa la clave protegida que ya está en el backend. No vuelve a pedir la contraseña del PKCS12. Ejecuta la verificación independiente .NET contra huella pública local y **no envía datos al SRI**.

## Corrección de fechas

El documento RUC puede mostrar *fecha de registro*, *inicio de actividades*, *fecha de actualización* y *fecha de emisión del documento*: **ninguna de ellas define automáticamente la fecha de emisión de una factura nueva**. El asistente sugiere la fecha local actual de la máquina y permite editarla. Si se introduce una fecha anterior al inicio comprobado del perfil tributario, repite únicamente ese campo en lugar de fallar y obligar a volver a ingresar datos.

La `fiscalValidFrom` declara desde cuándo se verificó el perfil soportado del emisor; nunca se deduce automáticamente de la fecha del RUC. Mantener un registro fiable de los cambios fiscales del contribuyente.

Para una primera prueba, usar la descripción del producto/servicio registrada y el código/tarifa de IVA efectivamente vigente; una prueba con tasa sintética 0 % no legitima usarla con una operación real. Distinguir RUC del **emisor** y RUC del **proveedor de software**, que pueden coincidir solamente si el negocio tiene ese papel.

## Notas de seguridad y dependencias

- La página React nueva está en el PR #2 de facturacion-frontend, basado en `feat/erp-frontend`. Requiere backend que incluya `certificate/status`; una API antigua devuelve error y el formulario se bloquea.
- El frontend admite HTTP solamente en páginas web locales `localhost` o `127.0.0.1`. En redes públicas y despliegues reales es obligatorio HTTPS. Configurar CORS por origen explícito; nunca permitir `*` para la carga del certificado.
- `sri:configure` es un permiso empresarial sensible; `sri:write` no basta para sustituir el certificado o cambiar configuración. Los operadores facturan únicamente en sucursales autorizadas.
- La misma clave AES del entorno debe mantenerse y respaldarse con garantías; perderla vuelve indescifrables los certificados guardados. DPAPI local no sustituye un gestor de secretos productivo.
- Este endpoint indica **existencia**, no validez de cadena de confianza, revocación o representación legal. La firma técnica tampoco es prueba de autorización SRI.
- No incluir certificados, claves, contraseñas, cuerpos multipart ni XML reales en logs, CI o Git.
- No volver a firmar XML históricos tras reemplazar el certificado; preservar el XML firmado y huellas/evidencias históricas.

## Regresión detectada y corregida (19 de octubre de 2026)

La primera ejecución Windows de la revisión `96138e4` remitida por el propietario
identificó dos errores **de la propuesta nueva**, no de autorización oficial SRI:

- `SriWorkflowIntegrationTest`: 30 pruebas, 0 fallos de aserción, **1 error**
  por `AuthenticationCredentialsNotFoundException` en la prueba nueva del
  endpoint `certificate/status`. La prueba hacía una llamada de servicio
  directa después de MockMvc, cuando el contexto de autenticación ya estaba
  limpio. Se modificó para comprobar **por HTTP autenticado** los escenarios
  `configured=true`, `configured=false` y acceso `403` con operador.
- `prepare-certification-invoice.ps1`: el archivo publicado estaba duplicado
  y mal formado (el analizador encontró `UnexpectedToken` en línea 81 y más
  errores posteriores). Se restauró desde la revisión `d5f28b9` que había
  superado la aceptación real, añadiendo cambios de fecha e IVA una sola vez.
  Se añadieron aserciones estructurales al harness sintético además del parser.

**No se ejecutó una nueva aceptación** tras esas correcciones, pendiente de
repetir en Windows. La segunda ejecución anterior abortó antes de crear Docker;
no existe factura real ni transmisión oficial asociada. No modificar secretos
ni volúmenes persistentes para resolver estos errores.

Comandos de comprobación local en la rama de PR:

~~~powershell
git pull --ff-only origin feat/certification-local-wizard
.\mvnw.cmd -Dtest=SriWorkflowIntegrationTest test
pwsh -NoProfile -File .\scripts\acceptance-certification-wizard.ps1
~~~

Exigir **30 Java sin errores ni fallos** (o mayor número si se añade otra
prueba), luego `PASS PARSE`, `PASS STRUCTURE`, `PASS WIZARD`,
`PASS SRI OFFLINE` y `PASS ISOLATION` antes de avanzar con emisor
real, PKCS12 legítimo o conexión SRI.

## Criterios de aceptación pendientes

1. Ejecución en Windows: `./mvnw.cmd -Dtest=SriWorkflowIntegrationTest test`. Nueva prueba comprueba que dos facturas reutilizan el mismo paquete cifrado, y nueva prueba GET valida 200/403 sin secretos.
2. `pwsh -NoProfile -File .\scripts\acceptance-certification-wizard.ps1` con registros **sintéticos**: la nueva regresión introduce primero una fecha histórica anterior al perfil fiscal y comprueba que el asistente solicita corrección antes de generar XML.
3. Reconstrucción del backend persistente con `pwsh -NoProfile -File .\scripts\certification-environment.ps1 -Action Start`, sin `-EnableCertificationNetwork`.
4. Confirmación local del RUC y códigos tributarios, alta una sola vez, PKCS12 legítimo, firma offline y verificación independiente.
5. Solo por autorización expresa del propietario, envío único a `celcer.sri.gob.ec` (ambiente 1), consulta `Query`, y comprobación de `AUTHORIZED` o diagnóstico saneado del rechazo.

**Prohibido** usar las pruebas sintéticas para habilitar producción, asumir cumplimiento de otros regímenes o saltarse validaciones humanas del documento.
