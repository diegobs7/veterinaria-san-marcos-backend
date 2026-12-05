package cl.duoc.veterinaria.common;

import java.time.ZoneId;

// La clínica está en Rancagua. El servidor (EC2) normalmente corre en UTC, así que
// "hoy" y "ahora" se calculan siempre con esta zona y no con la del servidor
public final class ZonaHoraria {

    public static final ZoneId CHILE = ZoneId.of("America/Santiago");

    private ZonaHoraria() {
    }
}
