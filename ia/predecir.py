import argparse
import json
import math
import sys
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo

import numpy as np
import pandas as pd
from sklearn.ensemble import GradientBoostingRegressor, RandomForestRegressor
from sklearn.linear_model import LinearRegression

import seleccion_modelo as seleccion

HORIZONTE = 7

NAIVE = "Naive estacional (mismo día de la semana pasada)"
PROMEDIO = "Promedio móvil de 7 días"
LINEAL = "Regresión lineal"
BOSQUE = "Random Forest"
BOOSTING = "Gradient Boosting"


def crear_modelo(algoritmo):
    if algoritmo == LINEAL:
        return LinearRegression()
    if algoritmo == BOSQUE:
        return RandomForestRegressor(n_estimators=200, min_samples_leaf=2, random_state=seleccion.SEMILLA, n_jobs=-1)
    if algoritmo == BOOSTING:
        return GradientBoostingRegressor(n_estimators=300, learning_rate=0.05, max_depth=3, random_state=seleccion.SEMILLA)
    return None


def modelo_activo(cursor):
    cursor.execute(
        "SELECT id_modelo, algoritmo, error_mae FROM modelo_prediccion WHERE activo = TRUE ORDER BY id_modelo DESC LIMIT 1")
    return cursor.fetchone()


def entero(valor):
    return int(math.floor(float(valor) + 0.5))


def pronosticar_producto(historia, algoritmo, modelo, columnas, fechas_futuras, minimo_fecha, id_producto, productos):
    valores = list(historia)
    fechas = []
    resultado = []
    for fecha in fechas_futuras:
        serie = pd.Series(valores)
        if algoritmo == NAIVE:
            estimado = valores[-7]
        elif algoritmo == PROMEDIO:
            estimado = float(np.mean(valores[-7:]))
        else:
            fila = {
                "rezago_1": valores[-1],
                "rezago_7": valores[-7],
                "rezago_14": valores[-14],
                "media_7": float(serie.iloc[-7:].mean()),
                "media_28": float(serie.iloc[-28:].mean()),
                "tendencia": (fecha - minimo_fecha).days,
            }
            for dia in range(7):
                fila[f"dia_{dia}"] = 1 if fecha.dayofweek == dia else 0
            for producto in productos:
                fila[f"producto_{producto}"] = 1 if producto == id_producto else 0
            estimado = float(modelo.predict(pd.DataFrame([fila])[columnas])[0])
        estimado = max(0.0, estimado)
        valores.append(estimado)
        fechas.append(fecha)
        resultado.append((fecha, estimado))
    return resultado


def generar(conexion, ventas):
    calendario = completar(ventas)
    datos = seleccion.construir_variables(calendario)
    with conexion.cursor() as cursor:
        activo = modelo_activo(cursor)
    if activo is None:
        raise RuntimeError("No hay un modelo activo. Reentrena el modelo primero.")
    id_modelo, algoritmo, mae = activo
    mae = float(mae or 0)
    columnas = seleccion.columnas_de_entrada(datos)
    modelo = crear_modelo(algoritmo)
    if modelo is not None:
        modelo.fit(datos[columnas], datos["cantidad"])
    ultimo_dia = calendario["fecha"].max()
    minimo_fecha = calendario["fecha"].min()
    fechas_futuras = [ultimo_dia + timedelta(days=d) for d in range(1, HORIZONTE + 1)]
    productos = sorted(calendario["id_producto"].unique())
    filas = []
    for producto in productos:
        historia = calendario[calendario["id_producto"] == producto].sort_values("fecha")["cantidad"].tolist()
        if len(historia) < 28:
            continue
        for fecha, estimado in pronosticar_producto(historia, algoritmo, modelo, columnas, fechas_futuras,
                                                    minimo_fecha, producto, productos):
            unidades = max(0, entero(estimado))
            filas.append((id_modelo, int(producto), fecha.date(), unidades,
                          max(0, entero(estimado - mae)), max(unidades, entero(estimado + mae))))
    with conexion.cursor() as cursor:
        cursor.executemany(
            """
            INSERT INTO prediccion (id_modelo, id_producto, fecha_objetivo, cantidad_estimada, limite_inferior,
                                    limite_superior, fecha_generacion)
            VALUES (%s, %s, %s, %s, %s, %s, CURRENT_TIMESTAMP)
            """, filas)
    return {"modelo": algoritmo, "mae": round(mae, 3), "predicciones": len(filas), "productos": len(productos)}


def completar(ventas):
    return seleccion.completar_calendario(ventas)


def reentrenar(conexion, ventas):
    datos = seleccion.construir_variables(completar(ventas))
    if datos["fecha"].nunique() <= seleccion.DIAS_DE_PRUEBA + 30:
        raise RuntimeError("Se necesitan más días de historia para evaluar los modelos.")
    resultados = seleccion.evaluar(datos)
    ganador, mae = min(resultados.items(), key=lambda par: par[1])
    with conexion.cursor() as cursor:
        cursor.execute("UPDATE modelo_prediccion SET activo = FALSE WHERE activo = TRUE")
        cursor.execute(
            """
            INSERT INTO modelo_prediccion (algoritmo, version, fecha_entrenamiento, datos_desde, datos_hasta,
                                           error_mae, activo)
            VALUES (%s, %s, %s, %s, %s, %s, TRUE)
            """,
            (ganador[:50], datetime.now(ZoneInfo("America/Mexico_City")).replace(tzinfo=None).strftime("%Y.%m.%d.%H%M"), datetime.now(ZoneInfo("America/Mexico_City")).replace(tzinfo=None), ventas["fecha"].min().date(),
             ventas["fecha"].max().date(), round(mae, 4)))
    return {"modelo": ganador, "mae": round(mae, 3),
            "comparacion": {nombre: round(valor, 3) for nombre, valor in resultados.items()}}


def principal():
    analizador = argparse.ArgumentParser(description="Genera la predicción semanal o reentrena el modelo.")
    grupo = analizador.add_mutually_exclusive_group(required=True)
    grupo.add_argument("--generar", action="store_true", help="Guarda la predicción de los próximos 7 días.")
    grupo.add_argument("--reentrenar", action="store_true", help="Reentrena, elige el mejor modelo y lo activa.")
    argumentos = analizador.parse_args()

    conexion = seleccion.conectar()
    try:
        ventas = seleccion.cargar_ventas(None)
        if ventas.empty:
            print(json.dumps({"error": "No hay ventas para entrenar."}, ensure_ascii=False))
            return 1
        resultado = reentrenar(conexion, ventas) if argumentos.reentrenar else generar(conexion, ventas)
        conexion.commit()
        print(json.dumps(resultado, ensure_ascii=False))
        return 0
    except Exception as error:
        conexion.rollback()
        print(json.dumps({"error": str(error)}, ensure_ascii=False))
        return 1
    finally:
        conexion.close()


if __name__ == "__main__":
    sys.exit(principal())
