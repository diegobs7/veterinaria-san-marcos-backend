package cl.duoc.veterinaria.reporte;

import static cl.duoc.veterinaria.security.Permisos.ADMIN_VETERINARIA;

import cl.duoc.veterinaria.reporte.ReporteDtos.AtencionesResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.CriticosResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.PacientesNuevosResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes")
@SecurityRequirement(name = "bearerAuth")
public class ReporteController {

    private final ReporteService atenciones;
    private final ReportePacientesService pacientes;
    private final ReporteCriticosService criticos;

    public ReporteController(ReporteService atenciones, ReportePacientesService pacientes,
                             ReporteCriticosService criticos) {
        this.atenciones = atenciones;
        this.pacientes = pacientes;
        this.criticos = criticos;
    }

    @GetMapping("/atenciones")
    @PreAuthorize(ADMIN_VETERINARIA)
    @Operation(summary = "Reporte de atenciones del período, por estado y por servicio (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte del período"),
            @ApiResponse(responseCode = "400", description = "Falta una fecha, su formato es inválido o 'desde' es posterior a 'hasta'"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente")})
    public AtencionesResponse atenciones(
            @Parameter(description = "Primer día del período (AAAA-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Último día del período, incluido (AAAA-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return atenciones.atenciones(desde, hasta);
    }

    @GetMapping("/pacientes-nuevos")
    @PreAuthorize(ADMIN_VETERINARIA)
    @Operation(summary = "Pacientes nuevos del período: mascotas registradas, por especie (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pacientes nuevos del período"),
            @ApiResponse(responseCode = "400", description = "Falta una fecha, su formato es inválido o 'desde' es posterior a 'hasta'"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente")})
    public PacientesNuevosResponse pacientesNuevos(
            @Parameter(description = "Primer día del período (AAAA-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Último día del período, incluido (AAAA-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return pacientes.pacientesNuevos(desde, hasta);
    }

    @GetMapping("/criticos")
    @PreAuthorize(ADMIN_VETERINARIA)
    @Operation(summary = "Ítems críticos: agenda libre de los próximos días y servicios con más citas activas (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado de la agenda en la ventana configurada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente")})
    public CriticosResponse criticos() {
        return criticos.criticos();
    }
}