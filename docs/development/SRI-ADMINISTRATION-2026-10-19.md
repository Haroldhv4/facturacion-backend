# Separación de administración SRI

Sprint F, hallazgo A10 (alto): `sri:write` permitía reemplazar el certificado de toda
la empresa y cambiar configuración fiscal. SRI_OPERATOR recibía ese permiso para
emitir facturas, incluso con alcance operativo de una sola sucursal.

## Solución y criterios

V20 agrega `sri:configure`, concedido inicialmente solo a COMPANY_ADMIN y siempre
evaluado por empresa. PUT certificado exige ese permiso; PUT configuración exige
además acceso a la sucursal. Emitir, firmar, procesar y consultar autorización mantienen
sri:write. Consultas locales mantienen sri:read. No se cambian certificados ni XML.

Un operador SRI puede seguir firmando facturas de su sucursal sin poder reemplazar la
clave de la empresa. Ser administrador de una empresa distinta no concede autoridad
en la empresa donde es operador. Se mantienen auditorías de configuración/certificado.

## Compatibilidad y regresión

No cambia el JSON. Los clientes con SRI_OPERATOR reciben 403 al administrar configuración
o certificado; el frontend debe mostrar esas funciones solo con sri:configure y permitir
las demás operaciones con los permisos anteriores. El procedimiento Certificate se
ejecuta con un administrador de la empresa; Sign/Submit/Query pueden usar un operador
con acceso de sucursal y los permisos necesarios.

Pruebas añadidas: sustitución de PKCS12 denegada tanto por servicio como multipart HTTP,
paquete cifrado anterior intacto, cambio fiscal denegado, firma aún disponible y
administración en otra empresa sin escalamiento. Aceptación HTTP real añade operador
SRI que puede leer configuración pero recibe 403 al modificarla.

`target-sri-config-permission-20261019.log`: clean test verify BUILD SUCCESS,
4:32, 2026-10-19 14:58:58 -05:00. **132 pruebas, 0 fallos/errores/omitidas**;
1199/1405 líneas (85,34 %), 529/797 ramas (66,37 %).
V1–V20 desde vacío y upgrade V7–V20 verificados.
`target-http-sri-permission-20261019.log`: Docker/HTTP PASS, salida 0,
OpenAPI exportado, incluida lectura por operador y modificación denegada con 403.
Proyecto temporal facturacion-acceptance-8214a367881e limpiado por el script.

Retrospectiva: una credencial de emisión es un activo empresarial compartido, por eso
el permiso operativo de sucursal resultaba demasiado amplio para reemplazarla. Se
separa sin impedir que el operador use el certificado mediante el servicio de firma.
No se ejecutaron transmisiones oficiales ni se usaron certificados legítimos.
