\# Facturación Electrónica Backend



Backend del sistema ERP multiempresa y multisucursal para Ecuador.



\## Descripción



Backend principal de una plataforma de gestión empresarial y facturación electrónica orientada a negocios ecuatorianos.



El sistema será:



\- Multiempresa.

\- Multisucursal.

\- Modular.

\- Seguro.

\- Auditable.

\- Orientado a API REST.

\- Integrable con frontend React.

\- Preparado para integración con los servicios de facturación electrónica del SRI.



\## Stack tecnológico



\- Java 25

\- Spring Boot 4.1.1

\- Spring Web MVC

\- Spring Data JPA

\- Spring Security

\- Bean Validation

\- PostgreSQL 18

\- Flyway

\- Maven

\- Docker / Docker Compose

\- Actuator



\## Módulos previstos



\- Empresas

\- Sucursales

\- Usuarios

\- Roles y permisos

\- Clientes

\- Proveedores

\- Productos y servicios

\- Inventario

\- Bodegas

\- Compras

\- Ventas

\- Facturación electrónica

\- Notas de crédito

\- Notas de débito

\- Retenciones

\- Guías de remisión

\- Pagos

\- Cuentas por cobrar

\- Cuentas por pagar

\- Cajas

\- Puntos de emisión

\- Reportes

\- Auditoría

\- Configuración empresarial



\## Arquitectura



El backend seguirá una arquitectura modular orientada al dominio.



La arquitectura se documentará en:



`docs/architecture/ARCHITECTURE.md`



Las decisiones arquitectónicas se registrarán en:



`docs/decisions/ADR.md`



\## Base de datos



PostgreSQL es la base de datos principal.



Los cambios estructurales se realizarán mediante migraciones Flyway.



Las migraciones se encuentran en:



`src/main/resources/db/migration`



No se deben realizar cambios estructurales manuales que no estén representados mediante una migración versionada.



\## Multiempresa



El aislamiento entre empresas es un requisito fundamental.



Toda información empresarial deberá estar asociada correctamente a su empresa y, cuando corresponda, a su sucursal.



El backend deberá impedir el acceso entre empresas no autorizadas.



\## API



El backend expondrá APIs REST para el frontend React y otros clientes autorizados.



Se establecerán estándares para:



\- Respuestas exitosas.

\- Errores.

\- Validaciones.

\- Paginación.

\- Identificadores.

\- Fechas y horas.

\- Auditoría.

\- Autenticación.

\- Autorización.



\## Seguridad



Spring Security será utilizado como base de seguridad.



La autenticación y autorización definitiva se implementarán durante los siguientes sprints.



Las credenciales generadas automáticamente por Spring Security son únicamente para desarrollo y no deben utilizarse en producción.



\## Desarrollo



El proyecto utiliza metodología Scrum.



La planificación y seguimiento se encuentra en:



`docs/development/SCRUM.md`



\## Estado



\### Sprint 0 — Configuración técnica



\*\*Estado: COMPLETADO\*\*



Se validó:



\- Java

\- Maven

\- Spring Boot

\- PostgreSQL

\- Docker

\- Flyway

\- JPA

\- Spring Security

\- Actuator

\- Conexión con PostgreSQL

\- Primera migración

\- Compilación

\- Pruebas

\- Endpoints de Actuator



\### Sprint 1 — Fundaciones del backend



\*\*Estado: EN PREPARACIÓN\*\*



Objetivo:



Construir la base arquitectónica, empresarial y de seguridad sobre la cual se desarrollarán los módulos posteriores.



\## Ejecución local



Iniciar PostgreSQL:



```powershell

docker compose up -d

