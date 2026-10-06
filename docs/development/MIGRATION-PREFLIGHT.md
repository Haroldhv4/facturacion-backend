# Preflight de actualización sobre bases existentes

Antes de ejecutar Flyway en una instalación existente: backup comprobado y ventana de
despliegue. No ejecutar la suite contra esa instalación. No usar repair para ignorar errores.

Consultas de solo lectura sobre V1–V3:

```sql
-- V4: emails equivalentes que impedirían el índice único.
SELECT lower(trim(email)) AS normalized_email, count(*)
FROM app.users GROUP BY lower(trim(email)) HAVING count(*) > 1;

-- V5: usuarios asignados a sucursales sin membresía empresarial.
SELECT ub.user_id, ub.branch_id, b.company_id
FROM app.user_branches ub JOIN app.branches b ON b.id=ub.branch_id
LEFT JOIN app.user_companies uc ON uc.user_id=ub.user_id AND uc.company_id=b.company_id
WHERE uc.user_id IS NULL;

-- Roles globales heredados que requieren decisión explícita de alcance.
SELECT ur.user_id, r.code FROM app.user_roles ur JOIN app.roles r ON r.id=ur.role_id;
```

Si hay filas en las dos primeras consultas, resolver su significado antes de actualizar.
No borrar identidades ni asignar empresas automáticamente. Roles legacy no conceden
permisos después de la actualización; asignar company_user_roles solo con autorización
administrativa verificada. Esto puede dejar usuarios históricos sin acceso empresarial
hasta que se revisen sus concesiones; es una denegación intencional, no un bootstrap público.

Una vez actualizada: revisar flyway_schema_history, arranque con ddl-auto=validate,
smoke en entorno de staging y contratos nuevos (branches ahora paginado).
V7 agrega clientes sin modificar datos históricos. Rollback de aplicación requiere revisar
compatibilidad del esquema; no se incluyen down migrations destructivas.
