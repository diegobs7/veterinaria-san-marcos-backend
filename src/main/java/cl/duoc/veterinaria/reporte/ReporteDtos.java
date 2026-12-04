package cl.duoc.veterinaria.reporte;


import cl.duoc.veterinaria.cita.ConteoPorServicio;
import cl.duoc.veterinaria.cita.EstadoCita;
import java.time.LocalDate;
import java.util.List;

public final class ReporteDtos {

    private ReporteDtos() {
    }

    public record ConteoEstado(EstadoCita estado, long total) {
    }

    public record ConteoServicio(Long servicioId, String servicio, long total) {

        public static ConteoServicio de(ConteoPorServicio c) {
            return new ConteoServicio(c.getServicioId(), c.getServicio(), c.getTotal());
        }
    }

    // Reporte de atenciones del período: total de citas y su desglose por estado y por servicio
    public record AtencionesResponse(
            LocalDate desde,
            LocalDate hasta,
            long total,
            List<ConteoEstado> porEstado,
            List<ConteoServicio> porServicio) {
    }
}