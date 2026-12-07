package cl.duoc.veterinaria.clinica;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    List<Consulta> findByMascotaIdOrderByFechaDescIdDesc(Long mascotaId);

    // Para no borrar un usuario con consultas: las de sus mascotas o las que registró como personal
    boolean existsByMascotaDuenoId(Long duenoId);

    boolean existsByRegistradaPorId(Long usuarioId);
}
