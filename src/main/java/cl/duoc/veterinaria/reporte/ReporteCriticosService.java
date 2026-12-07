package cl.duoc.veterinaria.reporte;

import cl.duoc.veterinaria.cita.Cita;
import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.cita.EstadoCita;
import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.reporte.ReporteDtos.CriticosResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.DiaCritico;
import cl.duoc.veterinaria.reporte.ReporteDtos.ServicioCritico;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ítems críticos: cuánta agenda queda libre en los próximos días y qué servicios la están usando.
// La disponibilidad es de toda la clínica (una cita confirmada ocupa la hora sin importar el servicio),
// por eso la regla mide la agenda completa y la lista muestra los servicios con más citas activas
@Service
public class ReporteCriticosService {

    private static final List<EstadoCita> ESTADOS_ACTIVOS = List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);

    private final CitaRepository citas;
    private final List<String> bloques;
    private final int ventanaDias;
    private final int umbralLibresPct;

    public ReporteCriticosService(
            CitaRepository citas,
            @Value("${app.agenda.bloques}") List<String> bloques,
            @Value("${app.reportes.criticos.ventana-dias}") int ventanaDias,
            @Value("${app.reportes.criticos.umbral-libres-pct}") int umbralLibresPct) {
        this.citas = citas;
        this.bloques = bloques.stream().map(String::trim).toList();
        this.ventanaDias = ventanaDias;
        this.umbralLibresPct = umbralLibresPct;
    }

    @Transactional(readOnly = true)
    public CriticosResponse criticos() {
        return criticos(LocalDateTime.now(ZonaHoraria.CHILE));
    }

    // "ahora" entra como parámetro para poder probar la regla sin depender del reloj del servidor
    CriticosResponse criticos(LocalDateTime ahora) {
        LocalDate desde = ahora.toLocalDate();
        LocalDate hasta = desde.plusDays(ventanaDias - 1L);
        Map<LocalDate, Set<String>> ocupadas = horasOcupadasPorDia(desde, hasta);

        List<DiaCritico> porDia = new ArrayList<>();
        int total = 0;
        int ocupados = 0;
        for (LocalDate dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            List<String> delDia = bloquesVigentes(dia, ahora);
            Set<String> ocupadasDelDia = ocupadas.getOrDefault(dia, Set.of());
            int ocupadosDelDia = (int) delDia.stream().filter(ocupadasDelDia::contains).count();
            porDia.add(new DiaCritico(dia, delDia.size() - ocupadosDelDia));
            total += delDia.size();
            ocupados += ocupadosDelDia;
        }

        int libres = total - ocupados;
        List<ServicioCritico> servicios = citas.contarPorServicioYEstados(desde, hasta, ESTADOS_ACTIVOS).stream()
                .map(ServicioCritico::de)
                .toList();

        return new CriticosResponse(desde, hasta, total, ocupados, libres, umbralLibresPct,
                esReducida(total, libres), porDia, servicios);
    }

    // Reducida si los bloques libres son el umbral (%) o menos de los bloques que quedan en la ventana
    private boolean esReducida(int total, int libres) {
        return total > 0 && libres * 100 <= umbralLibresPct * total;
    }

    // Hoy solo cuentan los bloques que aún no han pasado; los demás días, todos
    private List<String> bloquesVigentes(LocalDate dia, LocalDateTime ahora) {
        if (!dia.equals(ahora.toLocalDate())) {
            return bloques;
        }
        return bloques.stream()
                .filter(bloque -> LocalTime.parse(bloque).isAfter(ahora.toLocalTime()))
                .toList();
    }

    // Horas con una cita confirmada, por día (una hora ocupada cuenta una sola vez)
    private Map<LocalDate, Set<String>> horasOcupadasPorDia(LocalDate desde, LocalDate hasta) {
        Map<LocalDate, Set<String>> ocupadas = new HashMap<>();
        for (Cita cita : citas.findByFechaBetweenAndEstado(desde, hasta, EstadoCita.CONFIRMADA)) {
            ocupadas.computeIfAbsent(cita.getFecha(), f -> new HashSet<>()).add(cita.getHora().toString());
        }
        return ocupadas;
    }
}