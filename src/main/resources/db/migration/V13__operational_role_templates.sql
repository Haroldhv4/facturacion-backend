INSERT INTO app.roles(id,code,name) VALUES
 ('b46f6500-1000-4000-8000-000000000001','CATALOG_MANAGER','Catalog manager'),
 ('b46f6500-1000-4000-8000-000000000002','STOCK_MANAGER','Stock manager'),
 ('b46f6500-1000-4000-8000-000000000003','PURCHASER','Purchaser'),
 ('b46f6500-1000-4000-8000-000000000004','SALES_OPERATOR','Sales operator'),
 ('b46f6500-1000-4000-8000-000000000005','CASHIER','Cashier'),
 ('b46f6500-1000-4000-8000-000000000006','SRI_OPERATOR','Electronic invoice operator'),
 ('b46f6500-1000-4000-8000-000000000007','REPORT_VIEWER','Report viewer');
INSERT INTO app.role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM app.roles r CROSS JOIN app.permissions p WHERE
 (r.code='CATALOG_MANAGER' AND p.code IN('catalog:read','catalog:write')) OR
 (r.code='STOCK_MANAGER' AND p.code IN('catalog:read','inventory:read','inventory:write')) OR
 (r.code='PURCHASER' AND p.code IN('catalog:read','purchase:read','purchase:write','inventory:read','inventory:write')) OR
 (r.code='SALES_OPERATOR' AND p.code IN('catalog:read','customer:read','customer:write','commercial:read','commercial:write','inventory:read','inventory:write')) OR
 (r.code='CASHIER' AND p.code IN('commercial:read','purchase:read','payment:read','payment:write')) OR
 (r.code='SRI_OPERATOR' AND p.code IN('commercial:read','sri:read','sri:write')) OR
 (r.code='REPORT_VIEWER' AND p.code='report:read');
