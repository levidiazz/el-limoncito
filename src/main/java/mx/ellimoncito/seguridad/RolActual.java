package mx.ellimoncito.seguridad;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public final class RolActual {

    private RolActual() {
    }

    public static String de(Authentication autenticacion) {
        if (autenticacion == null || autenticacion instanceof AnonymousAuthenticationToken
                || !autenticacion.isAuthenticated()) {
            return null;
        }
        for (GrantedAuthority autoridad : autenticacion.getAuthorities()) {
            if (autoridad.getAuthority().startsWith("ROLE_")) {
                return autoridad.getAuthority().substring(5);
            }
        }
        return null;
    }

    public static String actual() {
        return de(SecurityContextHolder.getContext().getAuthentication());
    }
}
