# Documentación técnica de El Limoncito

Versión 1.0.0 · Diciembre de 2026 · Equipo 7

## 1. Descripción general

El Limoncito es una aplicación web para un depósito de cerveza, refrescos y abarrotes. Integra el control operativo (inventario por lotes con PEPS, punto de venta, envases retornables) con el análisis de ventas (bitácora, panel, reportes) y una predicción de la demanda con aprendizaje automático que alimenta las sugerencias de pedido.

| Elemento | Tecnología |
|---|---|
| Lenguaje y plataforma | Java 17, Spring Boot 3.3.5 |
| Web y vistas | Spring MVC, Thymeleaf, Bootstrap 5.3, Chart.js 4.4.6 |
| Seguridad | Spring Security 6 (formulario, roles, BCrypt, CSRF) |
| Datos | PostgreSQL, Spring Data JPA (Hibernate 6), JdbcTemplate para reportes |
| Versionado de la base | Flyway (migraciones V1 a V6) |
| Exportación | OpenPDF 1.3.39 (PDF) y escritor XLSX propio |
| Predicción | Python 3.10+: pandas, NumPy, scikit-learn, psycopg2 |
| Respaldos | `pg_dump` y `pg_restore` |

## 2. Arquitectura

La aplicación sigue una arquitectura en tres capas dentro de un solo proceso:

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Presentación | `controlador`, `templates`, `static` | Recibe peticiones, valida formularios y arma las vistas |
| Negocio | `servicio` | Reglas del negocio, transacciones (`@Transactional`) y bitácora |
| Datos | `repositorio`, `modelo` | Entidades JPA y consultas a PostgreSQL |

Paquetes de apoyo: `seguridad` (configuración de Spring Security y manejadores de acceso), `web` (interceptores y datos comunes de las vistas), `formulario` (objetos de formulario con Bean Validation), `exportacion` (PDF y Excel) y `configuracion`.

El módulo de predicción corre fuera de la JVM: `PrediccionServicio` ejecuta `ia/predecir.py` con `ProcessBuilder`; el script lee las ventas de PostgreSQL, entrena o usa el modelo y guarda los resultados en las tablas `modelo_prediccion` y `prediccion`.

## 3. Estructura del repositorio

```
el-limoncito/
├── pom.xml                    Dependencias y versión (1.0.0)
├── src/main/java/mx/ellimoncito/
│   ├── controlador/           24 controladores
│   ├── servicio/              Reglas del negocio
│   ├── repositorio/           Repositorios JPA y consultas
│   ├── modelo/                17 entidades
│   ├── formulario/            Formularios con validaciones
│   ├── seguridad/             Spring Security
│   ├── web/                   Interceptores y avisos comunes
│   └── exportacion/           PDF y Excel
├── src/main/resources/
│   ├── application.properties             Configuración base
│   ├── application-demo.properties        Perfil con datos de demostración
│   ├── application-produccion.properties  Perfil para el negocio
│   ├── messages.properties                Mensajes de conversión de datos
│   ├── db/migration/          V1 a V6 (estructura)
│   ├── db/datos_prueba/       Scripts repetibles del perfil demo
│   ├── templates/             42 vistas Thymeleaf
│   └── static/                CSS, JavaScript y Chart.js
├── ia/                        Scripts de Python del modelo de predicción
├── pruebas/                   Pruebas automatizadas de los Sprints 4 y 5
├── despliegue/                Scripts de instalación e inicio
└── docs/                      Este documento y el manual de usuario
```

## 4. Base de datos

Flyway crea y actualiza la base al iniciar. Cada cambio de estructura se agrega como una migración nueva; nunca se modifica una migración ya aplicada.

| Migración | Contenido |
|---|---|
| V1 | Esquema inicial: roles, usuarios, catálogo, proveedores, clientes, ventas, lotes, movimientos, envases, bitácora y predicción |
| V2 | Datos iniciales: roles, usuarios de arranque, categorías y tipos de envase |
| V3 | Estado activo y nombre único de los tipos de envase |
| V4 | Contacto y estado activo de los proveedores |
| V5 | Sprint 4: módulo en la bitácora, notificaciones, autorización de devoluciones, sugerencias de pedido y configuración |
| V6 | Sprint 5: cambio obligatorio de contraseña, teléfono de cliente y nombre de proveedor únicos, proveedor en la entrega de envases |

La base tiene 21 tablas y la vista `v_existencia_producto`. El diccionario de datos completo está en los reportes integradores 3 y 4.

## 5. Seguridad

- Contraseñas cifradas con BCrypt; política de 8 a 15 caracteres con número y carácter especial (`# $ @ &`), sin contener el usuario.
- Bloqueo de la cuenta al tercer intento fallido seguido; el inicio de sesión indica los intentos restantes.
- Cambio de contraseña obligatorio en el primer inicio de sesión y después de que el Administrador la restablece (`CambioContrasenaInterceptor`).
- Sesión de 15 minutos de inactividad: `server.servlet.session.timeout=15m` en el servidor y un temporizador en `app.js` que avisa al minuto 14 y cierra la sesión al 15.
- Permisos por rol en `SeguridadConfig`: cada ruta pertenece a uno o más roles; el resto responde 403 con una página propia.
- Protección CSRF en todos los formularios y páginas de error sin detalles técnicos en el perfil de producción.
- Cada operación importante, incluidos los inicios y cierres de sesión, queda en la bitácora con su usuario, módulo y fecha.

## 6. Configuración

| Propiedad | Valor por defecto | Para qué sirve |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/el_limoncito` | Conexión a PostgreSQL |
| `DB_USUARIO` / `DB_CONTRASENA` | `postgres` / la de la instalación | Variables de entorno con las credenciales |
| `limoncito.ia.python` | `python3` | Intérprete de Python del modelo |
| `limoncito.respaldo.directorio` | `respaldos` | Carpeta de los respaldos |
| `limoncito.respaldo.pg-dump` / `pg-restore` | `pg_dump` / `pg_restore` | Ruta de las herramientas de PostgreSQL |
| `limoncito.negocio.*` | Datos del negocio | Encabezado del comprobante |
| `server.servlet.session.timeout` | `15m` | Tiempo de inactividad de la sesión |

Perfiles:

- **demo**: carga 52 productos, 8 proveedores, 3 clientes, existencias y ventas simuladas desde mayo de 2026. Sirve para presentar y probar.
- **produccion**: solo la estructura, sin datos de demostración; plantillas en caché, registro en `logs/el-limoncito.log` con 30 días de historial y sin detalles técnicos en los errores.

## 7. Despliegue en la computadora del negocio

Requisitos: Java 17 o posterior, PostgreSQL con `pg_dump` y `pg_restore` en el PATH, Python 3.10 o posterior y Maven 3.9 (solo para compilar).

macOS o Linux:

```bash
cd el-limoncito
bash despliegue/instalar.sh      # crea la base, instala Python y compila
bash despliegue/iniciar.sh       # inicia en http://localhost:8080
```

Windows:

```bat
cd el-limoncito
despliegue\instalar.bat
despliegue\iniciar.bat
```

Después de la primera ejecución:

1. Entrar como `admin` con la contraseña inicial y cambiarla.
2. Crear las cuentas reales del gerente, cajeros y encargado de almacén (cada uno cambiará su contraseña al entrar).
3. En **Respaldos**, activar el respaldo automático diario y elegir una hora en que el negocio esté cerrado.
4. Cuando haya historial de ventas, reentrenar el modelo desde **Modelo de predicción**.

Para presentar con datos de prueba: `mvn spring-boot:run -Dspring-boot.run.profiles=demo`.

## 8. Respaldo y recuperación

- Los respaldos se guardan en `respaldos/` con el nombre `respaldo_AAAAMMDD_HHMMSS_manual.dump` o `_automatico.dump` (formato personalizado de `pg_dump`).
- La restauración valida el archivo con `pg_restore --list`, pide la contraseña del Administrador, se hace en una sola transacción (`--single-transaction`) y cierra todas las sesiones.
- Se recomienda copiar cada semana el respaldo más reciente fuera de la computadora del negocio.

## 9. Pruebas

| Archivo | Qué comprueba | Resultado al cierre |
|---|---|---|
| `pruebas/pruebas_sprint4.py` | Historias del Sprint 4 y observaciones de la docente | 110 pruebas, 0 fallidas |
| `pruebas/pruebas_sprint5.py` | Flujo integral con los cuatro roles, permisos, defectos corregidos, aceptación de fichas del Sprint 2 y rendimiento | 82 pruebas, 0 fallidas |

Para ejecutarlas: iniciar la plataforma con el perfil demo y una base vacía, y en otra terminal `python3 pruebas/pruebas_sprint5.py` (requiere `pip install requests`).

## 10. Mantenimiento

- Un cambio de estructura de la base se agrega como `V7__descripcion.sql`.
- Una regla de negocio nueva va en el servicio del módulo, con su registro en la bitácora.
- Toda ruta nueva se declara en `SeguridadConfig` con los roles que la usan.
- Antes de subir cambios, ejecutar las pruebas de los Sprints 4 y 5.
- El modelo se reentrena desde la plataforma; para comparar modelos fuera de ella, usar `ia/seleccion_modelo.py` (ver `ia/LEEME.md`).
