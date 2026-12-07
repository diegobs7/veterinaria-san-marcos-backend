package cl.duoc.veterinaria.mascota;

import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaRequest;
import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaResponse;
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
import static cl.duoc.veterinaria.security.Permisos.DUENO_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.PERSONAL_VETERINARIA;
import static cl.duoc.veterinaria.security.Permisos.USUARIO_VETERINARIA;

@RestController
@RequestMapping("/api/v1/mascotas")
@Tag(name = "Mascotas")
@SecurityRequirement(name = "bearerAuth")
public class MascotaController {

    private final MascotaService servicio;

    public MascotaController(MascotaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Listar mascotas (el dueño ve solo las suyas; el personal ve todas)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de mascotas"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido")})
    public List<MascotaResponse> listar(@AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.listar(quien);
    }

    @GetMapping("/{id}")
    @PreAuthorize(USUARIO_VETERINARIA)
    @Operation(summary = "Ver una mascota por su id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "La mascota pertenece a otro dueño"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente")})
    public MascotaResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.obtener(id, quien);
    }

    @PostMapping
    @PreAuthorize(DUENO_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una mascota (solo dueño; el dueño sale del token)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente"),
            @ApiResponse(responseCode = "409", description = "Ya registraste una mascota con ese nombre")})
    public MascotaResponse crear(@Valid @RequestBody MascotaRequest body,
                                 @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.crear(body, quien);
    }

    @PostMapping("/dueno/{duenoId}")
    @PreAuthorize(PERSONAL_VETERINARIA)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una mascota a nombre de un dueño (solo recepcionista o administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente"),
            @ApiResponse(responseCode = "404", description = "El dueño no existe"),
            @ApiResponse(responseCode = "409", description = "Este dueño ya tiene una mascota con ese nombre")})
    public MascotaResponse crearParaDueno(@PathVariable Long duenoId, @Valid @RequestBody MascotaRequest body) {
        return servicio.crearParaDueno(duenoId, body);
    }

    @PutMapping("/{id}")
    @PreAuthorize(DUENO_VETERINARIA)
    @Operation(summary = "Modificar una mascota (solo su dueño)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota modificada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente o la mascota es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente"),
            @ApiResponse(responseCode = "409", description = "Ya registraste una mascota con ese nombre")})
    public MascotaResponse actualizar(@PathVariable Long id, @Valid @RequestBody MascotaRequest body,
                                      @AuthenticationPrincipal UsuarioPrincipal quien) {
        return servicio.actualizar(id, body, quien);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(DUENO_VETERINARIA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una mascota (solo su dueño)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente o la mascota es de otro dueño"),
            @ApiResponse(responseCode = "404", description = "Mascota inexistente"),
            @ApiResponse(responseCode = "409", description = "La mascota tiene citas")})
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal quien) {
        servicio.eliminar(id, quien);
    }
}