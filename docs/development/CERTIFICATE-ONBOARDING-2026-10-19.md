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

## Evidencia posterior y corrección de fixture (19 de octubre de 2026)

La ejecución del propietario con commit `ba903fe` demostró:
- `SriWorkflowIntegrationTest`: **30 pruebas, 0 fallos, 0 errores y 0 omitidas; BUILD SUCCESS** con Java 25, PostgreSQL 18.6 y Flyway V1–V20.
- La aceptación sintética: **PASS PARSE** y **PASS STRUCTURE**, seguido de inicialización correcta de Docker efímero. No llegó a `PASS WIZARD`.
- El fixture de `Read-Host` devolvía la variable dinámica `$today`; al invocar el asistente con `&`, este define su propia variable `$today` como `DateTime`, que puede sombrear la cadena del fixture y ocasionar un fallo al ejecutar `.Trim()` en `AskDate`. La prueba generó la advertencia de fecha histórica esperada y posteriormente falló en preflight.
- Se modificó el fixture para **devolver siempre una cadena ISO mediante `Get-Date -Format 'yyyy-MM-dd'`** al responder el perfil fiscal y el segundo intento de fecha de emisión. No se modificaron datos reales ni certificados.
- La limpieza eliminó únicamente contenedores/red/volumen `facturacion-certification-test-011cb52a90d2`.

**Pendiente:** repetir **solo** `pwsh -NoProfile -File .\\scripts\\acceptance-certification-wizard.ps1` y comprobar `PASS WIZARD`, `PASS SRI OFFLINE` y `PASS ISOLATION`. No volver a correr las 30 pruebas Java salvo nuevo cambio Java. El entorno de certificación persistente no fue tocado.

## Resultado más reciente de aceptación (19-10-2026)

Salida local del propietario, tras `10ff7c4`:
- `PASS PARSE` y `PASS STRUCTURE`.
- Docker efímero healthy, backend HTTP real, reconducción correcta de fecha incorrecta.
- Asistente terminó con `PREPARADO`, factura `GENERATED`, IVA de ejemplo
  15 % y total estimado $11,50. El proceso **no llegó a los PASS finales**
  porque la comprobación `if ($script:emissionPromptCount -ne 2)` del test
  falló en la línea 120. La fase consignada fue `wizard API HTTP real`.
- La advertencia de fecha inválida y posterior generación muestran dos
  respuestas del simulador. El contador usaba ámbito `script:`, que depende
  del script ejecutado y no conserva necesariamente el estado de la prueba
  invocadora. Se cambió por una **tabla mutable compartida** en el fixture:
  `$fixtureAnswerState.emissionPromptCount`.
- Todos los contenedores/red/volumen del fixture se retiraron tras la
  excepción. No hay evidencia de cambios a `facturacion-certification-local`
  ni de transmisión al SRI.
- Las **30 pruebas Java del flujo SRI habían aprobado** en la corrida previa;
  no hay cambios Java nuevos que obliguen a repetirlas en esta corrección.

**Verificación pendiente de la corrección:** volver a ejecutar solo
`acceptance-certification-wizard.ps1`, esperar `PASS WIZARD`,
`PASS SRI OFFLINE` y `PASS ISOLATION`, y mantener bloqueada la
habilitación de red oficial hasta entonces.

## Cierre de aceptación sintética — 2026-10-19

**Resultado confirmado por la salida PowerShell del propietario, commit `46cbdee`:**
- `PASS PARSE`: sintaxis PowerShell correcta.
- `PASS STRUCTURE`: sin encabezados ni funciones duplicadas.
- `PASS WIZARD`: creación HTTP real con backend Java y PostgreSQL; empresa,
  sucursal, catálogo, servicio, venta confirmada, factura `GENERATED` y XML.
  Se verificó recuperación interactiva de fecha anterior a vigencia.
- `PASS SRI OFFLINE`: ambiente 1; factura sin firma ni transmisión, con
  `SRI_NETWORK_ENABLED=false`, `SRI_PRODUCTION_ENABLED=false` y
  `SRI_WORKER_ENABLED=false`.
- `PASS ISOLATION`: proyecto efímero
  `facturacion-certification-test-c8e0dac5371b` eliminado correctamente
  (`backend`, `postgres`, red y volumen). Base persistente del propietario
  no intervenida.

Fixture: subtotal 10,00 USD + IVA sintético de 15 % (código SRI 4),
total 11,50 USD. Los UUID del fixture **no pueden reutilizarse**, porque
el volumen fue eliminado. Estos datos sintéticos no son comprobantes autorizados
por el SRI.

La prueba focalizada Java `SriWorkflowIntegrationTest` ya había terminado
con 30/30 y `BUILD SUCCESS` en la ejecución local previa; no se modificó
Java después. **No es necesario repetir la aceptación sintética** para
proceder al siguiente hito.

**Siguiente hito:** iniciar `facturacion-certification-local` manteniendo
secretos DPAPI y volumen PostgreSQL intactos, preparar **una sola** factura
con los datos reales y verificaciones fiscales aportados por el propietario,
importar PKCS12 local, firmar XML y comprobar huella pública. El envío oficial
sigue pendiente de autorización explícita del usuario; ambiente productivo
permanece bloqueado.

## Primera preparación del emisor legítimo (19-10-2026)

El propietario confirmó por consola, en la instalación **persistente**
`facturacion-certification-local`, que `certification-environment.ps1
-Action Start` inició PostgreSQL healthy y el backend de loopback 18081.
`prepare-certification-invoice.ps1` finalizó con `PREPARADO` y reportó
`CompanyId` y `InvoiceId` almacenados en un informe local privado de
`%LOCALAPPDATA%/Facturacion/Certification/Preparation/`.

**La factura permanece GENERATED, no está firmada ni enviada.** Los
identificadores se conservan solo en el equipo del propietario; no se
copian al repositorio, junto con el RUC, comprador, certificado y datos
fiscales personales.

**Antes de importación/firma oficial:** validar el XML GENERATED
localmente contra el RUC y razón social, **dirección fiscal completa**
(no solo ciudad), establecimiento y punto autorizados, RUC verdadero del
proveedor de software, fecha, detalle y precio del servicio, forma de pago
y tipo/código/tarifa de IVA efectivamente aplicable. La aceptación sintética
anterior **no valida** estas afirmaciones fiscales reales. No transmitir
un comprobante si hay datos incompletos. Si alguno está errado, no
reescribir XML firmado ni duplicar un comprobante sin reconciliar
secuencia e identificador original.

El flujo aprobado de importación local es
`sri-certification.ps1 -Action CertificateStatus`, luego
`-Action Certificate` si está pendiente, luego `-Action Sign` con
el mismo CompanyId/InvoiceId. El certificado debe estar fuera de Git,
la contraseña se introduce solo localmente y se cifra por empresa.
Antes de `Sign`, comprobar además vigencia, titularidad o
representación del firmante autorizada para el RUC.

**La conexión del ambiente de pruebas del SRI sigue deshabilitada**.
Solo el propietario puede activar `-EnableCertificationNetwork`
y después ejecutar `Submit` con confirmación explícita de clave, una
vez que valide firma y datos. No se ha recibido respuesta de recepción
ni autorización oficial.

## Incidencia real de importación PKCS12 (19-10-2026)

En la instalación persistente, la factura `GENERATED` permanece intacta.
`CertificateStatus` confirmó inicialmente `PENDIENTE`. El propietario
movió el PKCS12 desde `src` a una carpeta privada de
`%LOCALAPPDATA%/Facturacion/Certification/PrivateCertificates/`, tras
comprobar que no estaba registrado por Git (`git ls-files`).
La primera carga con ruta de directorio falló correctamente.
La segunda carga con ruta completa del archivo y contraseña oculta
también falló, **sin que el script anterior identificara la etapa exacta**.
No asumir que la contraseña es incorrecta, que el archivo está vencido
ni que el backend almacenó el certificado; todas son hipótesis pendientes.

Se mejoró la clasificación segura de errores de `sri-certification.ps1`,
distinguendo **archivo local**, **apertura PKCS12 por .NET**,
**subida HTTP al backend** y **guardado de huella pública local**, con
solo nombre genérico del tipo de excepción y código HTTP. No se
imprimen cuerpos HTTP, claves privadas, contraseñas, valores RUC ni
detalles internos del certificado. Se rechaza explícitamente la ruta
de un directorio.

**Diagnóstico mínimo sin repetir efectos:** ejecutar
`-Action CertificateStatus` sobre el CompanyId original. Si aparece
`CONFIGURADO`, no repetir el envío PKCS12; comprobar/recuperar la huella
local de manera segura antes de firma. Solo cuando resulte `PENDIENTE`,
actualizar script y probar **una vez** `-Action Certificate` con la misma
ruta privada y contraseña local; compartir únicamente etapa, tipo
y código HTTP saneados. Mantener `SRI_NETWORK_ENABLED=false`.
No generar otra factura, no firmar y no habilitar conexión oficial
hasta verificar datos fiscales del XML original y la firma local.

**Pendiente de validación Windows:** nueva salida de diagnóstico seguro;
no declarar carga de certificado aprobada hasta obtener `CONFIGURADO`
y verificación independiente. Las 30 pruebas Java y 5 comprobaciones
del asistente ya aprobadas no se repiten por este cambio PowerShell.

## Segundo diagnóstico de certificado real: HTTP 400 (19-10-2026)

El propietario ejecutó `CertificateStatus` y obtuvo `PENDIENTE`.
Tras `git pull`, el script nuevo confirmó que .NET **abrió el
PKCS12 localmente y obtuvo su huella pública**; la siguiente petición
HTTP de carga terminó en `HttpResponseException` con estado **400**.
No puede afirmarse que el backend haya almacenado el certificado; se
mantiene la factura original en `GENERATED` y la red oficial SRI apagada.

**Hipótesis abiertas, no conclusiones:** conflicto de enlace del campo
multiformulario `password` (antes anotado `@RequestPart`), diferencia
de soporte PKCS12 entre .NET/Java, clave de firma no reconocida por Java,
vigencia, cadena, política RSA o autoverificación XAdES. El HTTP 400
previo no identificaba el motivo exacto.

Cambios de diagnóstico/compatibilidad en la misma rama de PR:
- Contrato multipart: `file` se recibe con `@RequestPart` y el
  campo de formulario simple `password` con `@RequestParam`.
- `Pkcs12Signer` no expone excepciones Java de proveedor: comunica
  una fase enumerada, cerrada, sin ruta, nombre, emisor del certificado,
  contraseñas, alias, sujetos o materia privada.
- `ApiExceptionHandler` devuelve únicamente header
  `X-Sri-Certificate-Stage` si el error se produjo dentro del
  validador PKCS12. Valores: `PKCS12_OPEN`, `SIGNING_KEY`,
  `CERTIFICATE_VALIDITY`, `CERTIFICATE_CHAIN`,
  `KEY_ALGORITHM`, `XML_SIGNATURE`, `SIGNATURE_SELF_CHECK`.
- PowerShell **solo** muestra un código que coincida con esa lista
  blanca; de otro modo indica `N/A`. **N/A + 400** aún puede significar
  un fallo de transporte multipart anterior al validador.
- Dos pruebas de integración adicionales cubren PUT HTTP positivo con
  password como parámetro text/plain y rechazo con fase sin secretos.
  `Pkcs12SignerTest` añade prueba de la firma del XML mínimo que se
  utiliza en la importación y exige fase correcta ante contraseña
  sintética errónea.

**Pendiente, requiere equipo Windows del propietario:** ejecutar solo
`Pkcs12SignerTest` y `SriWorkflowIntegrationTest`, luego reconstruir
el backend con `certification-environment.ps1 -Action Start` **sin red**.
Consultar `CertificateStatus` antes de reintentar importación, y en caso
de `PENDIENTE` intentar una sola carga local con la misma ruta y
contraseña. Compartir únicamente código de etapa y HTTP saneados;
nunca copiar cuerpo de error, clave o .p12 a Git/chat. Si
`CONFIGURADO`, no repetir el PUT. El repositorio no puede probar con el
PKCS12 real.

## Regresión detectada en pruebas del nuevo contrato multipart (19-10-2026)

En Windows, con el commit `4769628`, el propietario ejecutó
`mvnw.cmd '-Dtest=Pkcs12SignerTest,SriWorkflowIntegrationTest' test`.
Resultados **observados**, no inferidos:
- `Pkcs12SignerTest`: 6 ejecutadas, **6 PASS**.
- `SriWorkflowIntegrationTest`: 32 ejecutadas, 31 PASS,
  1 FAIL, 0 errores del runner. Maven: 38 pruebas, 1 fallo total.
- Flyway validó y aplicó correctamente V1–V20 a PostgreSQL de
  Testcontainers. La base `facturacion-certification-local`
  permaneció fuera de esta ejecución.
- Caso fallido: `invoiceOperatorCannotReplaceCompanyCertificateOrFiscalConfiguration`.
  El test antiguo mandaba la contraseña como `MockMultipartFile`.
  Tras cambiar el contrato de la API a campo de formulario
  `@RequestParam("password")`, Spring intenta convertir un archivo
  a texto y responde 500 antes de ejecutar la comprobación del permiso.
  No se evidenció un defecto de la clave PKCS12 real en esta prueba.
- Corrección: enviar `.param("password","synthetic")` en la prueba
  de permisos igual que en la prueba HTTP positiva y en el formulario
  de PowerShell; conservar la expectativa `403` para un usuario
  sin `sri:configure`.

**Validación pendiente de la corrección:** ejecutar solo
`mvnw.cmd '-Dtest=SriWorkflowIntegrationTest' test` y esperar
**32 pruebas sin fallos** y `BUILD SUCCESS`; no repetir los seis
tests de `Pkcs12SignerTest` que ya pasaron. No reconstruir ni
reiniciar todavía el backend persistente si Maven falla.

El HTTP 400 observado **antes** de este test durante el intento de
importación del certificado legítimo sigue sin causa confirmada.
Después del PASS, reconstruir solo el backend persistente mediante
`certification-environment.ps1 -Action Start` (sin habilitar red);
consultar `CertificateStatus` y, solo si resulta `PENDIENTE`,
realizar un único nuevo intento de importación para obtener
`X-Sri-Certificate-Stage` saneado. No exponer archivos,
contraseñas, cuerpos HTTP ni tokens; no emitir otra factura.

## Revalidación exitosa y reconstrucción persistente (2026-10-19, Windows)

Evidencia remitida por el propietario tras actualizar a `c334372`:

- `mvnw.cmd '-Dtest=SriWorkflowIntegrationTest' test`: **32 ejecutadas, 0 fallos, 0 errores, 0 omitidas; BUILD SUCCESS**. La regresión del campo multipart `password` quedó corregida.
- Testcontainers creó PostgreSQL 18.6 aislado; Flyway validó y aplicó **20 migraciones**.
- `certification-environment.ps1 -Action Start` reconstruyó e inició satisfactoriamente el backend persistente, con PostgreSQL **healthy**, API en `http://localhost:18081`, ambiente productivo y worker deshabilitados. El proceso **no transmitió al SRI**.
- Consulta autenticada `sri-certification.ps1 -Action CertificateStatus`: **PENDIENTE**. Aún no se ha cargado certificado de esta empresa en la persistencia.
- Los seis tests sintéticos `Pkcs12SignerTest` habían aprobado en la ejecución previa (sin modificaciones posteriores en esa clase). No repetirlos para este hito.

**Próximo paso aprobado:** realizar **un solo intento** de `-Action Certificate` con el PKCS12 que el propietario guarda fuera del repositorio; posteriormente comprobar `CertificateStatus`. Si falla, transmitir únicamente el código HTTP y la fase PKCS12 incluida en la lista blanca; no registrar ni adjuntar contraseñas, RUC, certificados, tokens, XML ni cuerpos de error. Si se confirma `CONFIGURADO`, conservar el certificado y pasar a revisión fiscal del XML antes de firmar. No regenerar la factura, no habilitar red SRI ni producción por esta revalidación.

## Resultado de diagnóstico definitivo PKCS12 (20-10-2026)

En el ambiente local persistente, el proveedor de firma devolvió **HTTP 400**
con código seguro `CERTIFICATE_VALIDITY` al intentar importar el
PKCS12 legítimo. La lectura con .NET de ese mismo archivo, de forma local
y sin transmitirlo, confirmó que el **certificado está vencido**:
su fin de vigencia fue noviembre de 2025, anterior a la fecha de
diagnóstico (20 de octubre de 2026). Los relojes de Windows (UTC-5)
y del contenedor Docker (UTC) estaban sincronizados.

**Conclusión:** el bloqueo criptográfico de vigencia es esperado y
correcto. No hay evidencia que justifique seguir cambiando el
`Pkcs12Signer`, la contraseña, el flujo multipart, el reloj o los
criterios de validación para hacer pasar este certificado. No admitir
un PKCS12 vencido, ni siquiera para homologación SRI.

**Estado pendiente:** `CertificateStatus=PENDIENTE`; factura
original `GENERATED`, no firmada ni enviada; ambiente productivo,
red SRI y worker bloqueados. La evidencia del propietario registra
32/32 pruebas HTTP SRI y 6/6 pruebas de firma sintética aprobadas
con la última corrección. No reutilizar la clave privada del PKCS12
vencido; conservarla fuera de Git únicamente para gestión legítima
del titular.

**Próxima dependencia externa:** el propietario obtiene un PKCS12
vigente apto para el RUC y con facultad de representación del
firmante según la entidad emisora. Validar en local la fecha,
titularidad, cadena y alcance de uso del nuevo certificado antes de
`Certificate`, confirmar `CONFIGURADO` y revisar íntegramente
los datos fiscales pendientes del XML `GENERATED` antes de `Sign`
y cualquier `Submit`. No generar otra factura sin conciliar el
comprobante ya creado, ni desbloquear SRI por esta actividad.

## PKCS12 renovado cargado correctamente y revisión antes de firmar (20-10-2026)

**Evidencia proporcionada por el propietario**, en el backend persistente
de certificación: tras sustituir el PKCS12 vencido por el actualizado
(en ubicación privada fuera del repositorio), el comando
`sri-certification.ps1 -Action Certificate` respondió:
`Certificado validado tecnicamente y almacenado cifrado. No se transmitio al SRI.`
También se generó y almacenó localmente una huella pública SHA-256
para la verificación independiente. No se copiaron al repositorio
contraseña, PKCS12, huella ni datos de identidad fiscal.

El siguiente control es ejecutar `-Action CertificateStatus` y obtener
`CONFIGURADO`. La aceptación técnica de la carga **no sustituye** la
validación humana de titularidad/representación autorizada del firmante.

### Revisión fiscal privada, sin firma y sin SRI

Se añadió `sri-certification.ps1 -Action Review -CompanyId <GUID> -InvoiceId <GUID>`.
`Review` hace login y **solo GET** sobre el comprobante existente,
su XML `GENERATED` y el perfil fiscal de la sucursal. Valida
coincidencia de ambiente/clave del comprobante y muestra únicamente
en la consola privada del propietario: emisor, RUC, establecimiento,
punto, matriz y dirección, comprador, identificación, fecha, resumen
monetario, líneas, IVA, forma de pago y perfil declarado.
El XML se procesa con lector seguro contra DTD/XXE.
**No crea una copia del XML, no firma, no escribe registros,
no transmite datos externos al SRI y no modifica secuencias.**

**Precaución:** esa vista previa contiene datos fiscales privados.
No copiar capturas, logs ni todo el texto a chats o Git. El propietario
puede informar únicamente si los campos son correctos y, de no serlo,
cuál campo conceptual requiere corrección.

**Puntos de atención ya detectados al preparar la factura:**
se ingresó solamente ciudad en la dirección fiscal, una descripción
de servicio muy genérica y el mismo RUC del emisor como RUC de proveedor
de software. No asumir validez sin contraste con el RUC y la prestación
real. No firmar ni transmitir ese comprobante si alguno está errado;
corregir primero mediante reconciliación de la factura y secuencia,
sin duplicados ni alterar XML firmados. Tampoco asumir que la carga
del PKCS12 prueba la autorización para firmar por el RUC.

Tras revisión satisfactoria se permite solo `-Action Sign`
(autoverificación criptográfica offline con huella pública),
sin habilitar SRI aún. Cualquier `Submit` requiere autorización expresa,
red exclusivamente de pruebas y confirmación manual de clave completa.

**Pendiente de probar:** acción `Review` con la factura persistente
en PowerShell 7 y prueba de firma con PKCS12 legítimo.
Mantener las pruebas automatizadas ya aprobadas; no reconstruir el
backend para ejecutar esta nueva acción cliente de solo lectura.

## Hito real: firma local verificada con PKCS12 renovado (20-10-2026)

Evidencia de ejecución local del propietario con el comprobante
original del ambiente **1 / PRUEBAS**, sin trasladar datos
identificativos personales al repositorio:

- `CertificateStatus`: **CONFIGURADO**. El backend reutiliza el
  paquete PKCS12 renovado y cifrado por empresa.
- `sri-certification.ps1 -Action Review`: respondió
  **GENERATED** y presentó en consola privada el XML original
  emitido el 19-10-2026. En esta consulta no hubo escritura,
  firma, recepción ni autorización.
- `sri-certification.ps1 -Action Sign`: resultó
  **SIGNED**, con salida **PASS** de `.NET` verificando
  la firma y todas las referencias respecto de la huella pública
  local fijada anteriormente. La evidencia se mantuvo en una
  carpeta privada de preflight con checksum SHA-256.
- `SRI_NETWORK_ENABLED` continúa sin habilitarse según
  la ejecución documentada. **No hay envío a recepción SRI,
  no existe estado RECIBIDA ni AUTORIZADO**.
- La comprobación independiente no certifica confianza CA,
  relación representante/RUC, habilitación del emisor en SRI,
  período fiscal, correspondencia de direcciones ni veracidad
  de la transacción.

**Hallazgos que requieren revisión antes de cualquier Submit**:
matriz y establecimiento solo indican ciudad; descripción de
la línea comercial demasiado genérica; campo informativo de RUC
de proveedor de software coincide con emisor y debe verificarse
según el desarrollador real. También se debe confirmar el perfil,
fecha de operación, tributo, tarifa, identificación del comprador
y capacidad jurídica del firmante frente a datos externos
confiables. La comprobación aritmética de subtotal e IVA no
equivale a comprobación fiscal oficial. NO incluir datos
personales en comentarios, logs ni reportes compartidos.

**Hallazgo arquitectónico importante, confirmado en
`SriService`/`SriRepository`:**
`signLocked` solo firma estado `GENERATED`,
`repo.signed` registra XML firmado y estado `SIGNED`,
y la API no ofrece flujo controlado de corregir/desvincular
o abandonar una factura previamente firmada. La clave,
secuencial, XML y relación con la venta deben conservarse.
No editar la BD/JSON/XML directamente ni reutilizar la
misma clave o secuencial. De requerirse corrección antes
de enviar, diseñar previamente un flujo auditable de
cancelación/reconciliación en ambiente 1 y probarlo con
datos sintéticos. No crear otra factura para esa venta
como solución improvisada.

**Siguiente aprobación humana exigida:** el propietario
confirma privadamente que emisor, comprador, impuesto,
direcciones, descripción, proveedor y representación
son correctos o señala qué categorías de campos corregir
sin divulgar RUC/cédula/XML. Solo entonces discutir la
habilitación de red SRI de **pruebas** y primer Submit
bajo confirmación explícita. La autorización de pruebas,
de obtenerse, no produce comprobante fiscal válido
en ambiente productivo.

## Confirmación fiscal del propietario previa a homologación (20-10-2026)

El propietario revisó en su consola privada el XML original de la
factura de **ambiente 1 / pruebas**, confirmó que los datos expuestos
son correctos y permitió continuar con la preparación del siguiente
hito. Esto comprende, según su respuesta, las categorías consultadas:
datos de emisor, comprador, servicio, direcciones, proveedor de software,
IVA, perfil tributario y capacidad de firma. Esta confirmación es una
**declaración del propietario**, no una verificación autónoma contra
el RUC, RUT, certificados de representación o la normativa tributaria.

**Estado al momento de confirmar:** `SIGNED`, con prueba offline de
firma y referencias superada. **No** es `AUTHORIZED`, no hay respuesta
del SRI y no se ha concedido todavía permiso explícito para transmitir
o habilitar conexiones oficiales de pruebas.

**Siguiente paso requiere autorización aparte y explícita:**
activar exclusivamente `SRI_NETWORK_ENABLED=true` mediante el
script de ambiente de certificación, mantener
`SRI_PRODUCTION_ENABLED=false` y `SRI_WORKER_ENABLED=false`,
volver a verificar entorno y comprobante existente y ejecutar
**un único** `Submit` interactivo bajo confirmación local de la
clave de acceso completa. No repetir `Submit` cuando el resultado
sea ambiguo; consultar estado/historial y `Query`, respetando la
espera de `nextAttempt`. Hasta recibir esa autorización,
mantener la red SRI deshabilitada y no ejecutar acciones de
recepción. Cualquier respuesta de SRI pertenece a homologación y
no a validez tributaria en producción.

## Autorización expresa para primera transmisión al ambiente de pruebas (20-10-2026)

El propietario **autorizó explícitamente** habilitar conexión al
ambiente de pruebas del SRI y realizar una sola transmisión
supervisada de la factura existente, previamente `SIGNED`.
No autorizó producción, reemisiones, envíos repetidos ni activar
el worker automático. La aprobación del contenido fiscal se obtuvo
en un mensaje distinto a la autorización de transmisión.

**Verificación previa en código:** `certification-environment.ps1
-Action Start -EnableCertificationNetwork` conserva el proyecto
`facturacion-certification-local` y su volumen, establece
`SRI_NETWORK_ENABLED=true`, `SRI_PRODUCTION_ENABLED=false`,
`SRI_WORKER_ENABLED=false`; `SoapSriGateway` rechaza los
ambientes distintos de 1 y envía exclusivamente a `celcer.sri.gob.ec`.

**Endurecimiento del CLI para una sola presentación**:
`-Action InvoiceStatus` consulta estado, ambiente, número de
intentos, inicio del proceso y autorización SIN imprimir RUC,
identidad del comprador, XML, clave de acceso ni contraseñas.
`-Action Submit` ahora exige `SIGNED`, `attempts=0`,
`processing.initiatedAt=null` y `initiatedBy=null`, y vuelve
a consultar estas condiciones después de la confirmación manual y
justo antes de enviar el único POST. Si hubo un envío previo,
una respuesta ambigua, o el estado cambió, el CLI se niega a
transmitir y dirige a `InvoiceStatus` / `Query`. Nunca se deben
repetir el primer `Submit` ni la confirmación de clave ante
timeout, `RETRY_PENDING` o `RECEIVED`. El backend mantiene la
intención persistente de procesamiento para tolerar interrupciones.

**Procedimiento supervisado, pendiente de ejecución local:**

1. Actualizar la rama y ejecutar `InvoiceStatus`; exigir
   `SIGNED`, ambiente 1, 0 intentos, sin inicio de proceso.
2. Iniciar el entorno persistente con
   `-Action Start -EnableCertificationNetwork`; comprobar con
   `docker exec ... printenv` solo las tres variables SRI permitidas
   `true/false/false`, y `/actuator/health=UP`.
3. Consultar nuevamente `InvoiceStatus`. Si cambió, detenerse.
4. Una única invocación `Submit`, revisar la clave completa
   **solo localmente** e introducir `EMITIR PRUEBAS <clave>` en
   PowerShell. No copiar ni enviar clave/RUC/XML a Git/chat.
5. Compartir únicamente el estado saneado.
   `RECIBIDA` NO es `AUTHORIZED`; tras la espera de
   `nextAttempt`, usar exclusivamente `Query` para averiguar
   autorización; no repetir `Submit` en errores de red. Solo
   `AUTHORIZED` permite obtener evidencias `Download`.
6. Tras terminar las consultas, ejecutar
   `certification-environment.ps1 -Action Start` sin el switch
   de red para volver a bloquear acceso oficial, manteniendo el
   volumen. No ejecutar `down -v` ni recrear compañías/facturas.

**Validación pendiente:** scripts de PowerShell modificados aún no
ejecutados en Windows con la factura real; la interacción con
servicios externos no puede comprobarse desde GitHub ni se debe
inventar resultado SRI.

## Primer intento supervisado: confirmación incompleta y posterior HTTP 401 (20-10-2026)

El propietario ejecutó en su instalación Windows el preflight antes de la
primera transmisión autorizada. Evidencias **confirmadas por salida de
PowerShell**: `InvoiceStatus` mostró `SIGNED`, ambiente `1`, `0`
intentos, `processing iniciado=False`, `autorización=False`, tanto
antes como después de reconstruir el backend persistente con
`-EnableCertificationNetwork`. Se comprobaron tres banderas de
contenedor: red de pruebas `true`, producción `false`, worker
`false`; `/actuator/health=UP`. La firma volvió a superar el
verificador criptográfico independiente.

En `Submit` se introdujo **solo** la frase `EMITIR PRUEBAS`,
**sin** la clave de acceso completa solicitada. El script rechazó
la confirmación durante `single transmission preflight`: no
llegó a ejecutar `POST /process`; por consiguiente **no se
transmitió ese comprobante por esa acción**. No copiar la clave
completa del comprobante a documentación ni a chats.

La siguiente ejecución `InvoiceStatus` falló en
`backend login` con **HTTP 401**. Esto es un rechazo
de autenticación local, **no** una respuesta SOAP ni una
autorización/rechazo tributario del SRI. El backend distingue
credenciales inválidas (`401`) de exceso de intentos (`429`);
no recomendar contraseñas por chat ni intentos repetitivos.

El CLI se corrigió para no afirmar falsamente que nunca se
envió nada tras una excepción: durante
`one-time SRI test submission` debe considerar el resultado
**indeterminado**, prohibir repetir `Submit`, y consultar
el estado y la autorización. Para el error ocurrido antes del
POST, informa explícitamente que no se solicitó recepción.
También se distingue una firma que pudo persistirse cuando
falle la posterior verificación offline.

**Procedimiento siguiente:** actualizar script con `git pull`
(sin reconstruir backend), verificar la salud HTTP y realizar
un solo `InvoiceStatus` con credenciales conocidas y correctas.
Si devuelve `SIGNED`, ambiente 1, 0 intentos y
`processing iniciado=False`, puede retomarse la
única transmisión autorizada mediante la confirmación local
completa y exacta. Si persiste 401, detener intentos y estudiar
la cuenta a través de la administración legítima sin alterar
certificado, claves, usuarios ni secuencias.
No crear ni transmitir otra factura.

## Primer comprobante recibido por el SRI de pruebas: RECEIVED (20-10-2026)

**Evidencia real de ejecución en Windows proporcionada por el propietario**:
tras actualizar CLI, confirmar salud `UP` y comprobar las banderas
del contenedor (red de certificación `true`, producción `false`,
worker `false`), `InvoiceStatus` confirmó `SIGNED`, ambiente
`1`, `0` intentos, `processing iniciado=False` y
`autorización registrada=False`.

El primer `Submit` de esta sesión se canceló **antes del POST**:
el propietario introdujo solamente `EMITIR PRUEBAS` sin la clave
completa. El mensaje seguro corroboró
`single transmission preflight`; no hubo petición de recepción
en ese intento.

En la invocación siguiente, el propietario introdujo la
confirmación local **completa y exacta** (sin copiar aquí la clave).
La firma volvió a superar `verify-sri-signature.ps1`, el
preflight del XML y perfil fiscal, y `Submit` devolvió
**`Estado: RECEIVED`**. Es la primera respuesta positiva
de recepción del ambiente SRI **1 / pruebas** para esta factura.
El script de recepción consultó autorización antes de recepción,
sin obtener todavía estado `AUTHORIZED`.
El XML, firma, clave de acceso completa, nombres, RUC y cédula
se conservan **solo en la instalación privada**, no en Git.

**Límite de aceptación:** `RECEIVED` prueba respuesta de recepción,
**no autorización tributaria**. Solo `AUTHORIZED` tras
`Query` y validación de evidencia del SRI completa el recorrido.
No repetir `Submit` bajo ningún motivo: la intención de
procesamiento y la misma clave ya están registradas.

**Siguiente operación, pendiente del propietario:** dejar pasar la
espera `nextAttempt` (configuración predeterminada 60 s o el
intervalo devuelto por la factura) y ejecutar **solo**
`sri-certification.ps1 -Action Query -CompanyId ... -InvoiceId ...`.
El código `queryOnly` llama exclusivamente a la consulta de
autorización, **no vuelve a recibir XML**. Si la operación sigue
`RECEIVED` o pasa a `RETRY_PENDING`, consultar el estado y
respetar la siguiente espera; no volver a presentar comprobante.
Si `AUTHORIZED`, ejecutar `Download` para conservar XML original,
firmado, autorización, RIDE y hashes en carpeta local protegida.
Tras finalizar, deshabilitar de nuevo la red SRI con
`certification-environment.ps1 -Action Start` sin opción de red,
preservando base, secretos y factura.

**Observación operacional:** se imprimió la clave de acceso completa
en la consola local durante la confirmación, pero no se documentará,
almacenará en Git ni solicitará en chat. Compartir solo estados,
número de intentos y códigos de mensaje SRI saneados.

## Hito de homologación: primera factura AUTORIZADA por SRI pruebas (20-10-2026)

**Evidencia directa comunicada por el propietario en Windows (ambiente 1,
SRI de pruebas, no producción):**

- La misma factura, previamente `SIGNED` y verificada con `.NET`, se
  presentó una sola vez a recepción y obtuvo estado `RECEIVED`.
- La primera consulta previa de autorización registrada fue
  `AUTHORIZATION / PENDING` (20-10-2026 a las 06:14:28, según reloj
  del servidor).
- El segundo registro fue `RECEPTION / RECIBIDA` (06:14:28).
- Después de esperar, se ejecutó **solo** `-Action Query`: el
  resultado fue `Estado: AUTHORIZED`, con tercer registro
  `AUTHORIZATION / AUTORIZADO` (06:17:23).
- La respuesta de autorización es XML legible según la API. La
  verificación del backend `AuthorizationValidator` se ejecuta antes
  de cambiar el estado a `AUTHORIZED`. No se publicó el XML,
  el certificado privado, su contraseña, la clave de acceso ni datos
  identificativos de las personas.
- Esta es una **autorización del SRI en ambiente de homologación /
  pruebas**, sin valor de comprobante tributario productivo.

**Resultado del recorrido completo probado:** XML factura 2.1.0
generado → carga cifrada del PKCS12 vigente → firma XAdES local →
comprobación de referencias y huella SHA-256 fuera del backend →
envío supervisado al servicio de recepción de **pruebas** →
`RECIBIDA` → consulta de autorización sin retransmisión →
`AUTORIZADO` / `AUTHORIZED` y evidencia de autorización almacenada.

**Próxima acción operacional necesaria en Windows:**

1. Ejecutar **una vez** `sri-certification.ps1 -Action Download` para
   preservar localmente `GENERATED.xml`, `SIGNED.xml`,
   `AUTHORIZATION.xml`, `ride.html`, `ride.pdf` y
   `sha256.json` (manifest de hashes). Son datos privados: no
   agregarlos a Git ni copiarlos a chats; proteger respaldo.
2. Deshabilitar la red externa sin perder datos con
   `certification-environment.ps1 -Action Start` **sin**
   `-EnableCertificationNetwork`. Esto recrea el backend sobre el
   mismo proyecto/volumen y configura `SRI_NETWORK_ENABLED=false`,
   `SRI_PRODUCTION_ENABLED=false`,
   `SRI_WORKER_ENABLED=false`. No ejecutar `down -v`.
3. Verificar `/actuator/health=UP`, banderas protegidas y
   `-Action InvoiceStatus` (esperado `AUTHORIZED`, ambiente 1,
   autorización registrada). Evitar impresión de claves o XML.
4. Registrar en criterios de aceptación técnicos la prueba de
   integración oficial, **sin** declarar aptitud para producción.
   Antes de producción quedan pendientes permisos y habilitación
   formal del SRI, cumplimiento fiscal de otros perfiles, seguridad
   operativa, monitoreo, recuperación, respaldo y aceptación
   integral de frontend/backend.

**Prohibido:** repetir `Submit`, generar una segunda factura para
esta venta, cambiar secuencial, activar red productiva o afirmar
que la prueba implica emisión válida para fines tributarios.

## Criterios de aceptación pendientes

1. Ejecución en Windows: `./mvnw.cmd -Dtest=SriWorkflowIntegrationTest test`. Nueva prueba comprueba que dos facturas reutilizan el mismo paquete cifrado, y nueva prueba GET valida 200/403 sin secretos.
2. `pwsh -NoProfile -File .\scripts\acceptance-certification-wizard.ps1` con registros **sintéticos**: la nueva regresión introduce primero una fecha histórica anterior al perfil fiscal y comprueba que el asistente solicita corrección antes de generar XML.
3. Reconstrucción del backend persistente con `pwsh -NoProfile -File .\scripts\certification-environment.ps1 -Action Start`, sin `-EnableCertificationNetwork`.
4. Confirmación local del RUC y códigos tributarios, alta una sola vez, PKCS12 legítimo, firma offline y verificación independiente.
5. Solo por autorización expresa del propietario, envío único a `celcer.sri.gob.ec` (ambiente 1), consulta `Query`, y comprobación de `AUTHORIZED` o diagnóstico saneado del rechazo.

**Prohibido** usar las pruebas sintéticas para habilitar producción, asumir cumplimiento de otros regímenes o saltarse validaciones humanas del documento.
