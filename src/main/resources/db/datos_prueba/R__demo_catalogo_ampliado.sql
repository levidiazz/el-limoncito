DO $$
DECLARE
    id_cajero INT;
    id_almacen INT;
    id_venta_dia INT;
    dia DATE;
    factor_semana NUMERIC;
    factor_tendencia NUMERIC;
    prov RECORD;
    id_ent INT;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM producto WHERE codigo_barras = 'DEMO-001') THEN
        RETURN;
    END IF;
    IF EXISTS (SELECT 1 FROM producto WHERE codigo_barras = 'DEMO-101') THEN
        RETURN;
    END IF;

    PERFORM setseed(0.31);

    SELECT id_usuario INTO id_cajero FROM usuario WHERE usuario = 'cajero';
    SELECT id_usuario INTO id_almacen FROM usuario WHERE usuario = 'almacen';

    INSERT INTO categoria (nombre) VALUES
        ('Vinos y licores'), ('Agua y jugos'), ('Dulces'), ('Limpieza'), ('Higiene personal')
    ON CONFLICT (nombre) DO NOTHING;

    INSERT INTO proveedor (nombre, telefono, contacto) VALUES
        ('Cervecería del Sureste Demo', '9515550011', 'Ramiro Cruz'),
        ('Embotelladora Valle Demo', '9515550012', 'Lucía Méndez'),
        ('Comercializadora La Central Demo', '9515550013', 'Héctor Ruiz'),
        ('Lácteos de Etla Demo', '9515550014', 'Sofía Santiago'),
        ('Dulcería Mayorista Demo', '9515550015', 'Arturo López'),
        ('Distribuidora de Limpieza Demo', '9515550016', 'Patricia Gómez');

    CREATE TEMP TABLE catalogo_demo (
        codigo VARCHAR(30), nombre VARCHAR(100), presentacion VARCHAR(50), categoria VARCHAR(50), envase VARCHAR(50),
        menudeo NUMERIC, mayoreo NUMERIC, min_mayoreo INT, iva NUMERIC, minimo INT, retornable BOOLEAN,
        proveedor VARCHAR(100), base NUMERIC, dias NUMERIC, costo NUMERIC, caducidad DATE
    );

    INSERT INTO catalogo_demo VALUES
        ('DEMO-101', 'Cerveza clara media', 'Caja con 20 botellas de 325 ml', 'Cerveza', 'Caja de cerveza 20 botellas', 360, 335, 5, 0.16, 8, TRUE, 'Cervecería del Sureste Demo', 5, 2, 290, DATE '2027-04-01'),
        ('DEMO-102', 'Cerveza clara lata', 'Paquete de 12 latas de 355 ml', 'Cerveza', NULL, 260, 240, 5, 0.16, 10, FALSE, 'Cervecería del Sureste Demo', 8, 12, 205, DATE '2027-05-01'),
        ('DEMO-103', 'Cerveza ámbar', 'Caja con 12 botellas de 355 ml', 'Cerveza', 'Caja de cerveza 12 botellas', 400, 370, 5, 0.16, 6, TRUE, 'Cervecería del Sureste Demo', 3, 14, 320, DATE '2027-04-01'),
        ('DEMO-104', 'Cerveza light', 'Paquete de 6 latas de 355 ml', 'Cerveza', NULL, 125, 115, 6, 0.16, 12, FALSE, 'Cervecería del Sureste Demo', 9, 1, 98, DATE '2027-05-01'),
        ('DEMO-105', 'Cerveza caguama', 'Botella de 1.2 L', 'Cerveza', NULL, 52, 48, 12, 0.16, 24, FALSE, 'Cervecería del Sureste Demo', 26, 3, 40, DATE '2027-03-01'),
        ('DEMO-106', 'Refresco de naranja', 'Caja con 24 botellas de 600 ml', 'Refrescos', 'Caja de refresco 24 botellas', 185, 170, 5, 0.16, 8, TRUE, 'Embotelladora Valle Demo', 4, 0.5, 148, DATE '2027-02-01'),
        ('DEMO-107', 'Refresco de lima-limón', 'Caja con 24 botellas de 600 ml', 'Refrescos', 'Caja de refresco 24 botellas', 185, 170, 5, 0.16, 6, TRUE, 'Embotelladora Valle Demo', 3, 13, 148, DATE '2027-02-01'),
        ('DEMO-108', 'Refresco de cola 2 L', 'Botella de 2 L', 'Refrescos', NULL, 38, 35, 12, 0.16, 24, FALSE, 'Embotelladora Valle Demo', 21, 11, 29, DATE '2027-02-15'),
        ('DEMO-109', 'Refresco de cola lata', 'Lata de 355 ml', 'Refrescos', NULL, 17, 15, 24, 0.16, 48, FALSE, 'Embotelladora Valle Demo', 35, 12, 12, DATE '2027-03-01'),
        ('DEMO-110', 'Agua natural', 'Garrafón de 20 L', 'Agua y jugos', NULL, 45, 40, 5, 0.00, 10, FALSE, 'Embotelladora Valle Demo', 11, 1, 30, NULL),
        ('DEMO-111', 'Agua natural botella', 'Botella de 1 L', 'Agua y jugos', NULL, 14, 12, 24, 0.00, 36, FALSE, 'Embotelladora Valle Demo', 30, 13, 9, DATE '2027-10-01'),
        ('DEMO-112', 'Jugo de naranja', 'Envase de 1 L', 'Agua y jugos', NULL, 32, 29, 12, 0.00, 12, FALSE, 'Embotelladora Valle Demo', 8, 0.5, 24, DATE '2026-12-28'),
        ('DEMO-113', 'Agua mineral', 'Botella de 600 ml', 'Agua y jugos', NULL, 19, 17, 24, 0.16, 24, FALSE, 'Embotelladora Valle Demo', 14, 12, 13, DATE '2027-06-01'),
        ('DEMO-114', 'Bebida isotónica', 'Botella de 500 ml', 'Agua y jugos', NULL, 24, 21, 12, 0.16, 12, FALSE, 'Embotelladora Valle Demo', 7, 2, 17, DATE '2027-04-01'),
        ('DEMO-115', 'Frijol negro', 'Bolsa de 1 kg', 'Abarrotes', NULL, 38, 34, 10, 0.00, 15, FALSE, 'Comercializadora La Central Demo', 10, 1, 28, DATE '2027-09-01'),
        ('DEMO-116', 'Azúcar estándar', 'Bolsa de 1 kg', 'Abarrotes', NULL, 32, 29, 10, 0.00, 20, FALSE, 'Comercializadora La Central Demo', 13, 12, 24, NULL),
        ('DEMO-117', 'Harina de maíz', 'Bolsa de 1 kg', 'Abarrotes', NULL, 24, 21, 10, 0.00, 20, FALSE, 'Comercializadora La Central Demo', 15, 2, 17, DATE '2027-05-01'),
        ('DEMO-118', 'Pasta para sopa', 'Paquete de 200 g', 'Abarrotes', NULL, 11, 9, 24, 0.00, 30, FALSE, 'Comercializadora La Central Demo', 20, 13, 7, DATE '2027-08-01'),
        ('DEMO-119', 'Atún en agua', 'Lata de 140 g', 'Abarrotes', NULL, 22, 19, 24, 0.00, 24, FALSE, 'Comercializadora La Central Demo', 12, 1, 15, DATE '2028-01-01'),
        ('DEMO-120', 'Café soluble', 'Frasco de 120 g', 'Abarrotes', NULL, 78, 72, 6, 0.00, 6, FALSE, 'Comercializadora La Central Demo', 3, 14, 60, DATE '2027-11-01'),
        ('DEMO-121', 'Sal de mesa', 'Bolsa de 1 kg', 'Abarrotes', NULL, 14, 12, 12, 0.00, 10, FALSE, 'Comercializadora La Central Demo', 4, 15, 9, NULL),
        ('DEMO-122', 'Huevo blanco', 'Paquete de 18 piezas', 'Abarrotes', NULL, 62, 58, 6, 0.00, 10, FALSE, 'Comercializadora La Central Demo', 9, 0.3, 50, DATE '2026-12-18'),
        ('DEMO-123', 'Leche deslactosada', 'Caja de 1 L', 'Lácteos', NULL, 29, 27, 12, 0.00, 12, FALSE, 'Lácteos de Etla Demo', 11, 1, 22, DATE '2026-12-26'),
        ('DEMO-124', 'Yogur bebible', 'Botella de 1 L', 'Lácteos', NULL, 34, 31, 12, 0.00, 8, FALSE, 'Lácteos de Etla Demo', 6, 12, 25, DATE '2026-12-15'),
        ('DEMO-125', 'Queso Oaxaca', 'Pieza de 500 g', 'Lácteos', NULL, 95, 88, 5, 0.00, 6, FALSE, 'Lácteos de Etla Demo', 5, 0.3, 70, DATE '2026-12-12'),
        ('DEMO-126', 'Crema ácida', 'Envase de 450 ml', 'Lácteos', NULL, 36, 33, 12, 0.00, 8, FALSE, 'Lácteos de Etla Demo', 4, 13, 27, DATE '2026-12-20'),
        ('DEMO-127', 'Mantequilla', 'Barra de 90 g', 'Lácteos', NULL, 25, 22, 12, 0.00, 6, FALSE, 'Lácteos de Etla Demo', 2, 16, 18, DATE '2027-01-20'),
        ('DEMO-128', 'Papas adobadas', 'Bolsa de 45 g', 'Botanas', NULL, 18, 15, 12, 0.16, 24, FALSE, 'Dulcería Mayorista Demo', 17, 2, 11, DATE '2027-01-30'),
        ('DEMO-129', 'Cacahuates japoneses', 'Bolsa de 100 g', 'Botanas', NULL, 20, 17, 12, 0.16, 12, FALSE, 'Dulcería Mayorista Demo', 9, 12, 12, DATE '2027-03-01'),
        ('DEMO-130', 'Totopos', 'Bolsa de 200 g', 'Botanas', NULL, 28, 25, 12, 0.16, 12, FALSE, 'Dulcería Mayorista Demo', 8, 1, 18, DATE '2027-02-01'),
        ('DEMO-131', 'Chocolate en barra', 'Barra de 40 g', 'Dulces', NULL, 16, 13, 24, 0.16, 24, FALSE, 'Dulcería Mayorista Demo', 14, 12, 9, DATE '2027-06-01'),
        ('DEMO-132', 'Paletas de caramelo', 'Bolsa con 40 piezas', 'Dulces', NULL, 65, 58, 6, 0.16, 5, FALSE, 'Dulcería Mayorista Demo', 2, 0.3, 44, DATE '2027-08-01'),
        ('DEMO-133', 'Chicles', 'Caja con 20 piezas', 'Dulces', NULL, 40, 35, 6, 0.16, 6, FALSE, 'Dulcería Mayorista Demo', 3, 14, 26, DATE '2027-09-01'),
        ('DEMO-134', 'Detergente en polvo', 'Bolsa de 1 kg', 'Limpieza', NULL, 42, 38, 10, 0.16, 10, FALSE, 'Distribuidora de Limpieza Demo', 6, 1, 30, NULL),
        ('DEMO-135', 'Cloro', 'Botella de 1 L', 'Limpieza', NULL, 19, 17, 12, 0.16, 12, FALSE, 'Distribuidora de Limpieza Demo', 7, 12, 12, NULL),
        ('DEMO-136', 'Jabón para trastes', 'Botella de 750 ml', 'Limpieza', NULL, 36, 32, 12, 0.16, 8, FALSE, 'Distribuidora de Limpieza Demo', 4, 2, 25, NULL),
        ('DEMO-137', 'Papel higiénico', 'Paquete de 4 rollos', 'Higiene personal', NULL, 38, 34, 12, 0.16, 15, FALSE, 'Distribuidora de Limpieza Demo', 11, 1, 27, NULL),
        ('DEMO-138', 'Jabón de tocador', 'Barra de 150 g', 'Higiene personal', NULL, 21, 18, 12, 0.16, 12, FALSE, 'Distribuidora de Limpieza Demo', 5, 13, 13, DATE '2028-06-01'),
        ('DEMO-139', 'Pasta dental', 'Tubo de 100 ml', 'Higiene personal', NULL, 34, 30, 12, 0.16, 8, FALSE, 'Distribuidora de Limpieza Demo', 3, 1, 23, DATE '2028-03-01'),
        ('DEMO-140', 'Mezcal joven', 'Botella de 750 ml', 'Vinos y licores', NULL, 320, 290, 6, 0.16, 4, FALSE, 'Comercializadora La Central Demo', 2, 1, 230, NULL),
        ('DEMO-141', 'Tequila blanco', 'Botella de 950 ml', 'Vinos y licores', NULL, 285, 260, 6, 0.16, 4, FALSE, 'Comercializadora La Central Demo', 2, 13, 205, NULL),
        ('DEMO-142', 'Vino tinto de mesa', 'Botella de 750 ml', 'Vinos y licores', NULL, 175, 160, 6, 0.16, 4, FALSE, 'Comercializadora La Central Demo', 1, 1, 120, NULL),
        ('DEMO-143', 'Hielo', 'Bolsa de 5 kg', 'Agua y jugos', NULL, 35, 30, 10, 0.00, 10, FALSE, 'Embotelladora Valle Demo', 12, 0.5, 18, NULL),
        ('DEMO-144', 'Vasos desechables', 'Paquete de 50 piezas', 'Limpieza', NULL, 30, 26, 12, 0.16, 10, FALSE, 'Distribuidora de Limpieza Demo', 5, 12, 19, NULL);

    INSERT INTO producto (id_categoria, id_tipo_envase, codigo_barras, nombre, presentacion,
                          precio_menudeo, precio_mayoreo, cantidad_min_mayoreo, tasa_iva, stock_minimo, retornable)
    SELECT (SELECT id_categoria FROM categoria WHERE nombre = c.categoria),
           (SELECT id_tipo_envase FROM tipo_envase WHERE nombre = c.envase),
           c.codigo, c.nombre, c.presentacion, c.menudeo, c.mayoreo, c.min_mayoreo, c.iva, c.minimo, c.retornable
    FROM catalogo_demo c
    ORDER BY c.codigo;

    FOR dia IN SELECT d::DATE FROM generate_series(DATE '2026-05-01', CURRENT_DATE - 1, INTERVAL '1 day') AS d LOOP
        factor_semana := CASE EXTRACT(DOW FROM dia)
                             WHEN 5 THEN 1.4
                             WHEN 6 THEN 1.7
                             WHEN 0 THEN 1.3
                             ELSE 1.0
                         END;
        factor_tendencia := 1 + (dia - DATE '2026-05-01') / 650.0;

        INSERT INTO venta (id_usuario, fecha_hora, subtotal, iva, deposito_envases, total, efectivo_recibido, cambio)
        VALUES (id_cajero, dia + TIME '13:00', 0, 0, 0, 0, 0, 0)
        RETURNING id_venta INTO id_venta_dia;

        INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_aplicado, tipo_precio, importe)
        SELECT id_venta_dia, p.id_producto, q.cantidad, p.precio_menudeo, 'MENUDEO', q.cantidad * p.precio_menudeo
        FROM producto p
        JOIN catalogo_demo c ON c.codigo = p.codigo_barras
        CROSS JOIN LATERAL (
            SELECT GREATEST(1, ROUND(c.base * factor_semana * factor_tendencia
                * CASE WHEN c.categoria IN ('Agua y jugos', 'Refrescos', 'Cerveza') AND EXTRACT(MONTH FROM dia) IN (5, 6) THEN 1.2 ELSE 1.0 END
                * (0.75 + random() * 0.5))::INT) AS cantidad
        ) q;

        UPDATE venta v
        SET subtotal = t.subtotal,
            iva = t.iva,
            total = t.subtotal + t.iva,
            efectivo_recibido = t.subtotal + t.iva
        FROM (
            SELECT d.id_venta,
                   SUM(d.importe) AS subtotal,
                   ROUND(SUM(d.importe * p.tasa_iva), 2) AS iva
            FROM detalle_venta d
            JOIN producto p ON p.id_producto = d.id_producto
            WHERE d.id_venta = id_venta_dia
            GROUP BY d.id_venta
        ) t
        WHERE v.id_venta = t.id_venta;
    END LOOP;

    FOR prov IN SELECT DISTINCT c.proveedor FROM catalogo_demo c ORDER BY c.proveedor LOOP
        INSERT INTO entrada_mercancia (id_proveedor, id_usuario, folio_nota, fecha_entrada, total)
        VALUES ((SELECT id_proveedor FROM proveedor WHERE nombre = prov.proveedor), id_almacen,
                'DEMO-' || UPPER(LEFT(REPLACE(prov.proveedor, ' ', ''), 6)),
                CURRENT_TIMESTAMP - INTERVAL '10 days', 0)
        RETURNING id_entrada INTO id_ent;

        INSERT INTO lote (id_entrada, id_producto, cantidad_inicial, cantidad_disponible, costo_unitario, fecha_entrada, fecha_caducidad)
        SELECT id_ent, p.id_producto, GREATEST(CEIL(c.base * 1.65 * c.dias)::INT, CEIL(c.base * 14)::INT), GREATEST(1, CEIL(c.base * 1.65 * c.dias)::INT), c.costo,
               CURRENT_TIMESTAMP - INTERVAL '10 days', c.caducidad
        FROM catalogo_demo c
        JOIN producto p ON p.codigo_barras = c.codigo
        WHERE c.proveedor = prov.proveedor;

        UPDATE entrada_mercancia e
        SET total = (SELECT COALESCE(SUM(l.cantidad_inicial * l.costo_unitario), 0) FROM lote l WHERE l.id_entrada = e.id_entrada)
        WHERE e.id_entrada = id_ent;
    END LOOP;

    DROP TABLE catalogo_demo;

    INSERT INTO comprobante (id_venta, folio, fecha_emision)
    SELECT v.id_venta,
           'LIM-' || LPAD((COALESCE((SELECT MAX(SUBSTRING(folio FROM 5)::INT) FROM comprobante), 0)
                           + ROW_NUMBER() OVER (ORDER BY v.id_venta))::TEXT, 6, '0'),
           v.fecha_hora
    FROM venta v
    WHERE NOT EXISTS (SELECT 1 FROM comprobante c WHERE c.id_venta = v.id_venta)
    ORDER BY v.id_venta;
END
$$;
