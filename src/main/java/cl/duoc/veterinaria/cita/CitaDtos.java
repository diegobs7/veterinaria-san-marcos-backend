package cl.duoc.veterinaria.cita;

import cl.duoc.veterinaria.servicio.Servicio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class CitaDtos {

    private CitaDtos() {
    }

    // Lo que envía el dueño al agendar. El dueño sale del token y la mascota se valida por id.
    // La fecha NO se valida aquí con @FutureOrPresent: esa anotación usa la zona horaria del servidor
    // (UTC en la EC2) y rechazaría "hoy" por la tarde. CitaService la valida con la hora de Chile
    public record CitaRequest(
            @NotNull(message = "Debes indicar el servicio")
            Long servicioId,

            @NotNull(message = "Debes indicar la mascota")
            Long mascotaId,

            @NotNull(message = "Debes indicar la fecha")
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

    // precio = lo que paga el cliente (con el descuento aplicado, igual que precioFinal() del frontend)
    public record ComprobanteCitaResponse(
            Long id,
            String codigo,
            LocalDateTime fechaEmision,
            String dueno,
            String correoDueno,
            Long mascotaId,
            String mascota,
            String especie,
            String servicio,
            Integer precio,
            Integer descuento,
            LocalDate fecha,
            String hora,
            EstadoCita estado) {

        public static ComprobanteCitaResponse de(Cita c) {
            String apellidos = c.getUsuario().getApellidos();
            String dueno = apellidos == null || apellidos.isBlank()
                    ? c.getUsuario().getNombre()
                    : c.getUsuario().getNombre() + " " + apellidos;
            Servicio s = c.getServicio();
            return new ComprobanteCitaResponse(
                    c.getId(),
                    c.getCodigo(),
                    c.getCreadaEn(),
                    dueno,
                    c.getUsuario().getEmail(),
                    c.getMascota().getId(),
                    c.getMascota().getNombre(),
                    c.getMascota().getEspecie(),
                    s.getTitulo(),
                    precioFinal(s),
                    s.getDescuento(),
                    c.getFecha(),
                    c.getHora().toString(),
                    c.getEstado());
        }

        private static Integer precioFinal(Servicio s) {
            Integer descuento = s.getDescuento();
            if (descuento == null || descuento <= 0) {
                return s.getPrecio();
            }
            return (int) Math.round(s.getPrecio() * (100 - descuento) / 100.0);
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
            Long mascotaId,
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
                    c.getMascota().getId(),
                    c.getMascota().getNombre(),
                    c.getMascota().getEspecie(),
                    c.getFecha(),
                    c.getHora().toString(),
                    c.getEstado(),
                    c.getCreadaEn());
        }
    }
}
