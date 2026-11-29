package cl.duoc.veterinaria.cita;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class CitaDtos {

    private CitaDtos() {
    }

    // Lo que envía el dueño al agendar. El dueño sale del token, no del cuerpo
    public record CitaRequest(
            @NotNull(message = "Debes indicar el servicio")
            Long servicioId,

            @NotBlank(message = "Debes indicar la mascota")
            @Size(max = 60, message = "El nombre de la mascota admite hasta 60 caracteres")
            String mascota,

            @NotBlank(message = "Debes indicar la especie")
            @Size(max = 30, message = "La especie admite hasta 30 caracteres")
            String especie,

            @NotNull(message = "Debes indicar la fecha")
            @FutureOrPresent(message = "La fecha no puede estar en el pasado")
            LocalDate fecha,

            @NotBlank(message = "Debes indicar la hora")
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "La hora debe tener el formato HH:mm")
            String hora) {
    }

    public record CambioEstadoRequest(
            @NotNull(message = "Debes indicar el estado")
            EstadoCita estado) {
    }

    public record CitaResponse(
            Long id,
            String codigo,
            Long usuarioId,
            String cliente,
            String correo,
            Long servicioId,
            String servicio,
            String mascota,
            String especie,
            LocalDate fecha,
            String hora,
            EstadoCita estado,
            LocalDateTime creadaEn) {

        public static CitaResponse de(Cita c) {
            String apellidos = c.getUsuario().getApellidos();
            String cliente = apellidos == null || apellidos.isBlank()
                    ? c.getUsuario().getNombre()
                    : c.getUsuario().getNombre() + " " + apellidos;
            return new CitaResponse(
                    c.getId(),
                    c.getCodigo(),
                    c.getUsuario().getId(),
                    cliente,
                    c.getUsuario().getEmail(),
                    c.getServicio().getId(),
                    c.getServicio().getTitulo(),
                    c.getMascota(),
                    c.getEspecie(),
                    c.getFecha(),
                    c.getHora().toString(), // "10:00"
                    c.getEstado(),
                    c.getCreadaEn());
        }
    }
}
