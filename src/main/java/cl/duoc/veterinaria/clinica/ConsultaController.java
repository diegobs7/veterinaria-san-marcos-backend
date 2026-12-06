package cl.duoc.veterinaria.clinica;

import static cl.duoc.veterinaria.security.Permisos.PERSONAL_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.USUARIO_VETERINARIA;

import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaRequest;
import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaResponse;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mascotas/{mascotaId}/consultas")
@Tag(name = "Consultas (ficha clínica)")
@SecurityRequirement(name = "bearerAuth")
public class ConsultaController {

    private final ConsultaService servicio;

    public ConsultaController(ConsultaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Historial clínico de una mascota (el dueño solo ve el de las suyas)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Consultas de la más reciente a la más antigua"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "La mascota pertenece a otro dueño"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente")})
    public List<ConsultaResponse> listar(@PathVariable Long mascotaId,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.listar(mascotaId, quien);
    }

    @PostMapping
    @PreAuthorize(PERSONAL_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una consulta (solo personal)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Consulta registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o fechas incoherentes"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el personal puede registrar consultas"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente")})
    public ConsultaResponse registrar(@PathVariable Long mascotaId, @Valid @RequestBody ConsultaRequest r,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.registrar(mascotaId, r, quien);
    }

    @DeleteMapping("/{consultaId}")
    @PreAuthorize(PERSONAL_VETERINARIA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una consulta (solo personal)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Consulta eliminada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el personal puede eliminar consultas"),
            @ApiResponse(responseCode = "404", description = "Mascota o consulta inexistente")})
    public void eliminar(@PathVariable Long mascotaId, @PathVariable Long consultaId,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        servicio.eliminar(mascotaId, consultaId, quien);
    }
}
