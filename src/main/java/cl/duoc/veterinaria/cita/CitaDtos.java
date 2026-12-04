package cl.duoc.veterinaria.cita;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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

    public record ReagendarCitaRequest(
            @NotNull(message = "Debes indicar la nueva fecha")
            @FutureOrPresent(message = "La fecha no puede estar en el pasado")
            LocalDate fecha,

            @NotBlank(message = "Debes indicar la nueva hora")
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "La hora debe tener el formato HH:mm")
            String hora) {
    }

    public record DisponibilidadResponse(
            LocalDate fecha,
            List<String> bloques,
            List<String> ocupados,
            List<String> disponibles) {
    }

    public record ComprobanteCitaResponse(
            Long id,
            String codigo,
            LocalDateTime fechaEmision,
            String dueno,
            String correoDueno,
            String mascota,
            String especie,
            String servicio,
            Integer precio, // Si en Servicio.java getPrecio() devuelve BigDecimal o Long, cambia Integer por ese tipo
            LocalDate fecha,
            String hora,
            EstadoCita estado) {

        public static ComprobanteCitaResponse de(Cita c) {
            String apellidos = c.getUsuario().getApellidos();
            String dueno = apellidos == null || apellidos.isBlank()
                    ? c.getUsuario().getNombre()
                    : c.getUsuario().getNombre() + " " + apellidos;
            return new ComprobanteCitaResponse(
                    c.getId(),
                    c.getCodigo(),
                    c.getCreadaEn(),
                    dueno,
                    c.getUsuario().getEmail(),
                    c.getMascota(),
                    c.getEspecie(),
                    c.getServicio().getTitulo(),
                    c.getServicio().getPrecio(),
                    c.getFecha(),
                    c.getHora().toString(),
                    c.getEstado());
        }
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
                    c.getHora().toString(),
                    c.getEstado(),
                    c.getCreadaEn());
        }
    }
}