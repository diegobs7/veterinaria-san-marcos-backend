package cl.duoc.veterinaria.cita;

import static cl.duoc.veterinaria.security.Permisos.ADMIN_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.DUENO_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.USUARIO_VETERINARIA;

import cl.duoc.veterinaria.cita.CitaDtos.CambioEstadoRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaResponse;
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
@RequestMapping("/api/v1/citas")
@Tag(name = "Citas")
@SecurityRequirement(name = "bearerAuth") // todas las rutas de citas piden token
public class CitaController {

    private final CitaService servicio;

    public CitaController(CitaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Listar citas: el dueño ve solo las suyas; el administrador y el recepcionista ven todas")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de citas"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Usuario de otra aplicación")})
    public List<CitaResponse> listar(@AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.listar(quien);
    }

    @GetMapping("/{id}")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Ver el detalle de una cita")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "La cita es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente")})
    public CitaResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.obtener(id, quien);
    }

    @PostMapping
    @PreAuthorize(DUENO_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar una cita (solo dueño). Queda en estado PENDIENTE")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (por ejemplo, fecha pasada u hora mal escrita)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo un dueño puede agendar"),
            @ApiResponse(responseCode = "404", description = "El servicio indicado no existe"),
            @ApiResponse(responseCode = "409", description = "La mascota ya tiene una cita ese día a esa hora")})
    public CitaResponse crear(@Valid @RequestBody CitaRequest body, @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.crear(body, quien);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Cambiar el estado de una cita. El dueño solo puede cancelar las suyas")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "El dueño intenta confirmar, o la cita es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente"),
            @ApiResponse(responseCode = "409", description = "Horario ocupado por otra cita confirmada, o la cita ya está cancelada")})
    public CitaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest body,
                                      @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.cambiarEstado(id, body.estado(), quien);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(ADMIN_VETERINARIA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una cita (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cita eliminada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente")})
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
