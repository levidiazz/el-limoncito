# Pruebas automatizadas

## Sprint 5

`pruebas_sprint5.py` recorre el flujo completo del negocio con los cuatro roles (proveedor, producto, entrada, venta con depósito, devolución autorizada, entrega de vacíos, panel, reportes, bitácora y respaldo), revisa la matriz de permisos, comprueba los 19 defectos corregidos, la aceptación de fichas del Sprint 2 y el tiempo de respuesta de 15 pantallas (RNF-001). Se ejecuta igual que la del Sprint 4.

## Sprint 4

Recorre el sistema en ejecución como lo haría cada rol y comprueba las correcciones de la revisión y las historias del Sprint 4: lectura obligatoria de notificaciones del gerente, almacén y catálogo, cajero sin existencias y devolución con autorización, validaciones de usuarios y contraseñas, bitácora, panel, reportes en PDF y Excel, predicción, sugerencias de pedido y respaldos.

## Cómo ejecutarlas

1. Instalar la librería una vez: `pip install requests`.
2. Arrancar el sistema con una base nueva y el perfil `demo`: `mvn spring-boot:run -Dspring-boot.run.profiles=demo`.
3. En otra terminal, desde la carpeta del proyecto: `python3 pruebas/pruebas_sprint4.py`.

Cada prueba imprime `PASS` o `FAIL`, y al final el total. Las pruebas crean datos (un usuario, un producto, una venta), por lo que para repetirlas conviene empezar con la base vacía.
