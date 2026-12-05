package cl.duoc.veterinaria.reporte;

import cl.duoc.veterinaria.mascota.MascotaRepository;
import cl.duoc.veterinaria.reporte.ReporteDtos.ConteoEspecie;
import cl.duoc.veterinaria.reporte.ReporteDtos.PacientesNuevosResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportePacientesService {

    private final MascotaRepository mascotas;

    public ReportePacientesService(MascotaRepository mascotas) {
        this.mascotas = mascotas;
    }

    // Mascotas registradas en el período (según su fecha de creación), por especie
    @Transactional(readOnly = true)
    public PacientesNuevosResponse pacientesNuevos(LocalDate desde, LocalDate hasta) {
        PeriodoReporte.validar(desde, hasta);

        // 'hasta' se incluye completo: la consulta corta en el inicio del día siguiente
        List<ConteoEspecie> porEspecie = mascotas
                .contarPorEspecie(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay())
                .stream()
                .map(ConteoEspecie::de)
                .toList();

        long total = porEspecie.stream().mapToLong(ConteoEspecie::total).sum();

        return new PacientesNuevosResponse(desde, hasta, total, porEspecie);
    }
}