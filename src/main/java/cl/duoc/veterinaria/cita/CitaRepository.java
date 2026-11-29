package cl.duoc.veterinaria.cita;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    // Citas de un dueño, de la más próxima a la más lejana
    List<Cita> findByUsuarioIdOrderByFechaAscHoraAsc(Long usuarioId);

    // Regla 409: ¿hay OTRA cita con ese estado en la misma fecha y hora?
    boolean existsByFechaAndHoraAndEstadoAndIdNot(LocalDate fecha, LocalTime hora, EstadoCita estado, Long id);

    // La misma mascota del mismo dueño ya tiene una cita activa a esa hora
    boolean existsByUsuarioIdAndMascotaIgnoreCaseAndFechaAndHoraAndEstadoNot(
            Long usuarioId, String mascota, LocalDate fecha, LocalTime hora, EstadoCita estado);

    // Para no borrar un servicio que tiene citas
    boolean existsByServicioId(Long servicioId);
}
