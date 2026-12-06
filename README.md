# El Limoncito

Plataforma integral de análisis comercial, control operativo y toma de decisiones para el negocio "El Limoncito" (abarrotes y cerveza al mayoreo y menudeo).

Equipo 7 · Gestión de Proyectos de Software · Instituto Tecnológico de Oaxaca

## Tecnologías

- Java 17
- Spring Boot 3 (Web, Data JPA, Security, Validation)
- Thymeleaf y Bootstrap 5
- PostgreSQL 18
- Flyway para crear y versionar la base de datos

## Arquitectura en 3 capas

| Capa | Paquete |
|---|---|
| Presentación | `controlador` y `templates` |
| Negocio | `servicio` |
| Datos | `repositorio` y `modelo` |

## Cómo ejecutar

1. Crear una base de datos vacía en PostgreSQL llamada `el_limoncito`.
2. Si el usuario o la contraseña de PostgreSQL no son `postgres`, definir las variables de entorno `DB_USUARIO` y `DB_CONTRASENA`.
3. Abrir el proyecto en IntelliJ IDEA o VS Code (con Extension Pack for Java) y ejecutar `ElLimoncitoApplication`, o en terminal `mvn spring-boot:run`. Flyway crea las tablas al iniciar.
4. Abrir http://localhost:8080

## Usuarios de prueba

Contraseña de todos: `Limoncito2026` (cambiarla en "Cambiar contraseña").

| Usuario | Rol |
|---|---|
| admin | Administrador |
| gerente | Gerente General |
| cajero | Ventas |
| almacen | Almacén |

## Sprint 2

| Módulo | Historias | Responsable |
|---|---|---|
| Proyecto base y envases retornables | HU-10.1 a HU-10.4 | José Ángel Antonio |
| Usuarios, roles y bitácora | HU-2.1 a HU-2.4 | Enlil Aparicio |
| Inicio de sesión | HU-1.1 a HU-1.4 | Irvin Montero |
| Categorías y productos | HU-5.1 a HU-5.4, HU-4.1 a HU-4.4 | Levi Pérez |
| Proveedores y entradas de mercancía | HU-6.1 a HU-6.4, HU-8.1 a HU-8.4 | Moisés Pascual |
| Existencias | HU-11.1 a HU-11.4 | Irvin Montero |
| Mermas | HU-9.1 a HU-9.4 | Ingrid Arcadio |

## Sprint 3

| Módulo | Historias |
|---|---|
| Clientes, ventas y carrito | HU-7.x, HU-12.x |
| Comprobantes | HU-13.x |
| Depósito y devolución de envases | HU-10.x |

## Sprint 4

| Módulo | Historias |
|---|---|
| Bitácora con filtros y exportación | HU-3.1 a HU-3.4 |
| Panel de control y reportes en PDF y Excel | HU-14.1 a HU-14.4 |
| Predicción de ventas con inteligencia artificial | HU-15.1 a HU-15.4 |
| Sugerencias de pedido y pedido en PDF | HU-16.1 a HU-16.4 |
| Respaldo y restauración de la base de datos | HU-17.1 a HU-17.4 |

Correcciones de la revisión del Reporte 3:

- Usuarios y roles: columna de acciones y "Eliminar" en lugar de "Dar de baja".
- Nombre solo con letras; contraseña de 8 a 15 caracteres con número y carácter especial (# $ @ &); campo para repetir la contraseña con confirmación en pantalla; usuario no repetido.
- Gerente General: al iniciar sesión debe leer las notificaciones pendientes antes de continuar y recibe avisos en tiempo real (stock bajo, mermas, devoluciones por autorizar, sugerencias).
- Almacén da de alta y modifica productos y categorías; el Gerente General solo los consulta.
- Cajero: no ve existencias; inicia la devolución de envases y el Gerente General la autoriza o la rechaza.

## Sprint 5: pruebas y cierre

Pruebas integrales con los cuatro roles, pruebas de aceptación de las fichas y corrección de 19 defectos (ver `pruebas/pruebas_sprint5.py`):

- Páginas de error propias en español (403, 404, 400 y 500) y aviso en lugar de error al descargar un respaldo que ya no existe.
- Mensajes claros para números fuera de rango y precios con demasiadas cifras.
- Un doble clic ya no registra dos ventas ni duplica registros; teléfono de cliente y nombre de proveedor únicos también en la base de datos.
- La sesión se cierra a los 15 minutos sin actividad, con aviso un minuto antes; al cerrar sesión se avisa si hay una venta sin cobrar o datos sin guardar; el cierre queda en la bitácora.
- El inicio de sesión indica los intentos restantes; la cuenta nueva cambia su contraseña al entrar y, al cambiarla, se pide iniciar sesión de nuevo.
- Confirmación antes de dar de baja, eliminar o cancelar, con aviso si el producto aún tiene existencia.
- Aviso de fechas invertidas en entradas y mermas, enlace de la alerta de stock mínimo a la sugerencia de pedido, historial por tipo de envase, proveedor en la entrega de vacíos y bitácora de los movimientos de envases.

Documentación: `docs/manual_usuario.md` y `docs/documentacion_tecnica.md`. Despliegue: carpeta `despliegue` y perfil `produccion`.

## Predicción, sugerencias y respaldos

- La predicción usa Python (`ia/predecir.py`). Instalar una vez las librerías con `pip install -r ia/requirements.txt`. Si el comando no es `python3`, cambiar `limoncito.ia.python` en `application.properties`.
- Los respaldos usan `pg_dump` y `pg_restore` de PostgreSQL. Si no están en el PATH, indicar su ruta completa en `limoncito.respaldo.pg-dump` y `limoncito.respaldo.pg-restore`. Se guardan en la carpeta `respaldos`.
- El respaldo automático diario se configura desde Administración > Respaldos.

## Datos históricos de prueba

Para probar el sistema se pueden cargar 52 productos de 10 categorías, tres clientes, ocho proveedores, existencias (algunas por debajo del mínimo), mermas y ventas simuladas desde mayo hasta el día anterior arrancando con el perfil `demo`:

```
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

El script de selección del modelo está en la carpeta `ia` (ver `ia/LEEME.md`).
