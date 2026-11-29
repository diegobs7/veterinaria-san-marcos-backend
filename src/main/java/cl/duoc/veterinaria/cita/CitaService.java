package cl.duoc.veterinaria.cita;

import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaResponse;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.servicio.Servicio;
import cl.duoc.veterinaria.servicio.ServicioRepository;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaService {

    private static final String DUENO = "DUENO";

    private final CitaRepository citas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;

    public CitaService(CitaRepository citas, ServicioRepository servicios, UsuarioRepository usuarios) {
        this.citas = citas;
        this.servicios = servicios;
        this.usuarios = usuarios;
    }

    // El dueño ve solo sus citas; el administrador y el recepcionista ven todas
    @Transactional(readOnly = true)
    public List<CitaResponse> listar(UsuarioPrincipal quien) {
        List<Cita> lista = esDueno(quien)
                ? citas.findByUsuarioIdOrderByFechaAscHoraAsc(quien.id())
                : citas.findAll(Sort.by("fecha", "hora"));
        return lista.stream().map(CitaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public CitaResponse obtener(Long id, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        verificarAcceso(c, quien);
        return CitaResponse.de(c);
    }

    @Transactional
    public CitaResponse crear(CitaRequest r, UsuarioPrincipal quien) {
        Servicio servicio = servicios.findById(r.servicioId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El servicio indicado no existe"));
        Usuario dueno = usuarios.findById(quien.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        String mascota = r.mascota().trim();
        LocalTime hora = LocalTime.parse(r.hora());

        if (citas.existsByUsuarioIdAndMascotaIgnoreCaseAndFechaAndHoraAndEstadoNot(
                dueno.getId(), mascota, r.fecha(), hora, EstadoCita.CANCELADA)) {
            throw new ApiException(HttpStatus.CONFLICT, "Tu mascota ya tiene una cita ese día a esa hora");
        }

        Cita c = new Cita(dueno, servicio, mascota, r.especie().trim(), r.fecha(), hora);
        return CitaResponse.de(citas.save(c));
    }

    @Transactional
    public CitaResponse cambiarEstado(Long id, EstadoCita nuevo, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        verificarAcceso(c, quien);

        // El dueño solo puede cancelar sus citas; confirmar o completar es del personal
        if (esDueno(quien) && nuevo != EstadoCita.CANCELADA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo puedes cancelar tus citas");
        }
        if (c.getEstado() == EstadoCita.CANCELADA) {
            throw new ApiException(HttpStatus.CONFLICT, "Una cita cancelada no se puede modificar");
        }
        // Regla de negocio: no se confirma una cita en un horario que ya tiene otra cita confirmada
        if (nuevo == EstadoCita.CONFIRMADA && citas.existsByFechaAndHoraAndEstadoAndIdNot(
                c.getFecha(), c.getHora(), EstadoCita.CONFIRMADA, c.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "El horario ya está ocupado por otra cita confirmada");
        }

        c.setEstado(nuevo);
        return CitaResponse.de(c);
    }

    @Transactional
    public void eliminar(Long id) {
        citas.delete(buscar(id));
    }

    private Cita buscar(Long id) {
        return citas.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
    }

    // Un dueño no puede ver ni cambiar la cita de otra persona
    private void verificarAcceso(Cita c, UsuarioPrincipal quien) {
        if (esDueno(quien) && !c.getUsuario().getId().equals(quien.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta cita");
        }
    }

    private boolean esDueno(UsuarioPrincipal quien) {
        return DUENO.equals(quien.rol());
    }
}
