# RIDE PDF y verificación SRI — 2026-10-19

Incremento de los sprints C/D y F. No constituye aceptación oficial ni cierre de todo
el ERP. Permanece el backlog abierto registrado en AUDIT-2026-10-18.

## Objetivo e historias

- Como operador autorizado, descargar un RIDE PDF únicamente cuando la factura esté
  autorizada, conservando empresa/sucursal, valores, clave y ambiente de pruebas.
- Como auditor, rechazar una respuesta que altere espacios firmados, no solo importes.
- Como operador, cancelar solicitudes SOAP que excedan el tiempo total configurado.
- Como responsable QA, repetir aceptación y conservar evidencias sin secretos reales.

## Cambios y criterios

- PDFBox 3.0.8, fuente embebida, paginación de detalles, encabezado de pruebas por página.
  No se interpreta HTML ni se descargan recursos externos. Endpoint ride.pdf adicional;
  el contrato HTML permanece disponible. Sin migración nueva (V17 sigue siendo la última).
- Lista explícita de algoritmos y transformaciones permitidos en verificación de firma;
  la excepción SHA1 requerida por interoperabilidad no permite XSLT/XPath arbitrarios.
- La comparación de XML autorizado conserva espacios entre elementos firmados.
- Timeout de cuerpo SOAP: prueba de future pendiente verifica cancelación y error saneado.
- Script Download incorpora PDF y hashes. Instrucciones de producción/worker corregidas.
- CI preparado como workflow_dispatch, sin ejecución automática ni uso de secretos;
  ejecución remota pendiente de decisión del propietario sobre cuota/costo.

## Defectos encontrados durante desarrollo

1. La primera ejecución tuvo 114 pruebas correctas pero falló en la segunda compilación
   del ciclo test/verify porque se añadieron fuentes PDF antes de su dependencia.
   No se considera build aprobado. Log target-sri-strict-20261019.log.
2. La siguiente ejecución tuvo 117 pruebas, una fallida: la prueba anónima de MockMvc
   heredaba el SecurityContext autenticado del fixture. Se limpió explícitamente el
   contexto antes de la petición anónima, sin retirar la aserción 401. Se añadió
   la misma verificación HTTP real. Log target-ride-20261019.log.
3. Revisión visual inicial: descripción e importes de un detalle podían separarse entre
   páginas. Se reserva espacio para ambos antes de dibujarlos. La muestra posterior,
   80 detalles y cinco páginas, fue inspeccionada completa, sin cortes ni superposición.

## Pendientes que no se ocultan

Certificado legítimo, identidad/representación, régimen del emisor y autorización SRI
requieren comprobación local oficial. Falta cerrar ampliaciones ERP, recuperación de
contraseña no autenticada, otros comprobantes, carga representativa de un despliegue
real y revisión independiente de seguridad. El smoke de carga no dimensiona producción.

## Evidencias HTTP y carga ejecutadas

- target-http-ride-20261019.log: exit 0; PASS ERP, HARDENING y aceptación general.
  Incluye PDF anónimo 401, PDF sin autorización 409 y sustitución multiempresa 404.
- target-http-load-20261019.log: exit 0; mismos recorridos y 40 consultas de reportes,
  cuatro simultáneas, cero respuestas inconsistentes, p95 2107,92 ms. Windows/Docker
  local con otras verificaciones en curso; no usar ese valor como SLA ni capacidad.
- Ambos proyectos Compose temporales fueron eliminados por su propio script,
  incluidos únicamente sus volúmenes. Instalaciones persistentes preservadas.
- target-ride-final-20261019.log volvió a fallar la aserción anónima: limpiar solo
  SecurityContextHolder no elimina TestSecurityContextHolder. La corrección incluye
  ambos. target-ride-auth-regression.log pasó la prueba aislada (1 prueba, sin fallos).
  Suite limpia completa posterior pendiente de registrar abajo.

## Cierre verificable del incremento

`./mvnw.cmd clean test verify`: BUILD SUCCESS, 3:57, finalizado 2026-10-19
09:10:30 -05:00. Surefire: 117 pruebas, 0 fallos, 0 errores, 0 omitidas.
JaCoCo: 1165/1370 líneas (85,04 %), 496/765 ramas (64,84 %).
Log: target-verified-20261019.log. OpenAPI exportado desde el backend Docker real.
La evidencia visual sintética está en target/ride-preview (se regenera con los tests).
Las regresiones previas fallidas permanecen registradas; no se retiraron validaciones.

Retrospectiva: no modificar fuentes mientras se ejecuta clean test verify, incluido
su segundo recorrido de compilación; distinguir contexto de Spring Security Test del
contexto normal; comprobar paginación visual además de extraer texto del PDF.
Siguiente paso C/D: coherencia de rechazos de autorización y configuración tributaria
explícita; continúan abiertos los criterios ampliados del ERP y la validación oficial.
