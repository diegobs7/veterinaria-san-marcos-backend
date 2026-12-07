package cl.duoc.veterinaria.contacto;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, Long> {

    List<MensajeContacto> findAllByOrderByCreadoEnDescIdDesc();
}
