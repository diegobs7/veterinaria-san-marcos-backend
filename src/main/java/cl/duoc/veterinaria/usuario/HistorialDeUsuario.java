package cl.duoc.veterinaria.usuario;

import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.clinica.ConsultaRepository;
import cl.duoc.veterinaria.clinica.VacunaRepository;
import org.springframework.stereotype.Component;

// Responde si un usuario ya tiene citas o historial clínico: en ese caso no se borra, se desactiva
@Component
public class HistorialDeUsuario {

    private final CitaRepository citas;
    private final ConsultaRepository consultas;
    private final VacunaRepository vacunas;

    public HistorialDeUsuario(CitaRepository citas, ConsultaRepository consultas, VacunaRepository vacunas) {
        this.citas = citas;
        this.consultas = consultas;
        this.vacunas = vacunas;
    }

    public boolean tiene(Long usuarioId) {
        return citas.existsByUsuarioId(usuarioId)
                || citas.existsByMascotaDuenoId(usuarioId)
                || consultas.existsByMascotaDuenoId(usuarioId)
                || consultas.existsByRegistradaPorId(usuarioId)
                || vacunas.existsByMascotaDuenoId(usuarioId)
                || vacunas.existsByRegistradaPorId(usuarioId);
    }
}
