# Manual de usuario de El Limoncito

Versión 1.0 · Diciembre de 2026 · Equipo 7

Este manual explica cómo usar la plataforma en el día a día. Está organizado por rol: cada persona solo necesita leer la parte de su rol y el apartado 1.

| Rol | Quién lo usa | Qué hace en la plataforma |
|---|---|---|
| Ventas (cajero) | Quien atiende la caja | Cobra ventas, registra clientes y solicita devoluciones de envases |
| Almacén | El encargado de bodega | Registra productos, entradas de mercancía, mermas y envases vacíos |
| Gerente General | El dueño del negocio | Consulta ventas, reportes, predicción y sugerencias; autoriza devoluciones |
| Administrador | El equipo de desarrollo | Administra usuarios, respaldos, bitácora y el modelo de predicción |

---

## 1. Para todos los roles

### 1.1 Iniciar sesión

1. Abre el navegador en la dirección de la plataforma (en la computadora del negocio: `http://localhost:8080`).
2. Escribe tu usuario y tu contraseña y pulsa **Entrar**.
3. Si te equivocas, la plataforma te dice cuántos intentos te quedan. Al tercer intento fallido seguido la cuenta se bloquea y solo el Administrador la desbloquea.

![Inicio de sesión](img/01_login.png)

La primera vez que entras con la contraseña que te dio el Administrador, la plataforma te pide cambiarla antes de continuar.

### 1.2 Cambiar contraseña

1. En el menú de la izquierda pulsa **Cambiar contraseña**.
2. Escribe tu contraseña actual, la nueva y otra vez la nueva. La nueva debe tener de 8 a 15 caracteres, al menos un número y un carácter especial (`#`, `$`, `@` o `&`), y no puede contener tu nombre de usuario.
3. Pulsa **Guardar**. La plataforma cierra tu sesión para que entres con la contraseña nueva.

![Cambiar contraseña](img/28_contrasena.png)

### 1.3 Cerrar sesión

Pulsa **Cerrar sesión** en la parte de abajo del menú. Si tienes una venta sin cobrar o datos capturados sin guardar, la plataforma te pregunta antes de salir.

Si dejas la plataforma 14 minutos sin moverla, aparece un aviso; al minuto 15 la sesión se cierra sola para que nadie use tu cuenta.

### 1.4 Notificaciones

La campana **Notificaciones** muestra cuántos avisos tienes sin leer (stock bajo, devoluciones por autorizar, cuentas bloqueadas, sugerencias nuevas). Los avisos llegan solos, sin recargar la página.

### 1.5 Campos y botones

- Los campos con asterisco rojo (`*`) son obligatorios y se llenan en orden: cada campo se habilita cuando el anterior está completo.
- Los botones verdes guardan o continúan; los rojos eliminan, dan de baja o rechazan. Antes de una acción que no se puede deshacer, la plataforma pide confirmación.
- Las listas muestran 10, 25, 50 o 100 registros por página.

---

## 2. Ventas (cajero)

![Inicio del cajero](img/02_inicio_cajero.png)

### 2.1 Registrar una venta

1. Pulsa **Nueva venta**.
2. Si el cliente está registrado, búscalo por nombre o teléfono y pulsa **Elegir**; su perfil (minorista, mayorista o distribuidor) decide el precio. Sin cliente, la venta es de mostrador.
3. Escanea o escribe el código del producto, indica la cantidad y pulsa **Agregar**. También puedes buscarlo por nombre.
4. Si el producto lleva envase retornable, la caja cobra el depósito; en ese caso hay que elegir cliente.
5. Escribe el efectivo recibido. La caja calcula el cambio.
6. Pulsa **Cobrar** una sola vez. La venta se guarda y aparece su detalle.

![Caja con el carrito](img/03_caja.png)

![Venta registrada](img/04_venta_registrada.png)

### 2.2 Imprimir el comprobante

En el detalle de la venta pulsa **Ver comprobante** y después **Imprimir**. El ticket tiene el folio, los artículos, el IVA, el total con letra y el código de barras. Desde **Ventas y comprobantes** se puede reimprimir cualquier comprobante.

![Comprobante](img/05_comprobante.png)

### 2.3 Registrar un cliente

1. Pulsa **Clientes** y después **Nuevo cliente**.
2. Escribe el nombre, el teléfono de 10 dígitos (no se puede repetir) y el perfil de precio.
3. Pulsa **Guardar**.

![Nuevo cliente](img/06_cliente_nuevo.png)

### 2.4 Solicitar la devolución de envases

1. Pulsa **Devolución de envases** y después **Solicitar devolución**.
2. Elige al cliente (solo aparecen los que tienen envases pendientes), el tipo de envase y la cantidad.
3. Envía la solicitud. El Gerente General la autoriza o la rechaza; cuando la autoriza, entrega al cliente el depósito que indica la pantalla.

![Solicitud de devolución](img/07_devolucion.png)

---

## 3. Almacén

![Inicio de almacén](img/08_inicio_almacen.png)

### 3.1 Consultar existencias

**Existencias** muestra cada producto con su existencia y su stock mínimo. Los productos bajo el mínimo aparecen en un recuadro amarillo. Con **Ver lotes** se ve cada lote con su caducidad; los lotes por caducar se resaltan.

![Existencias](img/09_existencias.png)

### 3.2 Registrar una entrada de mercancía

1. Pulsa **Entradas de mercancía** y después **Nueva entrada**.
2. Elige el proveedor, escribe el folio de su nota y pulsa **Continuar**.
3. Agrega cada producto recibido con su cantidad, su costo unitario y su fecha de caducidad.
4. Si te equivocaste, usa **Corregir** o **Quitar** mientras el lote no tenga ventas. **Cancelar entrada** descuenta todas sus unidades.

![Nueva entrada](img/10_entrada_nueva.png)

![Productos de la entrada](img/11_entrada_detalle.png)

### 3.3 Registrar una merma

1. Pulsa **Mermas** y después **Registrar merma**.
2. Elige el producto, la cantidad y el motivo (caducado, dañado, robo o faltante, u otro).
3. Pulsa **Registrar**. Las unidades se descuentan primero del lote más antiguo.

![Registrar merma](img/12_merma.png)

### 3.4 Envases retornables

- **Envases retornables** muestra los vacíos en bodega por tipo y sus últimos movimientos; con **Historial** se ven los de un solo tipo.
- **Registrar movimiento** sirve para entregar vacíos al proveedor (se elige el proveedor que los recibe) o para registrar vacíos recibidos.

![Envases retornables](img/13_envases.png)

### 3.5 Productos y categorías

Almacén da de alta y modifica productos y categorías. En **Productos y precios** pulsa **Nuevo producto** y llena código, nombre, presentación, categoría, precios de menudeo y mayoreo, cantidad mínima para mayoreo, stock mínimo y, si aplica, el tipo de envase retornable.

![Nuevo producto](img/14_producto_nuevo.png)

---

## 4. Gerente General

Al entrar, si hay avisos sin leer, la plataforma muestra primero las notificaciones. Pulsa **Ya los leí, continuar** para entrar al resto.

![Notificaciones al entrar](img/15_notificaciones_obligatorias.png)

![Inicio del gerente](img/16_inicio_gerente.png)

### 4.1 Panel de control

**Panel de control** resume el negocio: ventas del día y de la semana, productos bajo el mínimo, devoluciones por autorizar, gráfica de los últimos 7 días, productos más vendidos y la predicción de la semana siguiente.

![Panel de control](img/17_panel.png)

### 4.2 Reportes

En **Reportes** elige ventas o inventario, el periodo y si las ventas se agrupan por día, semana o mes. Pulsa **Generar**. Con **PDF** o **Excel** se descarga el mismo reporte.

![Reportes](img/18_reportes.png)

### 4.3 Predicción de ventas

**Predicción de ventas** muestra, para cada producto, las ventas reales y las estimadas para los próximos 7 días. Pulsa **Generar predicción** después de que el Administrador reentrene el modelo o cuando quieras actualizarla.

![Predicción](img/19_prediccion.png)

### 4.4 Sugerencias de pedido

1. Pulsa **Sugerencias de pedido** y después **Generar sugerencias**.
2. Para cada producto revisa la cantidad sugerida; puedes cambiarla. Pulsa **Aceptar** o **Descartar**.
3. Con **Descargar pedido** obtienes el PDF del pedido de cada proveedor.

![Sugerencias de pedido](img/20_sugerencias.png)

### 4.5 Autorizar devoluciones de envases

En **Autorizar devoluciones** aparecen las solicitudes del cajero. Pulsa **Autorizar** para que el cajero reintegre el depósito, o **Rechazar** si no procede.

![Autorizaciones](img/21_autorizaciones.png)

### 4.6 Bitácora

**Bitácora** registra quién hizo cada operación importante y cuándo. Se filtra por usuario, módulo y fechas, y se exporta a PDF o Excel.

![Bitácora](img/22_bitacora.png)

El Gerente General también consulta clientes, productos, existencias y proveedores, y registra y modifica proveedores.

---

## 5. Administrador

![Inicio del administrador](img/23_inicio_admin.png)

### 5.1 Usuarios y roles

1. En **Usuarios y roles** pulsa **Nuevo usuario**.
2. Escribe el nombre (solo letras), el usuario (no repetido), el rol y la contraseña inicial dos veces.
3. Entrega al empleado su usuario y su contraseña inicial; la plataforma le pedirá cambiarla al entrar.
4. Desde la lista puedes **Modificar**, **Eliminar** (la cuenta deja de entrar, pero su historial se conserva), **Reactivar** y **Desbloquear**.

![Usuarios](img/24_usuarios.png)

![Nuevo usuario](img/25_usuario_nuevo.png)

### 5.2 Respaldos

- **Crear respaldo ahora** guarda una copia de toda la base de datos con fecha y hora.
- En **Respaldo automático diario** activa el interruptor, elige la hora y pulsa **Guardar**. Se recomienda una hora en que el negocio esté cerrado.
- **Descargar** guarda la copia en otra memoria o en la nube. Conviene hacerlo cada semana.
- **Restaurar** reemplaza todos los datos actuales por los del respaldo. Pide la contraseña del Administrador y, al terminar, todos inician sesión de nuevo.

![Respaldos](img/26_respaldos.png)

### 5.3 Modelo de predicción

En **Modelo de predicción** pulsa **Reentrenar modelo** una vez al mes, o cuando haya muchas ventas nuevas. La plataforma compara cinco modelos y se queda con el de menor error (MAE); la pantalla muestra el error nuevo y el anterior.

![Modelo de predicción](img/27_modelo.png)

---

## 6. Preguntas frecuentes

| Situación | Qué hacer |
|---|---|
| “La cuenta está bloqueada” | Pide al Administrador que la desbloquee en Usuarios y roles. |
| “No tienes permiso para entrar aquí” | Esa pantalla es de otro rol. Regresa al inicio y usa tu menú. |
| “No encontramos esa página” | Entra desde el menú en lugar de escribir la dirección. |
| La caja pide elegir un cliente | La venta lleva envases retornables: elige al cliente para registrar su depósito. |
| No aparece un producto en la caja | Está dado de baja o no tiene existencia; avisa al encargado de almacén. |
| La predicción dice “Sin entrenar” | El Administrador debe pulsar Reentrenar modelo. |
| Se cerró la sesión sola | Pasaron 15 minutos sin actividad. Vuelve a iniciar sesión. |
