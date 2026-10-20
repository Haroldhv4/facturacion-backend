# Incremento E/F: ciclo de vida de certificación en Windows

Objetivo: arrancar y recuperar una instalación sin perder datos ni regenerar la
clave maestra. Historia: como propietario quiero detener y reiniciar certificación
sin repetir bootstrap ni exponer secretos. No requiere una migración nueva.

## Defectos y criterios de aceptación

- A11, media: health puede estar UP antes del commit del usuario bootstrap. Retirar
  bootstrap en ese instante deja una instalación sin administrador. Ahora se espera
  health y existencia del usuario; después de recrear backend se espera health otra vez.
- A12, media: una interrupción después del commit y antes de guardar Initialized
  dejaba el estado local atrasado. Se consulta la base antes de bootstrap y se retira
  la contraseña inicial cuando ya existen usuarios, sin modificar sus credenciales.
- Criterios: login real, empresa persistida tras Stop/Start, misma clave maestra,
  DPAPI sin contraseña/clave en texto plano, recuperación del indicador interrumpido,
  red SRI bloqueada y limpieza limitada a los recursos propios de la prueba.

## Ejecución y resultado

Windows 11, PowerShell 7, Docker Desktop Linux, 2026-10-19:

```powershell
pwsh -NoProfile -File scripts/acceptance-certification-environment.ps1
```

PASS, salida 0. Log local target-certification-lifecycle-20261019.log.
Proyecto facturacion-certification-test-92d29bbf08a7 eliminado junto a su volumen y
almacén sintético. Se verificó HTTP contra backend/PostgreSQL reales, no mocks.
Los puertos de esta prueba son 18881/55451; ejecutar una instancia a la vez.
No se tocó el almacén del propietario ni la base de desarrollo.

La opción AcceptanceId está reservada al harness: proyecto aleatorio, almacén en
target y prohibición de EnableCertificationNetwork. El modo normal conserva su
proyecto persistente y almacén DPAPI en LocalAppData. Stop nunca elimina volúmenes.

Retrospectiva: comprobar health no basta para confirmar tareas de inicialización.
Se agregó evidencia de persistencia y recuperación, además de disponibilidad HTTP.
Pendiente externo: certificado legítimo, identidad/habilitación y transmisión
confirmada por el propietario. DPAPI no sustituye un respaldo recuperable en otro
equipo; conservar la clave maestra en un gestor seguro sigue siendo obligatorio.
