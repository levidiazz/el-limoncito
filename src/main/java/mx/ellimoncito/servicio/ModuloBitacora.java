package mx.ellimoncito.servicio;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModuloBitacora {

    public static final Map<String, String> MODULOS = new LinkedHashMap<>();

    static {
        MODULOS.put("ACCESO", "Acceso");
        MODULOS.put("USUARIOS", "Usuarios y roles");
        MODULOS.put("CATALOGO", "Catálogo");
        MODULOS.put("PROVEEDORES", "Proveedores");
        MODULOS.put("CLIENTES", "Clientes");
        MODULOS.put("INVENTARIO", "Inventario");
        MODULOS.put("VENTAS", "Ventas");
        MODULOS.put("ENVASES", "Envases");
        MODULOS.put("REPORTES", "Reportes");
        MODULOS.put("PREDICCION", "Predicción");
        MODULOS.put("SUGERENCIAS", "Sugerencias de pedido");
        MODULOS.put("RESPALDOS", "Respaldos");
        MODULOS.put("SISTEMA", "Sistema");
    }

    private ModuloBitacora() {
    }

    public static String de(String accion) {
        if (accion == null) {
            return "SISTEMA";
        }
        if (accion.equals("INICIO_SESION") || accion.equals("INTENTO_FALLIDO")
                || accion.equals("CUENTA_BLOQUEADA") || accion.equals("CAMBIO_CONTRASENA")
                || accion.equals("CIERRE_SESION")) {
            return "ACCESO";
        }
        if (accion.startsWith("USUARIO_")) {
            return "USUARIOS";
        }
        if (accion.startsWith("CATEGORIA_") || accion.startsWith("PRODUCTO_")) {
            return "CATALOGO";
        }
        if (accion.startsWith("PROVEEDOR_")) {
            return "PROVEEDORES";
        }
        if (accion.startsWith("CLIENTE_")) {
            return "CLIENTES";
        }
        if (accion.startsWith("ENTRADA_") || accion.startsWith("MERMA_")) {
            return "INVENTARIO";
        }
        if (accion.startsWith("VENTA_")) {
            return "VENTAS";
        }
        if (accion.startsWith("DEPOSITO_") || accion.startsWith("DEVOLUCION_") || accion.startsWith("ENVASE_")) {
            return "ENVASES";
        }
        if (accion.startsWith("REPORTE_") || accion.startsWith("BITACORA_")) {
            return "REPORTES";
        }
        if (accion.startsWith("PREDICCION_")) {
            return "PREDICCION";
        }
        if (accion.startsWith("SUGERENCIA_") || accion.startsWith("PEDIDO_")) {
            return "SUGERENCIAS";
        }
        if (accion.startsWith("RESPALDO_")) {
            return "RESPALDOS";
        }
        return "SISTEMA";
    }

    public static String legible(String modulo) {
        return MODULOS.getOrDefault(modulo, modulo);
    }
}
