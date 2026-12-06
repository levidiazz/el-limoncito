-- Sprint 5: correcciones de las pruebas integrales y de aceptación.

-- HU-2.1 (validación 6): la cuenta nueva o con contraseña restablecida debe cambiarla al entrar.
ALTER TABLE usuario ADD COLUMN cambiar_contrasena BOOLEAN NOT NULL DEFAULT FALSE;

-- HU-7.1 y HU-6.1: la base de datos impide teléfonos de cliente y nombres de proveedor repetidos,
-- aunque lleguen dos registros al mismo tiempo (doble clic). Si una base ya tiene repetidos,
-- el índice no se crea y la validación queda solo en la plataforma, para no perder datos.
DO $$
BEGIN
    IF NOT EXISTS (SELECT telefono FROM cliente WHERE telefono IS NOT NULL GROUP BY telefono HAVING COUNT(*) > 1) THEN
        CREATE UNIQUE INDEX uq_cliente_telefono ON cliente (telefono) WHERE telefono IS NOT NULL;
    ELSE
        RAISE NOTICE 'Hay clientes con teléfono repetido; no se creó uq_cliente_telefono.';
    END IF;
    IF NOT EXISTS (SELECT LOWER(TRIM(nombre)) FROM proveedor GROUP BY LOWER(TRIM(nombre)) HAVING COUNT(*) > 1) THEN
        CREATE UNIQUE INDEX uq_proveedor_nombre ON proveedor (LOWER(TRIM(nombre)));
    ELSE
        RAISE NOTICE 'Hay proveedores con nombre repetido; no se creó uq_proveedor_nombre.';
    END IF;
END $$;

-- HU-10.2 (validación 5): la entrega de envases vacíos registra al proveedor que los recibe.
ALTER TABLE movimiento_envase ADD COLUMN id_proveedor INT REFERENCES proveedor (id_proveedor);
