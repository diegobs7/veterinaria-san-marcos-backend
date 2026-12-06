package cl.duoc.veterinaria.clinica;

import static cl.duoc.veterinaria.security.Permisos.PERSONAL_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.USUARIO_VETERINARIA;

import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaPorVencerResponse;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaRequest;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaResponse;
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
@RequestMapping("/api/v1/mascotas")
@Tag(name = "Vacunas")
@SecurityRequirement(name = "bearerAuth")
public class VacunaController {

    private final VacunaService servicio;

    public VacunaController(VacunaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/vacunas-por-vencer")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Vacunas que vencen en los próximos N días (el dueño ve solo las de sus mascotas)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vacunas por vencer, la más próxima primero"),
            @ApiResponse(responseCode = "400", description = "dias fuera del rango 1 a 365"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido")})
    public List<VacunaPorVencerResponse> porVencer(@RequestParam(defaultValue = "30") int dias,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.porVencer(dias, quien);
    }

    @GetMapping("/{mascotaId}/vacunas")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Historial de vacunas de una mascota (el dueño solo ve el de las suyas)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vacunas de la más reciente a la más antigua"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "La mascota pertenece a otro dueño"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente")})
    public List<VacunaResponse> listar(@PathVariable Long mascotaId,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.listar(mascotaId, quien);
    }

    @PostMapping("/{mascotaId}/vacunas")
    @PreAuthorize(PERSONAL_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una vacuna aplicada (solo personal)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Vacuna registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o fechas incoherentes"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el personal puede registrar vacunas"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente")})
    public VacunaResponse registrar(@PathVariable Long mascotaId, @Valid @RequestBody VacunaRequest r,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.registrar(mascotaId, r, quien);
    }

    @DeleteMapping("/{mascotaId}/vacunas/{vacunaId}")
    @PreAuthorize(PERSONAL_VETERINARIA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una vacuna registrada (solo personal)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Vacuna eliminada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el personal puede eliminar vacunas"),
            @ApiResponse(responseCode = "404", description = "Mascota o vacuna inexistente")})
    public void eliminar(@PathVariable Long mascotaId, @PathVariable Long vacunaId,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        servicio.eliminar(mascotaId, vacunaId, quien);
    }
}
