# Perfil fiscal explícito para factura doméstica

Sprint C/E. El propietario declaró régimen general, sin contribuyente especial ni
agente de retención. Esa declaración delimita el primer caso de certificación, pero
no autoriza suponer el mismo perfil para cada empresa ni para fechas anteriores.

## Criterios

- Configuración requiere una selección explícita del perfil soportado y su vigencia.
- Nueva emisión fuera del intervalo o sin perfil confirmado se rechaza sin consumir
  secuencial ni clave idempotente. La intención se puede repetir tras configurar.
- Documentos ya generados y replay de una intención anterior conservan sus XML.
- Configuración empresarial/sucursal protegida y cambios auditados.

## Contrato y compatibilidad

PUT `/api/v1/companies/{company}/sri/branches/{branch}/configuration` incorpora:

```json
{
  "fiscalProfile": "GENERAL_NON_SPECIAL_NON_WITHHOLDING",
  "fiscalValidFrom": "2026-10-19",
  "fiscalValidTo": null
}
```

Son campos adicionales al cuerpo previo (ambiente, punto, direcciones,
accountingRequired, providerRuc). La fecha es un ejemplo para una declaración actual,
no prueba de una fecha oficial de cambio de régimen. El propietario debe declarar el
intervalo comprobado localmente; no retrotraerlo automáticamente. Ambos límites son
inclusivos; el superior puede omitirse. Se compara la fecha de emisión de la venta.

**Cambio de validación incompatible para el frontend:** omitir fiscalProfile o
fiscalValidFrom en PUT devuelve 400. Una configuración antigua sin confirmar sigue
legible mediante GET de la misma ruta, pero emitir una nueva factura devuelve 409.
GET acepta environment (predeterminado 1), requiere sri:read y alcance de sucursal.
PUT conserva sri:write, autorización de sucursal y auditoría sri.configure.

Actualización V20: PUT pasa a exigir sri:configure; sri:write se reserva a operar
facturas. Se conserva autorización de sucursal y la auditoría. Ver
[separación de administración](SRI-ADMINISTRATION-2026-10-19.md).

V19 no rellena perfiles para registros existentes ni toca los XML. Una configuración
tiene un intervalo actual; no es un catálogo completo de cambios históricos de régimen.
La declaración de perfil es una restricción del adaptador del software, no un código
oficial SRI y no se inserta como una nueva etiqueta en el XML. Otros perfiles no son
aceptados por este contrato. Las tasas IVA y obligación contable siguen separadas.

La fila de configuración se bloquea para lectura compartida durante emisión para que
una actualización concurrente espere al cierre de la transacción. No se modifica
el contrato de las facturas ni se reemiten documentos ya guardados.

Submit del script local comprueba también perfil e intervalo antes de solicitar la
confirmación de transmisión, y muestra el perfil declarado junto al resumen. Esto
protege el procedimiento oficial incluso si la factura fue generada antes de V19.
Las consultas de autorización continúan disponibles para recuperar respuestas sin
crear otro documento. El recorrido interactivo del script requiere validación local
con el propietario; no se ejecuta con su certificado durante la suite.

## Fuentes y límites

[Portal oficial SRI](https://www.sri.gob.ec/facturacion-electronica), revisado el
2026-10-19, conserva ficha offline 2.34, julio 2026. Se mantiene el generador y XSD
oficial 2.1.0 previamente revisados. No se agregan tasas ni reglas tributarias nuevas.
La declaración no demuestra habilitación ni titularidad del certificado; eso requiere
comprobación local y aceptación oficial. Producción permanece bloqueada.

## Verificación

`target-fiscal-profile-final-20261019.log`: clean test verify BUILD SUCCESS,
5:25, terminado 2026-10-19 14:52:35 -05:00. **130 pruebas, cero fallos, errores
u omitidas**. JaCoCo: 1199/1405 líneas (85,34 %), 529/797 ramas (66,37 %).
Incluye ausencia de perfil, vigencia inclusiva y vencida, rollback de numeración/intención,
inmutabilidad/replay, autorización HTTP y bloqueo concurrente real en PostgreSQL.

Primera ejecución `target-fiscal-profile-20261019.log`: 129 pruebas, un fallo,
cero errores/omitidas. La prueba de consulta de configuración de empresa ajena
esperaba 403; el contrato vigente devuelve 404 para ocultar su existencia. Se corrige
la expectativa a 404 sin cambiar ni relajar autorización. La repetición completa anterior
incluye una nueva prueba de concurrencia para la configuración durante generación.

`target-http-fiscal-profile-20261019.log`: aceptación Docker/HTTP PASS, salida 0,
OpenAPI exportado. Configuración fiscal persistida y consultada por HTTP antes de emitir.
Proyecto temporal facturacion-acceptance-5aa5205b0d8a eliminado exclusivamente por el
script. V1–V19 desde vacío y upgrade V7–V19 verificados; no se modificaron bases existentes.
Scripts PowerShell: sintaxis válida; Submit interactivo sigue pendiente del propietario.

Retrospectiva: no rellenar datos fiscales por inferencia exige una actualización explícita
del frontend, documentada, pero evita emitir nuevas facturas con un régimen supuesto.
Quedan fuera otros perfiles, validación del registro real y certificación oficial.
