package cl.duoc.veterinaria.cita;

import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.cita.CitaDtos.CitaResponse;
import cl.duoc.veterinaria.cita.CitaDtos.ComprobanteCitaResponse;
import cl.duoc.veterinaria.cita.CitaDtos.DisponibilidadResponse;
import cl.duoc.veterinaria.cita.CitaDtos.ReagendarCitaRequest;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.mascota.MascotaRepository;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.servicio.Servicio;
import cl.duoc.veterinaria.servicio.ServicioRepository;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaService {

    private static final String DUENO = "DUENO";
    private static final List<String> BLOQUES_POR_DEFECTO = List.of(
            "09:00", "09:30", "10:00", "10:30", "11:00", "11:30", "12:00",
            "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30");

    private final CitaRepository citas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final MascotaRepository mascotas;
    private final List<String> bloquesAtencion;

    @Autowired
    public CitaService(
            CitaRepository citas,
            ServicioRepository servicios,
            UsuarioRepository usuarios,
            MascotaRepository mascotas,
            @Value("${app.agenda.bloques:09:00,09:30,10:00,10:30,11:00,11:30,12:00,14:00,14:30,15:00,15:30,16:00,16:30,17:00,17:30}")
            List<String> bloquesAtencion) {
        this.citas = citas;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.mascotas = mascotas;
        this.bloquesAtencion = (bloquesAtencion == null || bloquesAtencion.isEmpty())
                ? BLOQUES_POR_DEFECTO
                : bloquesAtencion.stream().map(String::trim).toList();
    }

    // Mantiene compatibilidad si alguien instancia con 4 dependencias sin bloques explícitos
    public CitaService(CitaRepository citas, ServicioRepository servicios,
                       UsuarioRepository usuarios, MascotaRepository mascotas) {
        this(citas, servicios, usuarios, mascotas, BLOQUES_POR_DEFECTO);
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listar(UsuarioPrincipal quien) {
        return listar(quien, null);
    }

    // Dueño ve solo las suyas; personal ve todas; solo admin puede filtrar por usuarioId
    @Transactional(readOnly = true)
    public List<CitaResponse> listar(UsuarioPrincipal quien, Long usuarioId) {
        if (usuarioId != null) {
            if (!esAdmin(quien)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Solo el administrador puede consultar citas por usuario");
            }
            return citas.findByUsuarioIdOrderByFechaAscHoraAsc(usuarioId)
                    .stream().map(CitaResponse::de).toList();
        }
        List<Cita> lista = esDueno(quien)
                ? citas.findByUsuarioIdOrderByFechaAscHoraAsc(quien.id())
                : citas.findAll(Sort.by("fecha", "hora"));
        return lista.stream().map(CitaResponse::de).toList();
    }

    // Bloques configurados, ocupados (citas CONFIRMADAS) y disponibles.
    // Una fecha pasada no tiene bloques disponibles, y hoy solo quedan los que aún no han pasado
    @Transactional(readOnly = true)
    public DisponibilidadResponse disponibilidad(LocalDate fecha) {
        LocalDateTime ahora = LocalDateTime.now(ZonaHoraria.CHILE);
        if (fecha.isBefore(ahora.toLocalDate())) {
            return new DisponibilidadResponse(fecha, bloquesAtencion, List.of(), List.of());
        }

        List<String> ocupados = citas.findByFechaAndEstadoOrderByHoraAsc(fecha, EstadoCita.CONFIRMADA)
                .stream()
                .map(c -> c.getHora().toString())
                .distinct()
                .toList();
        boolean esHoy = fecha.equals(ahora.toLocalDate());
        List<String> disponibles = bloquesAtencion.stream()
                .filter(bloque -> !ocupados.contains(bloque))
                .filter(bloque -> !esHoy || LocalTime.parse(bloque).isAfter(ahora.toLocalTime()))
                .toList();
        return new DisponibilidadResponse(fecha, bloquesAtencion, ocupados, disponibles);
    }

    @Transactional(readOnly = true)
    public CitaResponse obtener(Long id, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        verificarAcceso(c, quien);
        return CitaResponse.de(c);
    }

    @Transactional(readOnly = true)
    public ComprobanteCitaResponse comprobante(Long id, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        verificarAcceso(c, quien);
        return ComprobanteCitaResponse.de(c);
    }

    @Transactional
    public CitaResponse crear(CitaRequest r, UsuarioPrincipal quien) {
        // Primero lo que no necesita la base de datos: bloque válido y fecha/hora no pasada
        LocalTime hora = validarHorario(r.fecha(), r.hora());

        Servicio servicio = servicios.findById(r.servicioId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El servicio indicado no existe"));
        Usuario dueno = usuarios.findById(quien.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        Mascota mascota = mascotas.findById(r.mascotaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La mascota indicada no existe"));

        if (!mascota.getDueno().getId().equals(dueno.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No puedes agendar una cita para la mascota de otro dueño");
        }

        if (citas.existsByMascotaIdAndFechaAndHoraAndEstadoNot(
                mascota.getId(), r.fecha(), hora, EstadoCita.CANCELADA)) {
            throw new ApiException(HttpStatus.CONFLICT, "Tu mascota ya tiene una cita ese día a esa hora");
        }

        Cita c = new Cita(dueno, servicio, mascota, r.fecha(), hora);
        return CitaResponse.de(citas.save(c));
    }

    @Transactional
    public CitaResponse cambiarEstado(Long id, EstadoCita nuevo, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        verificarAcceso(c, quien);

        if (esDueno(quien) && nuevo != EstadoCita.CANCELADA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo puedes cancelar tus citas");
        }
        if (c.getEstado() == EstadoCita.CANCELADA) {
            throw new ApiException(HttpStatus.CONFLICT, "Una cita cancelada no se puede modificar");
        }
        if (c.getEstado() == EstadoCita.COMPLETADA) {
            throw new ApiException(HttpStatus.CONFLICT, "Una cita completada no se puede modificar");
        }
        if (!c.getEstado().puedePasarA(nuevo)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede pasar una cita de " + c.getEstado() + " a " + nuevo);
        }
        if (nuevo == EstadoCita.CONFIRMADA && citas.existsByFechaAndHoraAndEstadoAndIdNot(
                c.getFecha(), c.getHora(), EstadoCita.CONFIRMADA, c.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "El horario ya está ocupado por otra cita confirmada");
        }

        c.setEstado(nuevo);
        return CitaResponse.de(c);
    }

    @Transactional
    public CitaResponse reagendar(Long id, ReagendarCitaRequest r, UsuarioPrincipal quien) {
        Cita c = buscar(id);
        if (esDueno(quien)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo el personal puede reagendar citas");
        }
        if (c.getEstado() == EstadoCita.CANCELADA || c.getEstado() == EstadoCita.COMPLETADA) {
            throw new ApiException(HttpStatus.CONFLICT, "No se puede reagendar una cita cancelada o completada");
        }
        LocalTime nuevaHora = validarHorario(r.fecha(), r.hora());
        if (citas.existsByFechaAndHoraAndEstadoAndIdNot(
                r.fecha(), nuevaHora, EstadoCita.CONFIRMADA, c.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "El horario ya está ocupado por otra cita confirmada");
        }

        c.reagendar(r.fecha(), nuevaHora);
        return CitaResponse.de(c);
    }

    @Transactional
    public void eliminar(Long id) {
        citas.delete(buscar(id));
    }

    // La hora debe ser un bloque de atención y el momento elegido no puede haber pasado (hora de Chile)
    private LocalTime validarHorario(LocalDate fecha, String horaTexto) {
        if (!bloquesAtencion.contains(horaTexto)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La hora indicada no corresponde a un bloque de atención válido");
        }
        LocalTime hora = LocalTime.parse(horaTexto);
        if (LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now(ZonaHoraria.CHILE))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha y la hora elegidas ya pasaron");
        }
        return hora;
    }

    private Cita buscar(Long id) {
        return citas.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
    }

    private void verificarAcceso(Cita c, UsuarioPrincipal quien) {
        if (esDueno(quien) && !c.getUsuario().getId().equals(quien.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta cita");
        }
    }

    private boolean esDueno(UsuarioPrincipal quien) {
        return DUENO.equals(quien.rol());
    }

    private boolean esAdmin(UsuarioPrincipal quien) {
        return "ADMIN".equals(quien.rol()) || "ADMINISTRADOR".equals(quien.rol());
    }
}
