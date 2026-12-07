package cl.duoc.veterinaria.evaluacion;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {

    List<Evaluacion> findAllByOrderByCreadaEnDescIdDesc();
}
