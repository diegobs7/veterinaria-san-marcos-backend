package cl.duoc.veterinaria.evaluacion;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class EvaluacionDtos {

    private EvaluacionDtos() {
    }

    public record EvaluacionRequest(
            @NotNull(message = "Selecciona una calificación de 1 a 5")
            @Min(value = 1, message = "La calificación mínima es 1")
            @Max(value = 5, message = "La calificación máxima es 5")
            Integer calificacion,

            @Size(max = 500, message = "El comentario admite hasta 500 caracteres")
            String comentario,

            @Email(message = "Ingresa un correo válido")
            @Size(max = 100, message = "El correo admite hasta 100 caracteres")
            String correo) {
    }

    public record EvaluacionResponse(
            Long id,
            int calificacion,
            String comentario,
            String correo,
            LocalDateTime fecha) {

        public static EvaluacionResponse de(Evaluacion e) {
            return new EvaluacionResponse(e.getId(), e.getCalificacion(), e.getComentario(), e.getCorreo(),
                    e.getCreadaEn());
        }
    }
}
