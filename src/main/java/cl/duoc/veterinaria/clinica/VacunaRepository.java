package cl.duoc.veterinaria.clinica;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VacunaRepository extends JpaRepository<Vacuna, Long> {

    List<Vacuna> findByMascotaIdOrderByFechaAplicacionDescIdDesc(Long mascotaId);

    // Para no borrar un usuario con vacunas: las de sus mascotas o las que registró como personal
    boolean existsByMascotaDuenoId(Long duenoId);

    boolean existsByRegistradaPorId(Long usuarioId);

    @Query("""
            select v from Vacuna v
            join fetch v.mascota m
            join fetch m.dueno
            where v.fechaVencimiento between :hoy and :limite
              and not exists (
                    select 1 from Vacuna n
                    where n.mascota = v.mascota
                      and lower(n.nombre) = lower(v.nombre)
                      and n.fechaVencimiento > v.fechaVencimiento)
            order by v.fechaVencimiento asc, m.nombre asc
            """)
    List<Vacuna> porVencer(@Param("hoy") LocalDate hoy, @Param("limite") LocalDate limite);

    @Query("""
            select v from Vacuna v
            join fetch v.mascota m
            join fetch m.dueno d
            where d.id = :duenoId
              and v.fechaVencimiento between :hoy and :limite
              and not exists (
                    select 1 from Vacuna n
                    where n.mascota = v.mascota
                      and lower(n.nombre) = lower(v.nombre)
                      and n.fechaVencimiento > v.fechaVencimiento)
            order by v.fechaVencimiento asc, m.nombre asc
            """)
    List<Vacuna> porVencerDeDueno(@Param("duenoId") Long duenoId,
            @Param("hoy") LocalDate hoy, @Param("limite") LocalDate limite);
}
