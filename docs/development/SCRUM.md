# Scrum

## Sprint 0 - Configuración técnica

Estado: COMPLETADO

### Objetivos

- Preparar entorno Java
- Preparar Maven
- Crear proyecto Spring Boot
- Configurar PostgreSQL
- Configurar Docker
- Configurar Flyway
- Configurar JPA
- Configurar Security
- Configurar Actuator
- Crear primera migración
- Verificar compilación
- Verificar tests
- Verificar conexión con PostgreSQL
- Verificar endpoints de Actuator

### Resultado

Sprint completado correctamente.

---

# Sprint 1 - Fundaciones del backend

Estado: PLANIFICADO

## Objetivo

Construir la base arquitectónica y multiempresa del sistema.

## Backlog inicial

- [ ] Definir arquitectura modular definitiva
- [ ] Definir convenciones de código
- [ ] Definir estándar de respuestas API
- [ ] Definir manejo global de errores
- [ ] Definir estrategia de auditoría
- [ ] Definir identificadores
- [ ] Diseñar Company
- [ ] Diseñar Branch
- [ ] Diseñar User
- [ ] Diseñar Role
- [ ] Diseñar Permission
- [ ] Diseñar relación usuario-empresa
- [ ] Diseñar relación usuario-sucursal
- [ ] Crear migraciones
- [ ] Crear entidades
- [ ] Crear repositories
- [ ] Crear services
- [ ] Crear DTOs
- [ ] Crear controllers
- [ ] Crear pruebas
- [ ] Documentar endpoints
- [ ] Preparar contrato inicial para frontend

## Criterios de aceptación

El Sprint 1 se considerará terminado cuando:

1. Una empresa pueda registrarse.
2. Una empresa pueda tener varias sucursales.
3. Un usuario pueda estar asociado a una empresa.
4. Los permisos puedan modelarse.
5. Las consultas respeten el aislamiento empresarial.
6. Existan pruebas automatizadas.
7. Las APIs tengan respuestas consistentes.
8. Las migraciones sean reproducibles.
9. La documentación esté actualizada.
10. El frontend pueda consumir los primeros endpoints.