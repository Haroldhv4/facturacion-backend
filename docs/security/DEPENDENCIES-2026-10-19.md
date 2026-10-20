# Revisión reproducible de dependencias

Inventario real de ejecución: 112 coordenadas Maven distintas. OSV devolvió
17 asociaciones paquete/aviso (10 avisos únicos) con las versiones administradas
originalmente por Spring Boot 4.1.1. Evidencia pública saneada:
[resultado inicial](dependency-audit-before-2026-10-19.json).

Se mantienen Java 25 y Boot 4.1.1. Se actualizan parches compatibles de las mismas
familias mediante propiedades BOM: Jackson 2.21.5 -> 2.21.7, Jackson 3.1.5 -> 3.1.7,
Tomcat 11.0.24 -> 11.0.25. No se desactivan controles para ocultar avisos.

## Referencias revisadas

- [FasterXML Jackson 3.1.7](https://github.com/FasterXML/jackson-databind/releases/tag/jackson-databind-3.1.7)
- [FasterXML Jackson 2.21.7](https://github.com/FasterXML/jackson-databind/releases/tag/jackson-databind-2.21.7)
- [Avisos Tomcat 11](https://tomcat.apache.org/security-11.html)
- [OSV consulta por lotes y paginación](https://google.github.io/osv.dev/post-v1-querybatch/)
- [Maven dependency:tree](https://maven.apache.org/plugins/maven-dependency-plugin/tree-mojo.html)

Los avisos incluyen agotamiento de recursos y validación de tipos en Jackson y
problemas de autenticadores nativos de Tomcat. El backend usa Spring Security con
tokens, no autenticación FORM/DIGEST de Tomcat; esto limita algunos escenarios, pero
no se usa como motivo para conservar las versiones señaladas. No se afirma haber
demostrado explotación de cada aviso contra esta aplicación.

## Reproducción (PowerShell 7)

```powershell
.\mvnw.cmd org.apache.maven.plugins:maven-dependency-plugin:3.11.0:tree '-Dscope=runtime' '-DoutputType=json' '-DoutputFile=target/dependencies-runtime.json'
if ($LASTEXITCODE -ne 0) { throw 'Inventario fallido' }
pwsh -File scripts/dependency-audit.ps1
pwsh -File scripts/dependency-audit.ps1 -Online
```

Sin Online solo inventaría y marca NOT_QUERIED. Online consulta api.osv.dev enviando
coordenadas/versiones de dependencias, no la raíz privada, fuentes, secretos ni datos
fiscales. Informe en target/dependency-audit.json. Un fallo de red/respuesta/paginación
marca INCOMPLETE y termina con error. FINDINGS también termina con código no cero.
La consulta respeta paginación por paquete; no confunde una respuesta parcial con éxito.

Alcance: dependencias Maven runtime, sin herramientas de build/tests, JDK, sistema
operativo ni imagen Docker. NO_KNOWN_FINDINGS no prueba ausencia de vulnerabilidades
desconocidas ni sustituye revisión de código y configuración. Repetir periódicamente.

## Resultados posteriores

Las versiones se resolvieron desde Maven Central. Nuevo inventario y consulta online:
**112 dependencias, cero avisos conocidos**, estado NO_KNOWN_FINDINGS.
[Resultado posterior](dependency-audit-after-2026-10-19.json), log local
target-dependency-audit-patched-20261019.log. No se aplicaron exclusiones ni supresiones.
Regresión ejecutada con los parches el 2026-10-19:

- `mvnw.cmd clean test verify`: BUILD SUCCESS, 5:16, 132 pruebas, cero fallos,
  errores u omitidas. Líneas 1199/1405 (85,34 %), ramas 529/797 (66,37 %).
  Log local: target-runtime-security-20261019.log.
- Docker/HTTP real y exportación OpenAPI: PASS, log
  target-http-runtime-security-20261019.log. Proyecto desechable eliminado.
- Smoke: 40 solicitudes, concurrencia 4, cero fallos, p95 2111,63 ms.
  No es una certificación de capacidad ni un SLA.
- Firma independiente .NET: cuatro casos PASS con certificado sintético,
  target-independent-security-20261019.log.

No se invocó SRI oficial ni se ejecutó CI remoto. El resultado OSV corresponde
al inventario y fecha del informe, no a futuras versiones de la base de avisos.
