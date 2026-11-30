package mx.ellimoncito.servicio;

public final class PoliticaContrasena {

    public static final int MINIMO = 8;
    public static final int MAXIMO = 15;
    public static final String ESPECIALES = "#$@&";
    public static final String AYUDA = "De 8 a 15 caracteres, con al menos un número y un carácter especial (# $ @ &).";

    private PoliticaContrasena() {
    }

    public static void validar(String contrasena) {
        if (contrasena == null || contrasena.length() < MINIMO || contrasena.length() > MAXIMO) {
            throw new ReglaNegocioException("La contraseña debe tener entre " + MINIMO + " y " + MAXIMO + " caracteres.");
        }
        boolean numero = false;
        boolean especial = false;
        for (char c : contrasena.toCharArray()) {
            if (Character.isDigit(c)) {
                numero = true;
            }
            if (ESPECIALES.indexOf(c) >= 0) {
                especial = true;
            }
        }
        if (!numero) {
            throw new ReglaNegocioException("La contraseña debe incluir al menos un número.");
        }
        if (!especial) {
            throw new ReglaNegocioException("La contraseña debe incluir al menos un carácter especial (# $ @ &).");
        }
    }

    public static void validarConfirmacion(String contrasena, String confirmacion) {
        if (confirmacion == null || !contrasena.equals(confirmacion)) {
            throw new ReglaNegocioException("Las contraseñas no coinciden.");
        }
    }
}
