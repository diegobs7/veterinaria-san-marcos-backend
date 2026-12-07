package cl.duoc.veterinaria.contacto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ContactoDtos {

    private ContactoDtos() {
    }

    public record ContactoRequest(
            @NotBlank(message = "Ingresa tu nombre")
            @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres")
            String nombre,

            @NotBlank(message = "Ingresa tu correo")
            @Email(message = "Ingresa un correo válido")
            @Size(max = 100, message = "El correo admite hasta 100 caracteres")
            String correo,

            @NotBlank(message = "Escribe tu mensaje")
            @Size(max = 500, message = "El mensaje admite hasta 500 caracteres")
            String mensaje) {
    }

    public record ContactoResponse(
            Long id,
            String nombre,
            String correo,
            String mensaje,
            LocalDateTime fecha) {

        public static ContactoResponse de(MensajeContacto m) {
            return new ContactoResponse(m.getId(), m.getNombre(), m.getCorreo(), m.getMensaje(), m.getCreadoEn());
        }
    }
}
