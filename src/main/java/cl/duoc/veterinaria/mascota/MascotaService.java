package cl.duoc.veterinaria.mascota;

import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaRequest;
import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaResponse;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MascotaService {

    private static final String DUENO = "DUENO";

    private final MascotaRepository mascotas;
    private final UsuarioRepository usuarios;

    public MascotaService(MascotaRepository mascotas, UsuarioRepository usuarios) {
        this.mascotas = mascotas;
        this.usuarios = usuarios;
    }

    // El dueño ve solo sus mascotas, el personal ve todas
    @Transactional(readOnly = true)
    public List<MascotaResponse> listar(UsuarioPrincipal quien) {
        List<Mascota> lista = esDueno(quien)
                ? mascotas.findByDuenoIdOrderByNombreAsc(quien.id())
                : mascotas.findAll(Sort.by("nombre"));
        return lista.stream().map(MascotaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public MascotaResponse obtener(Long id, UsuarioPrincipal quien) {
        Mascota m = buscar(id);
        verificarAcceso(m, quien);
        return MascotaResponse.de(m);
    }

    @Transactional
    public MascotaResponse crear(MascotaRequest r, UsuarioPrincipal quien) {
        Usuario dueno = usuarios.findById(quien.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        return guardar(dueno, r, "Ya registraste una mascota con ese nombre");
    }

    // El personal registra la mascota de un cliente que llega a la veterinaria
    @Transactional
    public MascotaResponse crearParaDueno(Long duenoId, MascotaRequest r) {
        Usuario dueno = usuarios.findById(duenoId)
                .filter(u -> DUENO.equals(u.getRol().getNombre()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dueño no encontrado"));
        return guardar(dueno, r, "Este dueño ya tiene una mascota con ese nombre");
    }

    private MascotaResponse guardar(Usuario dueno, MascotaRequest r, String mensajeNombreRepetido) {
        String nombre = r.nombre().trim();

        if (mascotas.existsByDuenoIdAndNombreIgnoreCase(dueno.getId(), nombre)) {
            throw new ApiException(HttpStatus.CONFLICT, mensajeNombreRepetido);
        }

        Mascota m = new Mascota(dueno, nombre, r.especie().trim(), limpiar(r.raza()),
                limpiar(r.sexo()), r.fechaNacimiento(), r.esterilizada(), limpiar(r.comentario()));
        return MascotaResponse.de(mascotas.save(m));
    }

    @Transactional
    public MascotaResponse actualizar(Long id, MascotaRequest r, UsuarioPrincipal quien) {
        Mascota m = buscar(id);
        verificarAcceso(m, quien);
        String nombre = r.nombre().trim();

        if (mascotas.existsByDuenoIdAndNombreIgnoreCaseAndIdNot(m.getDueno().getId(), nombre, m.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya registraste una mascota con ese nombre");
        }

        m.setNombre(nombre);
        m.setEspecie(r.especie().trim());
        m.setRaza(limpiar(r.raza()));
        m.setSexo(limpiar(r.sexo()));
        m.setFechaNacimiento(r.fechaNacimiento());
        m.setEsterilizada(r.esterilizada());
        m.setComentario(limpiar(r.comentario()));
        return MascotaResponse.de(m);
    }

    @Transactional
    public void eliminar(Long id, UsuarioPrincipal quien) {
        Mascota m = buscar(id);
        verificarAcceso(m, quien);
        mascotas.delete(m);
    }

    private Mascota buscar(Long id) {
        return mascotas.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Mascota no encontrada"));
    }

    // Un dueño no puede ver ni cambiar la mascota de otra persona
    private void verificarAcceso(Mascota m, UsuarioPrincipal quien) {
        if (esDueno(quien) && !m.getDueno().getId().equals(quien.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta mascota");
        }
    }

    // Los campos opcionales vacíos se guardan como null
    private String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private boolean esDueno(UsuarioPrincipal quien) {
        return DUENO.equals(quien.rol());
    }
}