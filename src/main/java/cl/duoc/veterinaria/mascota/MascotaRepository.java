package cl.duoc.veterinaria.mascota;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {

    List<Mascota> findByDuenoIdOrderByNombreAsc(Long duenoId);

    boolean existsByDuenoIdAndNombreIgnoreCase(Long duenoId, String nombre);

    boolean existsByDuenoIdAndNombreIgnoreCaseAndIdNot(Long duenoId, String nombre, Long id);

    @Query("""
            select m.especie as especie, count(m) as total
            from Mascota m
            where m.creadaEn >= :desde and m.creadaEn < :hasta
            group by m.especie
            order by count(m) desc, m.especie
            """)
    List<ConteoPorEspecie> contarPorEspecie(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}