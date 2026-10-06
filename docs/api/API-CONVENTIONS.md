# Convenciones de API

## Base

Los endpoints de negocio utilizan:

`/api/v1`

## JSON

- JSON UTF-8.
- Fechas y horas en ISO-8601.
- UUID en representación textual.
- Campos de respuesta en camelCase.

## Éxito

Las respuestas de creación y consulta devolverán el recurso directamente mientras el contrato sea simple. Para listados se utilizará posteriormente un contrato paginado común.

## Errores

Los errores deberán incluir como mínimo:

- timestamp
- status
- error
- message
- path

Las validaciones deberán identificar los campos inválidos cuando corresponda.

## HTTP

- `200 OK`: consulta/actualización exitosa.
- `201 Created`: creación exitosa.
- `204 No Content`: operación sin cuerpo.
- `400 Bad Request`: entrada inválida.
- `401 Unauthorized`: autenticación requerida.
- `403 Forbidden`: autenticado pero sin autorización.
- `404 Not Found`: recurso inexistente o no visible en el contexto.
- `409 Conflict`: conflicto de unicidad o estado.
- `500 Internal Server Error`: error no controlado.

## Seguridad

Nunca se devolverán contraseñas, hashes ni secretos. Los tokens solo se entregan en
respuestas explícitas de autenticación/renovación, con Cache-Control sin almacenamiento.
Ver [flujos de seguridad](SECURITY-FLOWS.md).
