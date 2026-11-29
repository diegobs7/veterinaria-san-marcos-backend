package cl.duoc.veterinaria.security;

// Expresiones de @PreAuthorize compartidas por los controllers
public final class Permisos {

    private Permisos() {
    }

    // Solo el administrador de la VETERINARIA: el backend es compartido con Kaiju,
    // y un administrador de Kaiju no debe modificar el catálogo de la veterinaria
    public static final String ADMIN_VETERINARIA =
            "hasRole('ADMINISTRADOR') and principal.aplicacion().name() == 'VETERINARIA'";

    // Cualquier usuario con sesión de la VETERINARIA (dueño, recepcionista o administrador)
    public static final String USUARIO_VETERINARIA =
            "principal.aplicacion().name() == 'VETERINARIA'";

    // Solo el dueño de mascotas de la VETERINARIA (agenda citas)
    public static final String DUENO_VETERINARIA =
            "hasRole('DUENO') and principal.aplicacion().name() == 'VETERINARIA'";
}
