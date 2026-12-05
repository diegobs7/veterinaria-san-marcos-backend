package cl.duoc.veterinaria.cita;

import static cl.duoc.veterinaria.security.Permisos.ADMIN_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.DUENO_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.USUARIO_VETERINARIA;

import cl.duoc.veterinaria.cita.CitaDtos.CambioEstadoRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaResponse;
import cl.duoc.veterinaria.cita.CitaDtos.ComprobanteCitaResponse;
import cl.duoc.veterinaria.cita.CitaDtos.DisponibilidadResponse;
import cl.duoc.veterinaria.cita.CitaDtos.ReagendarCitaRequest;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/citas")
@Tag(name = "Citas")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    private final CitaService servicio;

    public CitaController(CitaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Listar citas: dueño ve las suyas; personal ve todas; administrador puede filtrar por usuarioId")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de citas"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Usuario de otra aplicación o intenta filtrar por usuarioId sin ser administrador")})
    public List<CitaResponse> listar(
            @RequestParam(required = false) Long usuarioId,
            @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.listar(quien, usuarioId);
    }

    @GetMapping("/disponibilidad")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Bloques horarios configurados, ocupados (citas confirmadas) y disponibles para una fecha. "
            + "Una fecha pasada no tiene disponibles y, si es hoy, solo quedan los bloques que aún no pasan")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disponibilidad del día"),
            @ApiResponse(responseCode = "400", description = "Fecha ausente o mal formateada (usar YYYY-MM-DD)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Usuario de otra aplicación")})
    public DisponibilidadResponse disponibilidad(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.disponibilidad(fecha);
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

    @GetMapping("/{id}/comprobante")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Comprobante de una cita (código, fecha de emisión, dueño, mascota, servicio, precio con descuento y estado). "
            + "El dueño solo puede ver los suyos")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Comprobante generado"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "El comprobante pertenece a otro dueño"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente")})
    public ComprobanteCitaResponse comprobante(@PathVariable Long id,
                                               @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.comprobante(id, quien);
    }

    @PostMapping
    @PreAuthorize(DUENO_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar una cita (solo dueño). Queda en estado PENDIENTE")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos: hora mal escrita, fuera de los bloques de atención, o fecha/hora que ya pasó"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo un dueño puede agendar, o la mascota es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "El servicio o la mascota indicados no existen"),
            @ApiResponse(responseCode = "409", description = "La mascota ya tiene una cita ese día a esa hora")})
    public CitaResponse crear(@Valid @RequestBody CitaRequest body, @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.crear(body, quien);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Cambiar el estado de una cita. El dueño solo puede cancelar las suyas. "
            + "Transiciones válidas: PENDIENTE a CONFIRMADA o CANCELADA; CONFIRMADA a COMPLETADA o CANCELADA")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "El dueño intenta confirmar, o la cita es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente"),
            @ApiResponse(responseCode = "409", description = "Horario ocupado por otra cita confirmada, cita cancelada/completada, o transición no permitida")})
    public CitaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest body,
                                      @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.cambiarEstado(id, body.estado(), quien);
    }

    @PatchMapping("/{id}/reagendar")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Reagendar fecha y hora de una cita (solo personal). Vuelve a estado PENDIENTE")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita reagendada"),
            @ApiResponse(responseCode = "400", description = "Fecha/hora pasada, hora mal escrita o fuera de los bloques de atención"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el personal puede reagendar citas"),
            @ApiResponse(responseCode = "404", description = "Cita inexistente"),
            @ApiResponse(responseCode = "409", description = "Horario ocupado por otra cita confirmada, o cita cancelada/completada")})
    public CitaResponse reagendar(@PathVariable Long id,
                                  @Valid @RequestBody ReagendarCitaRequest body,
                                  @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.reagendar(id, body, quien);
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
