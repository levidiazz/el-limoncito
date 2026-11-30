DO $$
DECLARE
    id_cajero INT;
    id_almacen INT;
    id_prov_1 INT;
    id_prov_2 INT;
    id_ent_1 INT;
    id_ent_2 INT;
    id_lote_merma INT;
    id_venta_dia INT;
    dia DATE;
    ultimo DATE;
    factor_semana NUMERIC;
    factor_tendencia NUMERIC;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM producto WHERE codigo_barras = 'DEMO-001') THEN
        RETURN;
    END IF;

    SELECT id_usuario INTO id_cajero FROM usuario WHERE usuario = 'cajero';
    SELECT id_usuario INTO id_almacen FROM usuario WHERE usuario = 'almacen';

    CREATE TEMP TABLE demanda_base (codigo_barras VARCHAR(30), base NUMERIC);
    INSERT INTO demanda_base VALUES
        ('DEMO-001', 6), ('DEMO-002', 3), ('DEMO-003', 7), ('DEMO-004', 14),
        ('DEMO-005', 6), ('DEMO-006', 22), ('DEMO-007', 16), ('DEMO-008', 18);

    SELECT MAX(fecha_hora)::DATE INTO ultimo FROM venta WHERE id_usuario = id_cajero AND total > 0 AND subtotal > 0
        AND fecha_hora::TIME = TIME '20:00';
    IF ultimo IS NULL THEN
        ultimo := DATE '2026-11-16';
    END IF;

    PERFORM setseed(0.77);

    FOR dia IN SELECT d::DATE FROM generate_series(ultimo + 1, CURRENT_DATE - 1, INTERVAL '1 day') AS d LOOP
        factor_semana := CASE EXTRACT(DOW FROM dia)
                             WHEN 5 THEN 1.5
                             WHEN 6 THEN 1.8
                             WHEN 0 THEN 1.3
                             ELSE 1.0
                         END;
        factor_tendencia := 1 + (dia - DATE '2026-05-01') / 700.0;

        INSERT INTO venta (id_usuario, fecha_hora, subtotal, iva, deposito_envases, total, efectivo_recibido, cambio)
        VALUES (id_cajero, dia + TIME '20:00', 0, 0, 0, 0, 0, 0)
        RETURNING id_venta INTO id_venta_dia;

        INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_aplicado, tipo_precio, importe)
        SELECT id_venta_dia, p.id_producto, q.cantidad, p.precio_menudeo, 'MENUDEO', q.cantidad * p.precio_menudeo
        FROM producto p
        JOIN demanda_base b ON b.codigo_barras = p.codigo_barras
        CROSS JOIN LATERAL (
            SELECT GREATEST(1, ROUND(b.base * factor_semana * factor_tendencia * (0.8 + random() * 0.4))::INT) AS cantidad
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

    DROP TABLE demanda_base;

    INSERT INTO comprobante (id_venta, folio, fecha_emision)
    SELECT v.id_venta,
           'LIM-' || LPAD((COALESCE((SELECT MAX(SUBSTRING(folio FROM 5)::INT) FROM comprobante), 0)
                           + ROW_NUMBER() OVER (ORDER BY v.id_venta))::TEXT, 6, '0'),
           v.fecha_hora
    FROM venta v
    WHERE NOT EXISTS (SELECT 1 FROM comprobante c WHERE c.id_venta = v.id_venta)
    ORDER BY v.id_venta;

    IF EXISTS (SELECT 1 FROM proveedor WHERE nombre = 'Distribuidora Oaxaca Demo') THEN
        RETURN;
    END IF;

    INSERT INTO proveedor (nombre, telefono) VALUES ('Distribuidora Oaxaca Demo', '9515550001') RETURNING id_proveedor INTO id_prov_1;
    INSERT INTO proveedor (nombre, telefono) VALUES ('Abarrotes del Valle Demo', '9515550002') RETURNING id_proveedor INTO id_prov_2;

    INSERT INTO entrada_mercancia (id_proveedor, id_usuario, folio_nota, fecha_entrada, total)
    VALUES (id_prov_1, id_almacen, 'DEMO-A001', CURRENT_TIMESTAMP - INTERVAL '12 days', 0) RETURNING id_entrada INTO id_ent_1;
    INSERT INTO entrada_mercancia (id_proveedor, id_usuario, folio_nota, fecha_entrada, total)
    VALUES (id_prov_2, id_almacen, 'DEMO-B001', CURRENT_TIMESTAMP - INTERVAL '9 days', 0) RETURNING id_entrada INTO id_ent_2;

    INSERT INTO lote (id_entrada, id_producto, cantidad_inicial, cantidad_disponible, costo_unitario, fecha_entrada, fecha_caducidad)
    SELECT id_ent_1, p.id_producto, v.inicial, v.disponible, v.costo, CURRENT_TIMESTAMP - INTERVAL '12 days', v.caduca
    FROM (VALUES
        ('DEMO-001', 40, 4, 300.00, DATE '2027-03-01'),
        ('DEMO-002', 30, 6, 330.00, DATE '2027-03-01'),
        ('DEMO-003', 60, 52, 150.00, DATE '2027-02-01')
    ) AS v(codigo, inicial, disponible, costo, caduca)
    JOIN producto p ON p.codigo_barras = v.codigo;

    INSERT INTO lote (id_entrada, id_producto, cantidad_inicial, cantidad_disponible, costo_unitario, fecha_entrada, fecha_caducidad)
    SELECT id_ent_2, p.id_producto, v.inicial, v.disponible, v.costo, CURRENT_TIMESTAMP - INTERVAL '9 days', v.caduca
    FROM (VALUES
        ('DEMO-004', 300, 260, 20.00, DATE '2027-08-01'),
        ('DEMO-005', 120, 15, 36.00, DATE '2027-06-01'),
        ('DEMO-006', 400, 310, 11.00, DATE '2027-01-15'),
        ('DEMO-007', 300, 180, 7.00, DATE '2027-01-15'),
        ('DEMO-008', 260, 22, 19.00, DATE '2026-12-20')
    ) AS v(codigo, inicial, disponible, costo, caduca)
    JOIN producto p ON p.codigo_barras = v.codigo;

    UPDATE entrada_mercancia e
    SET total = (SELECT COALESCE(SUM(l.cantidad_inicial * l.costo_unitario), 0) FROM lote l WHERE l.id_entrada = e.id_entrada)
    WHERE e.id_entrada IN (id_ent_1, id_ent_2);

    SELECT l.id_lote INTO id_lote_merma FROM lote l JOIN producto p ON p.id_producto = l.id_producto
    WHERE p.codigo_barras = 'DEMO-008' AND l.id_entrada = id_ent_2;
    INSERT INTO movimiento_inventario (id_lote, id_usuario, tipo, cantidad, motivo, fecha_hora)
    VALUES (id_lote_merma, id_almacen, 'MERMA', 6, 'Caducado', CURRENT_TIMESTAMP - INTERVAL '3 days'),
           (id_lote_merma, id_almacen, 'MERMA', 4, 'Dañado', CURRENT_TIMESTAMP - INTERVAL '1 day');

    INSERT INTO notificacion (destino, tipo, titulo, mensaje, enlace, fecha_hora)
    SELECT 'GERENTE_GENERAL', 'STOCK_BAJO', 'Stock bajo: ' || p.nombre,
           p.nombre || ' tiene ' || x.existencia || ' unidades y su mínimo es ' || p.stock_minimo || '.', '/existencias',
           CURRENT_TIMESTAMP - INTERVAL '5 hours'
    FROM producto p
    JOIN (SELECT id_producto, SUM(cantidad_disponible) AS existencia FROM lote GROUP BY id_producto) x ON x.id_producto = p.id_producto
    WHERE p.codigo_barras LIKE 'DEMO-%' AND x.existencia < p.stock_minimo;

    INSERT INTO notificacion (destino, tipo, titulo, mensaje, enlace, fecha_hora)
    VALUES ('GERENTE_GENERAL', 'MERMA', 'Merma registrada',
            'Almacén registró una merma de 4 de Leche entera. Motivo: Dañado.', '/mermas', CURRENT_TIMESTAMP - INTERVAL '20 hours');
END
$$;
