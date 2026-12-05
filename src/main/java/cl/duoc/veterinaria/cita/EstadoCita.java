package cl.duoc.veterinaria.cita;

public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    CANCELADA,
    COMPLETADA;

    // PENDIENTE -> CONFIRMADA o CANCELADA; CONFIRMADA -> COMPLETADA o CANCELADA.
    // CANCELADA y COMPLETADA son estados finales
    public boolean puedePasarA(EstadoCita destino) {
        return switch (this) {
            case PENDIENTE -> destino == CONFIRMADA || destino == CANCELADA;
            case CONFIRMADA -> destino == COMPLETADA || destino == CANCELADA;
            case CANCELADA, COMPLETADA -> false;
        };
    }
}
