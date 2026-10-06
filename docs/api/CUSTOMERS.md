# Clientes

Base: /api/v1/companies/{company}/customers. Requiere Bearer y membresía activa.
GET requiere customer:read; POST/PUT requieren customer:write. COMPANY_ADMIN incluye ambos.

## Solicitud POST / PUT

```json
{
  "personType": "NATURAL",
  "identificationType": "RUC",
  "identification": "1799999999001",
  "legalName": "Cliente de prueba",
  "tradeName": null,
  "email": "cliente@example.test",
  "phone": "0999999999",
  "address": "Quito",
  "status": "ACTIVE",
  "version": 0
}
```

Datos ilustrativos, no representan identificación tributaria verificada.
personType: NATURAL/LEGAL. identificationType: RUC/CEDULA/PASSPORT/FOREIGN.
POST exige estado ACTIVE y version=0; responde 201 y Location.
GET /{id} devuelve datos con id, companyId y version.
PUT /{id} reemplaza campos editables, requiere la versión obtenida en GET y responde 200.
Cambiar status a INACTIVE desactiva sin borrar historial. Conflicto de versión o unicidad: 409.
Un UUID de cliente bajo otra empresa devuelve 404, incluso si el usuario pertenece a ambas.

## Listado

GET ?page=0&size=20&q=nombre&status=ACTIVE&sort=legalName.
size 1–100, q hasta 100 caracteres; búsqueda literal parcial por nombre, sin interpretar %/_.
sort permitido: legalName, identification, createdAt, siempre con id para desempatar.
Respuesta: content, page, size, totalElements. No retorna entidades JPA.

## Validación de identificación

Formatos configurables: APP_IDENTIFICATION_RUC_PATTERN, APP_IDENTIFICATION_CEDULA_PATTERN,
APP_IDENTIFICATION_FOREIGN_PATTERN. Predeterminados: 13 dígitos, 10 dígitos y 3–30 caracteres
alfanuméricos/espacios/guiones, respectivamente. No verifican existencia, habilitación,
estado tributario ni titularidad. No se impone un algoritmo universal a RUC.
La confirmación oficial y políticas especializadas siguen pendientes.

Unicidad `(company_id,identification_type,identification)`; el mismo documento puede
existir en empresas distintas. Marcas UTC, @Version y auditoría de actor/operación/entidad.
