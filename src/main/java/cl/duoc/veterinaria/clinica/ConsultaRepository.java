package cl.duoc.veterinaria.clinica;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    List<Consulta> findByMascotaIdOrderByFechaDescIdDesc(Long mascotaId);
}
