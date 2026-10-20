# ADR-009 — Preparación durable y certificación explícita

Fecha: 2026-10-18. Sustituye las garantías de recuperación y activación de producción de ADR-008.

Una transacción que incluye firma, SOAP e intentos puede revertirse después de que el
SRI reciba el documento. Por ello process confirma primero la firma y el iniciador en
una transacción local. El segundo paso bloquea la factura, consulta autorización y solo
entonces puede llamar recepción. El worker recupera una intención persistida; nunca
firma ni inicia facturas sin esa intención. Una interrupción conserva los mismos bytes.

Se conservan bloqueos por factura durante el intercambio; no se afirma capacidad ilimitada.
La consulta previa añade una llamada en el primer envío para eliminar la ambigüedad entre
primera ejecución y recuperación. Cada llamada completa se acota a 30 segundos y 4 MB.
Producción está bloqueada en transporte incluso con configuración accidental true.

sign y authorization-query son operaciones separadas con sri:write y alcance de sucursal.
sign no inicia cola; query nunca recibe ni crea otro comprobante. El procedimiento Windows
mantiene worker apagado y exige confirmación exacta antes de process. API process conserva
su contrato para clientes autorizados, por lo que no debe exponerse a automatismos no aprobados.

No se acepta una autorización buscando campos dispersos por toda la respuesta: se requiere
un único registro AUTORIZADO coherente, fecha con zona horaria, ambiente y XML equivalente
al firmado persistido. Se conservan respuesta completa y metadatos consultables en DB.
El RIDE sigue condicionado al estado autorizado; no se presenta HTML como PDF servidor.

V17 es aditiva. No inventa datos de autorización ni iniciadores de trabajos anteriores.
Esos trabajos necesitan process explícito tras actualizar; documentos y claves se preservan.

Verificación criptográfica local: clave pública fijada al certificado seleccionado, IDs
únicos, referencias internas, validación completa de firma y referencias antes de persistir.
SHA1/RSA se conserva por ficha 2.34 sección 6.8. No equivale a confianza CA, revocación,
representación legal ni compatibilidad comprobada con un certificado legítimo ante SRI.

Scripts locales guardan secretos con DPAPI del usuario Windows, fuera del repositorio;
variables de contenedor son accesibles a administradores de Docker. Se requiere respaldo
seguro separado de la clave AES. Rotación automática y gestor de secretos productivo no
se consideran implementados por este procedimiento local.

## Ampliación 2026-10-19

RIDE PDF servidor implementado, sujeto a autorización y alcance empresarial/sucursal,
con marca visible de pruebas. HTML permanece disponible. La verificación independiente
.NET utiliza una huella pública fijada localmente; el certificado sintético se usa solo
en pruebas. Esto no sustituye aceptación oficial ni valida la representación del firmante.

Los metadatos V17 ahora tienen una consulta API local protegida. El historial de intentos
devuelve códigos numéricos acotados y estado/fecha; se excluyen cuerpos SOAP y texto libre
porque pueden contener datos fiscales privados. V18 indexa el patrón de consulta por
empresa/factura/id sin cambiar documentos históricos. Consultar no inicia procesamiento.

V19 exige declarar el perfil soportado y su intervalo antes de una nueva emisión.
No se deriva régimen del RUC ni se aplica la declaración del propietario a otros
inquilinos. La configuración vigente se bloquea durante la generación; los documentos
existentes mantienen el XML y los replays no vuelven a calcularlo. Es una validación
adicional incompatible para PUT de configuración; el frontend debe recoger la declaración
explícita. No incorpora soporte para perfiles adicionales ni fija tarifas tributarias.

V20 separa sri:configure de sri:write. La administración del certificado y la declaración
fiscal pertenecen inicialmente al administrador de la empresa; operar una sucursal no
implica poder reemplazar la clave de toda la empresa. La autorización se comprueba en
cada petición y empresa, conservando auditoría y sin modificar los paquetes cifrados.
