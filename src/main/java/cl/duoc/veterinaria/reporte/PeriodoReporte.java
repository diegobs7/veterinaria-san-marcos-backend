package cl.duoc.veterinaria.reporte;

import cl.duoc.veterinaria.common.ApiException;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;

// Regla común a todos los reportes por período
final class PeriodoReporte {

    private PeriodoReporte() {
    }

    static void validar(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha 'desde' no puede ser posterior a 'hasta'");
        }
    }
}