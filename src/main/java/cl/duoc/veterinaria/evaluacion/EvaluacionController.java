package cl.duoc.veterinaria.evaluacion;

import static cl.duoc.veterinaria.security.Permisos.ADMIN_VETERINARIA;

import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionRequest;
import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionResponse;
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
@RequestMapping("/api/v1/evaluaciones")
@Tag(name = "Evaluaciones")
public class EvaluacionController {

    private final EvaluacionService servicio;

    public EvaluacionController(EvaluacionService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enviar una evaluación de la atención (público, no necesita sesión)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Evaluación guardada"),
            @ApiResponse(responseCode = "400", description = "Calificación fuera de 1 a 5 o datos inválidos")})
    public EvaluacionResponse enviar(@Valid @RequestBody EvaluacionRequest r) {
        return servicio.registrar(r);
    }

    @GetMapping
    @PreAuthorize(ADMIN_VETERINARIA)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Evaluaciones, de la más reciente a la más antigua (solo administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de evaluaciones"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador de la veterinaria")})
    public List<EvaluacionResponse> listar() {
        return servicio.listar();
    }
}
