# Incremento de certificación — 2026-10-19

Estado: verificado localmente; no aceptación oficial SRI ni preparación productiva.

## Evidencia ejecutada

- `./mvnw.cmd clean test verify`: BUILD SUCCESS, 4:08, 111 pruebas, cero fallos,
  errores u omitidas. Log local: `target-certification-20261019.log`.
- JaCoCo: 1070/1270 líneas (84,25 %); 462/721 ramas (64,08 %).
- PostgreSQL 18.6: migración desde cero V1–V17 y actualización V7–V17 con datos
  preservados. V1–V16 no modificadas.
- Backup/restore PostgreSQL en instalación desechable: dump custom, restauración,
  validación Flyway y recuperación de empresa y certificado sintético cifrado.
- `pwsh -NoProfile -File scripts/acceptance.ps1 -ExportOpenApi`: exit 0;
  PASS ERP, HARDENING y autenticación/organización/OpenAPI. Proyecto temporal
  `facturacion-acceptance-a42aba2bb0d1` eliminado, incluidos sus propios volúmenes.
  Ninguna base persistente eliminada. Log local: `target-http-20261019.log`.
- Scripts de certificación: análisis sintáctico PowerShell correcto; ejecución con
  certificado legítimo y emisión oficial NO realizadas. CI remoto NO ejecutado.

## Cambios y criterios comprobados

Contratos OpenAPI sin colisiones de direcciones/invitaciones/proveedores/reportes;
aceptación que fuerza SRI sin red y restaura el entorno del llamador; barrera contra
producción aun con flags habilitados; cuerpo SOAP limitado; autorización coherente
con XML, clave, ambiente y fecha; firma e intención de proceso durables antes de red;
consulta antes de retransmitir; firma offline y consulta separadas; certificado
sintético, expirado, incompatible, contraseña incorrecta y XML alterado cubiertos.

V17 añade evidencia de iniciador, inicio y autorización. El worker conserva el actor
iniciador. Falta prueba específica con iniciador distinto del creador. El límite de
cuerpo tiene regresión; falta ensayo de timeout total con respuesta lenta.

## Sprint y retrospectiva

Sprint A: criterios locales completados. C/D: incremento implementado y probado,
continúan abiertos perfil tributario, pruebas adicionales y validación oficial.
E: scripts preparados, operación persistente local pendiente de ensayo.
F: restore sintético probado; carga y revisión de dependencias pendientes.
B: pendiente cierre de ampliaciones comerciales. No se reclasifican estas tareas
como terminadas por la aprobación del incremento.

La firma debe permanecer idéntica después de una caída: se separó su persistencia
de la transacción de transporte. La cobertura se midió únicamente sobre una
compilación limpia sin cambios de fuentes durante la ejecución. Siguiente paso:
endurecer verificación del XML autorizado, RIDE PDF y completar brechas locales.
