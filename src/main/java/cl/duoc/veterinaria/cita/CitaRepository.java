package cl.duoc.veterinaria.cita;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    // Citas de un dueño o de un usuarioId consultado por admin, de la más próxima a la más lejana
    List<Cita> findByUsuarioIdOrderByFechaAscHoraAsc(Long usuarioId);

    // Citas confirmadas en una fecha para calcular bloques ocupados
    List<Cita> findByFechaAndEstadoOrderByHoraAsc(LocalDate fecha, EstadoCita estado);

    // Regla 409: ¿hay OTRA cita con ese estado en la misma fecha y hora?
    boolean existsByFechaAndHoraAndEstadoAndIdNot(LocalDate fecha, LocalTime hora, EstadoCita estado, Long id);

    // La misma mascota ya tiene una cita activa a esa hora
    boolean existsByMascotaIdAndFechaAndHoraAndEstadoNot(
            Long mascotaId, LocalDate fecha, LocalTime hora, EstadoCita estado);

    // Para no borrar un servicio que tiene citas
    boolean existsByServicioId(Long servicioId);

    // Para no borrar un usuario que tiene citas, ni como cliente ni por sus mascotas
    boolean existsByUsuarioId(Long usuarioId);

    boolean existsByMascotaDuenoId(Long duenoId);

    // Reporte de atenciones: citas del período agrupadas por estado (según la fecha de la cita)
    @Query("""
            select c.estado as estado, count(c) as total
            from Cita c
            where c.fecha between :desde and :hasta
            group by c.estado
            """)
    List<ConteoPorEstado> contarPorEstado(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    // Reporte de atenciones: citas del período agrupadas por servicio, de la más pedida a la menos pedida
    @Query("""
            select s.id as servicioId, s.titulo as servicio, count(c) as total
            from Cita c join c.servicio s
            where c.fecha between :desde and :hasta
            group by s.id, s.titulo
            order by count(c) desc, s.titulo
            """)
    List<ConteoPorServicio> contarPorServicio(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

        // Ítems críticos: citas confirmadas del rango, para saber qué horas están ocupadas
    List<Cita> findByFechaBetweenAndEstado(LocalDate desde, LocalDate hasta, EstadoCita estado);

    // Ítems críticos: citas del rango con alguno de los estados dados, por servicio, de la más a la menos pedida
    @Query("""
            select s.id as servicioId, s.titulo as servicio, count(c) as total
            from Cita c join c.servicio s
            where c.fecha between :desde and :hasta
              and c.estado in :estados
            group by s.id, s.titulo
            order by count(c) desc, s.titulo
            """)
    List<ConteoPorServicio> contarPorServicioYEstados(@Param("desde") LocalDate desde,
                                                       @Param("hasta") LocalDate hasta,
                                                       @Param("estados") List<EstadoCita> estados);
}