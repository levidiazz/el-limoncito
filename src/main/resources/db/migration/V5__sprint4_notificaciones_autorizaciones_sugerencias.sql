ALTER TABLE bitacora ADD COLUMN modulo VARCHAR(30) NOT NULL DEFAULT 'SISTEMA';

UPDATE bitacora SET modulo = CASE
    WHEN accion IN ('INICIO_SESION', 'INTENTO_FALLIDO', 'CUENTA_BLOQUEADA', 'CAMBIO_CONTRASENA') THEN 'ACCESO'
    WHEN accion LIKE 'USUARIO\_%' THEN 'USUARIOS'
    WHEN accion LIKE 'CATEGORIA\_%' OR accion LIKE 'PRODUCTO\_%' THEN 'CATALOGO'
    WHEN accion LIKE 'PROVEEDOR\_%' THEN 'PROVEEDORES'
    WHEN accion LIKE 'CLIENTE\_%' THEN 'CLIENTES'
    WHEN accion LIKE 'ENTRADA\_%' OR accion LIKE 'MERMA\_%' THEN 'INVENTARIO'
    WHEN accion LIKE 'VENTA\_%' THEN 'VENTAS'
    WHEN accion LIKE 'DEPOSITO\_%' OR accion LIKE 'DEVOLUCION\_%' OR accion LIKE 'ENVASE\_%' THEN 'ENVASES'
    ELSE 'SISTEMA'
END;

CREATE INDEX idx_bitacora_modulo ON bitacora (modulo);
CREATE INDEX idx_bitacora_usuario ON bitacora (id_usuario);

CREATE TABLE notificacion (
    id_notificacion SERIAL PRIMARY KEY,
    destino         VARCHAR(30)  NOT NULL,
    tipo            VARCHAR(30)  NOT NULL,
    titulo          VARCHAR(120) NOT NULL,
    mensaje         TEXT         NOT NULL,
    enlace          VARCHAR(120),
    fecha_hora      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    leida           BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_lectura   TIMESTAMP
);

CREATE INDEX idx_notificacion_pendientes ON notificacion (destino, leida, fecha_hora);

CREATE TABLE solicitud_devolucion (
    id_solicitud        SERIAL PRIMARY KEY,
    id_cliente          INT          NOT NULL REFERENCES cliente (id_cliente),
    id_tipo_envase      INT          NOT NULL REFERENCES tipo_envase (id_tipo_envase),
    cantidad            INT          NOT NULL CHECK (cantidad > 0),
    id_usuario_solicita INT          NOT NULL REFERENCES usuario (id_usuario),
    fecha_solicitud     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado              VARCHAR(12)  NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE', 'AUTORIZADA', 'RECHAZADA')),
    id_usuario_resuelve INT          REFERENCES usuario (id_usuario),
    fecha_resolucion    TIMESTAMP,
    motivo_rechazo      VARCHAR(150),
    id_mov_envase       INT          REFERENCES movimiento_envase (id_mov_envase) ON DELETE SET NULL
);

CREATE INDEX idx_solicitud_estado ON solicitud_devolucion (estado, fecha_solicitud);

ALTER TABLE sugerencia_pedido DROP CONSTRAINT sugerencia_pedido_id_prediccion_key;
ALTER TABLE sugerencia_pedido ALTER COLUMN id_prediccion DROP NOT NULL;
ALTER TABLE sugerencia_pedido ADD COLUMN id_producto INT REFERENCES producto (id_producto);
ALTER TABLE sugerencia_pedido ADD COLUMN id_modelo INT REFERENCES modelo_prediccion (id_modelo);
ALTER TABLE sugerencia_pedido ADD COLUMN demanda_semana NUMERIC(10,2);
ALTER TABLE sugerencia_pedido ADD COLUMN existencia_actual INT;
ALTER TABLE sugerencia_pedido ADD COLUMN stock_minimo INT;
ALTER TABLE sugerencia_pedido ADD COLUMN cantidad_final INT CHECK (cantidad_final IS NULL OR cantidad_final >= 0);
ALTER TABLE sugerencia_pedido ADD COLUMN id_usuario_decision INT REFERENCES usuario (id_usuario);
ALTER TABLE sugerencia_pedido ADD COLUMN fecha_decision TIMESTAMP;

CREATE INDEX idx_sugerencia_estado ON sugerencia_pedido (estado, id_proveedor);
CREATE INDEX idx_prediccion_generacion ON prediccion (fecha_generacion, id_producto, fecha_objetivo);

CREATE TABLE configuracion (
    clave VARCHAR(50)  PRIMARY KEY,
    valor VARCHAR(100) NOT NULL
);

INSERT INTO configuracion (clave, valor) VALUES
    ('respaldo_activo', 'true'),
    ('respaldo_hora', '02:00');
