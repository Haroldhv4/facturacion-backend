# Rechazos e interoperabilidad de firma — 2026-10-19

Sprint C/D, continuación del incremento RIDE. Sin nuevas migraciones (V17 vigente).

## Criterios y cambios

- NO AUTORIZADO/RECHAZADO solo hace terminal la factura cuando coincide la clave
  consultada, el comprobante firmado, el ambiente y una fecha válida. Respuestas
  incoherentes se conservan como intento y producen RETRY_PENDING, nunca rechazo
  irreversible de una factura distinta. Se audita sri.rejected con el actor.
- Pruebas de procesamiento concurrente verifican una firma y una recepción.
- Worker probado con iniciador distinto del creador: autorización atribuida al iniciador.
- Las instrucciones de procesamiento XML participan en canonicalización; no se ignoran
  al comparar el comprobante devuelto. Los comentarios quedan excluidos conforme al
  algoritmo usado por la firma.

## Hallazgo de interoperabilidad

La firma sintética Java pasaba JSR-105 pero .NET rechazaba únicamente el digest de
KeyInfo; SignedProperties y comprobante eran correctos. Diagnóstico con datos sintéticos,
coherente con [dotnet/runtime #99856](https://github.com/dotnet/runtime/issues/99856):
normalización de retornos de carro escapados en contenido firmado.

Se construye KeyInfo con Base64 sin saltos ANTES de calcular digests. Permanecen
RSA-SHA1, SHA1, canonicalización inclusiva y las tres referencias. Nunca se alteran
XML almacenados ni se reescriben firmas anteriores. No se deshabilita la verificación.

Verificación independiente: scripts/test-signature-offline.ps1 genera certificado
sintético y comprueba con .NET SignedXml la firma Java, alteración, IDs duplicados y
huella incorrecta. Cuatro casos ejecutados correctamente antes de la suite limpia final.
El script de certificación incorpora ese preflight con huella fijada localmente.
El flujo interactivo completo con certificado legítimo permanece NO ejecutado.

## Evidencia previa al último ajuste

Suite target-sri-rejection-20261019.log: BUILD SUCCESS, 3:41, 121 pruebas, cero fallos,
errores u omitidas; 85,13 % líneas y 65,41 % ramas. Tras el cambio de KeyInfo pasaron
cinco tests Pkcs12SignerTest y cuatro casos independientes .NET. La cobertura del test
selectivo no se usa por mezclar datos de ejecución de clases anteriores.

## Verificación final del incremento

`target-sri-crossverified-20261019.log`: `clean test verify`, BUILD SUCCESS,
3:21, finalizado 2026-10-19 09:25:54 -05:00. Surefire: **122 pruebas,
0 fallos, 0 errores, 0 omitidas**. JaCoCo: 1181/1386 líneas (**85,21 %**),
504/769 ramas (**65,54 %**). La repetición independiente posterior a clean,
`target-independent-final-20261019.log`, pasó sus cuatro casos .NET.

Retrospectiva: verificar con una segunda implementación descubrió una incompatibilidad
que la autoverificación Java no detectaba. Conservar ambas verificaciones en la
aceptación. No se ejecutó CI remoto ni se transmitió al SRI. Los scripts interactivos
con certificado legítimo y la aceptación oficial continúan pendientes.

## Fuentes y límites vigentes

Ficha oficial SRI 2.34, sección 7: ejemplos de autorizado y rechazado conservan clave
consultada, fecha, ambiente y comprobante. Portal oficial reconsultado 2026-10-19:
https://www.sri.gob.ec/facturacion-electronica. La prueba independiente acredita integridad
criptográfica con certificado sintético; no habilitación, régimen ni autorización SRI.
