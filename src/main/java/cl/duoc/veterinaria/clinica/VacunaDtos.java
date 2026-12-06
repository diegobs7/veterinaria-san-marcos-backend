package cl.duoc.veterinaria.clinica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class VacunaDtos {

    private VacunaDtos() {
    }

    public record VacunaRequest(
            @NotBlank(message = "Ingresa el nombre de la vacuna")
            @Size(max = 80, message = "El nombre de la vacuna admite hasta 80 caracteres")
            String nombre,

            @NotNull(message = "Ingresa la fecha de aplicación")
            LocalDate fechaAplicacion,

            @NotNull(message = "Ingresa la fecha de vencimiento")
            LocalDate fechaVencimiento,

            @Size(max = 255, message = "La observación admite hasta 255 caracteres")
            String observacion) {
    }

    public record VacunaResponse(
            Long id,
            Long mascotaId,
            String nombre,
            LocalDate fechaAplicacion,
            LocalDate fechaVencimiento,
            String observacion,
            String registradaPor) {

        public static VacunaResponse de(Vacuna v) {
            return new VacunaResponse(
                    v.getId(),
                    v.getMascota().getId(),
                    v.getNombre(),
                    v.getFechaAplicacion(),
                    v.getFechaVencimiento(),
                    v.getObservacion(),
                    v.getRegistradaPor().getNombre());
        }
    }

    public record VacunaPorVencerResponse(
            Long id,
            Long mascotaId,
            String mascotaNombre,
            Long duenoId,
            String duenoNombre,
            String nombre,
            LocalDate fechaVencimiento,
            long diasRestantes) {

        public static VacunaPorVencerResponse de(Vacuna v, LocalDate hoy) {
            return new VacunaPorVencerResponse(
                    v.getId(),
                    v.getMascota().getId(),
                    v.getMascota().getNombre(),
                    v.getMascota().getDueno().getId(),
                    v.getMascota().getDueno().getNombre(),
                    v.getNombre(),
                    v.getFechaVencimiento(),
                    java.time.temporal.ChronoUnit.DAYS.between(hoy, v.getFechaVencimiento()));
        }
    }
}
