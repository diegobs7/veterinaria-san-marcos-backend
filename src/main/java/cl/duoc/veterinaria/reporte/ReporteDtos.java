package cl.duoc.veterinaria.reporte;

import cl.duoc.veterinaria.cita.ConteoPorServicio;
import cl.duoc.veterinaria.cita.EstadoCita;
import cl.duoc.veterinaria.mascota.ConteoPorEspecie;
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

    public record ConteoEspecie(String especie, long total) {

        public static ConteoEspecie de(ConteoPorEspecie c) {
            return new ConteoEspecie(c.getEspecie(), c.getTotal());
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

    // Pacientes nuevos del período: mascotas registradas y su desglose por especie
    public record PacientesNuevosResponse(
            LocalDate desde,
            LocalDate hasta,
            long total,
            List<ConteoEspecie> porEspecie) {
    }
    
    // Ítems críticos: cuánta agenda queda libre en los próximos días y qué servicios la están usando
    public record DiaCritico(LocalDate fecha, int libres) {
    }

    public record ServicioCritico(Long servicioId, String servicio, long citasActivas) {

        public static ServicioCritico de(ConteoPorServicio c) {
            return new ServicioCritico(c.getServicioId(), c.getServicio(), c.getTotal());
        }
    }

    public record CriticosResponse(
            LocalDate desde,
            LocalDate hasta,
            int bloquesTotales,
            int bloquesOcupados,
            int bloquesLibres,
            int umbralLibresPct,
            boolean disponibilidadReducida,
            List<DiaCritico> porDia,
            List<ServicioCritico> servicios) {
    }
}