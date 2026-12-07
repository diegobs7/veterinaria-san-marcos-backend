package cl.duoc.veterinaria.mascota;

import cl.duoc.veterinaria.usuario.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class MascotaDtos {

    private MascotaDtos() {
    }

    public record MascotaRequest(
            @NotBlank(message = "Ingresa el nombre de la mascota")
            @Size(max = 60, message = "El nombre de la mascota admite hasta 60 caracteres")
            String nombre,

            @NotBlank(message = "Ingresa la especie")
            @Size(max = 30, message = "La especie admite hasta 30 caracteres")
            String especie,

            @Size(max = 60, message = "La raza admite hasta 60 caracteres")
            String raza,

            @Pattern(regexp = "^(Macho|Hembra)?$", message = "El sexo debe ser Macho o Hembra")
            String sexo,

            @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
            LocalDate fechaNacimiento,

            boolean esterilizada,
        
            @Size(max = 255, message = "El comentario tiene un maximo de 255 caracteres")
            String comentario) {
    }

    public record MascotaResponse(
            Long id,
            Long duenoId,
            String nombre,
            String especie,
            String raza,
            String sexo,
            LocalDate fechaNacimiento,
            boolean esterilizada,
            String comentario,
            String duenoNombre,
            String duenoCorreo,
            String duenoTelefono) {

        public static MascotaResponse de(Mascota m) {
            Usuario dueno = m.getDueno();
            String apellidos = dueno.getApellidos();
            String nombreDueno = apellidos == null || apellidos.isBlank()
                    ? dueno.getNombre()
                    : dueno.getNombre() + " " + apellidos;
            return new MascotaResponse(
                    m.getId(),
                    m.getDueno().getId(),
                    m.getNombre(),
                    m.getEspecie(),
                    m.getRaza(),
                    m.getSexo(),
                    m.getFechaNacimiento(),
                    m.isEsterilizada(),
                    m.getComentario(),
                    nombreDueno,
                    dueno.getEmail(),
                    dueno.getTelefono());
        }
    }
}