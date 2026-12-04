package mx.ellimoncito.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ImporteEnLetra {

    private static final String[] UNIDADES = {"", "UN", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE",
            "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE",
            "VEINTE", "VEINTIÚN", "VEINTIDÓS", "VEINTITRÉS", "VEINTICUATRO", "VEINTICINCO", "VEINTISÉIS", "VEINTISIETE",
            "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA",
            "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS",
            "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

    private ImporteEnLetra() {
    }

    public static String convertir(BigDecimal importe) {
        BigDecimal redondeado = importe.setScale(2, RoundingMode.HALF_UP);
        long pesos = redondeado.longValue();
        int centavos = redondeado.remainder(BigDecimal.ONE).movePointRight(2).abs().intValue();
        String letra = pesos == 0 ? "CERO" : enLetra(pesos);
        String moneda = pesos == 1 ? "PESO" : "PESOS";
        if (pesos > 0 && pesos % 1_000_000 == 0) {
            moneda = "DE " + moneda;
        }
        return letra + " " + moneda + " " + String.format("%02d", centavos) + "/100 M.N.";
    }

    private static String enLetra(long numero) {
        if (numero >= 1_000_000) {
            long millones = numero / 1_000_000;
            long resto = numero % 1_000_000;
            String parte = millones == 1 ? "UN MILLÓN" : enLetra(millones) + " MILLONES";
            return resto == 0 ? parte : parte + " " + enLetra(resto);
        }
        if (numero >= 1000) {
            long miles = numero / 1000;
            long resto = numero % 1000;
            String parte = miles == 1 ? "MIL" : menorDeMil((int) miles) + " MIL";
            return resto == 0 ? parte : parte + " " + menorDeMil((int) resto);
        }
        return menorDeMil((int) numero);
    }

    private static String menorDeMil(int numero) {
        if (numero == 100) {
            return "CIEN";
        }
        int centena = numero / 100;
        int resto = numero % 100;
        String texto = CENTENAS[centena];
        if (resto == 0) {
            return texto;
        }
        String decenas = menorDeCien(resto);
        return texto.isEmpty() ? decenas : texto + " " + decenas;
    }

    private static String menorDeCien(int numero) {
        if (numero < 30) {
            return UNIDADES[numero];
        }
        int decena = numero / 10;
        int unidad = numero % 10;
        return unidad == 0 ? DECENAS[decena] : DECENAS[decena] + " Y " + UNIDADES[unidad];
    }
}
