package cl.duoc.veterinaria.contacto;

import static cl.duoc.veterinaria.security.Permisos.ADMIN_VETERINARIA;

import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoRequest;
import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/contacto")
@Tag(name = "Contacto")
public class ContactoController {

    private final ContactoService servicio;

    public ContactoController(ContactoService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enviar un mensaje de contacto (público, no necesita sesión)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mensaje guardado"),
            @ApiResponse(responseCode = "400", description = "Nombre, correo o mensaje inválidos")})
    public ContactoResponse enviar(@Valid @RequestBody ContactoRequest r) {
        return servicio.registrar(r);
    }

    @GetMapping
    @PreAuthorize(ADMIN_VETERINARIA)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Mensajes de contacto, del más reciente al más antiguo (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de mensajes"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador de la veterinaria")})
    public List<ContactoResponse> listar() {
        return servicio.listar();
    }
}
