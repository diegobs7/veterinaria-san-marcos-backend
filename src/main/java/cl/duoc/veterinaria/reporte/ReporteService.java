package cl.duoc.veterinaria.reporte;

import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.cita.EstadoCita;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.reporte.ReporteDtos.AtencionesResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.ConteoEstado;
import cl.duoc.veterinaria.reporte.ReporteDtos.ConteoServicio;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteService {

    private final CitaRepository citas;

    public ReporteService(CitaRepository citas) {
        this.citas = citas;
    }

    // Citas del período (según la fecha de la cita) por estado y por servicio
    @Transactional(readOnly = true)
    public AtencionesResponse atenciones(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        // La consulta solo trae los estados que tienen citas; los demás se completan con 0
        Map<EstadoCita, Long> conteo = new EnumMap<>(EstadoCita.class);
        citas.contarPorEstado(desde, hasta).forEach(c -> conteo.put(c.getEstado(), c.getTotal()));
        List<ConteoEstado> porEstado = Arrays.stream(EstadoCita.values())
                .map(estado -> new ConteoEstado(estado, conteo.getOrDefault(estado, 0L)))
                .toList();

        long total = porEstado.stream().mapToLong(ConteoEstado::total).sum();
        List<ConteoServicio> porServicio = citas.contarPorServicio(desde, hasta).stream()
                .map(ConteoServicio::de)
                .toList();

        return new AtencionesResponse(desde, hasta, total, porEstado, porServicio);
    }
}