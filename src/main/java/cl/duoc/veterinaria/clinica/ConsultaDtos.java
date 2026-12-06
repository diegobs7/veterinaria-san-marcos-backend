package cl.duoc.veterinaria.clinica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class ConsultaDtos {

    private ConsultaDtos() {
    }

    public record ConsultaRequest(
            @NotNull(message = "Ingresa la fecha de la consulta")
            LocalDate fecha,

            @NotBlank(message = "Ingresa el motivo de la consulta")
            @Size(max = 255, message = "El motivo admite hasta 255 caracteres")
            String motivo,

            @Size(max = 500, message = "El diagnóstico admite hasta 500 caracteres")
            String diagnostico,

            @Size(max = 500, message = "El tratamiento admite hasta 500 caracteres")
            String tratamiento,

            @Size(max = 255, message = "Los medicamentos admiten hasta 255 caracteres")
            String medicamentos,

            LocalDate proximoControl) {
    }

    public record ConsultaResponse(
            Long id,
            Long mascotaId,
            LocalDate fecha,
            String motivo,
            String diagnostico,
            String tratamiento,
            String medicamentos,
            LocalDate proximoControl,
            String registradaPor) {

        public static ConsultaResponse de(Consulta c) {
            return new ConsultaResponse(
                    c.getId(),
                    c.getMascota().getId(),
                    c.getFecha(),
                    c.getMotivo(),
                    c.getDiagnostico(),
                    c.getTratamiento(),
                    c.getMedicamentos(),
                    c.getProximoControl(),
                    c.getRegistradaPor().getNombre());
        }
    }
}
