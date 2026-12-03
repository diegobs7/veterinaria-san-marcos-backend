package cl.duoc.veterinaria.mascota;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {

    List<Mascota> findByDuenoIdOrderByNombreAsc(Long duenoId);

    boolean existsByDuenoIdAndNombreIgnoreCase(Long duenoId, String nombre);

    boolean existsByDuenoIdAndNombreIgnoreCaseAndIdNot(Long duenoId, String nombre, Long id);
}