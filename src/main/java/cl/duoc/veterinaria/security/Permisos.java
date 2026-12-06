package cl.duoc.veterinaria.security;

public final class Permisos {

    private Permisos() {
    }

    public static final String ADMIN_VETERINARIA =
            "hasRole('ADMINISTRADOR') and principal.aplicacion().name() == 'VETERINARIA'";

    public static final String USUARIO_VETERINARIA =
            "principal.aplicacion().name() == 'VETERINARIA'";

    public static final String DUENO_VETERINARIA =
            "hasRole('DUENO') and principal.aplicacion().name() == 'VETERINARIA'";

    public static final String PERSONAL_VETERINARIA =
            "(hasRole('ADMINISTRADOR') or hasRole('RECEPCIONISTA')) and principal.aplicacion().name() == 'VETERINARIA'";
}
