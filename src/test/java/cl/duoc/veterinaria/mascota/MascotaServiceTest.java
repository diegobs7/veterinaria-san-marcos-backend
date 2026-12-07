package cl.duoc.veterinaria.mascota;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaRequest;
import cl.duoc.veterinaria.mascota.MascotaDtos.MascotaResponse;
import cl.duoc.veterinaria.rol.Rol;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.usuario.Aplicacion;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

// Pruebas unitarias de las reglas de las mascotas. No necesitan MySQL: los repositorios se simulan con Mockito
@ExtendWith(MockitoExtension.class)
class MascotaServiceTest {

    @Mock
    private MascotaRepository mascotas;
    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private MascotaService servicio;

    private static final UsuarioPrincipal DUENO = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal OTRO_DUENO = new UsuarioPrincipal(9L, "otro@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private Usuario ana;
    private Mascota rocky;

    @BeforeEach
    void preparar() {
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);
        rocky = new Mascota(ana, "Rocky", "Perro", "Labrador", "Macho", LocalDate.of(2020, 5, 10), true, null);
        ReflectionTestUtils.setField(rocky, "id", 7L);
    }

    private MascotaRequest request(String nombre) {
        return new MascotaRequest(nombre, "Gato", "", "Hembra", null, false, "  Muy juguetona  ");
    }

    @Test
    void crearRegistraLaMascotaDelDuenoDelToken() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCase(5L, "Luna")).thenReturn(false);
        when(mascotas.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        MascotaResponse r = servicio.crear(request("  Luna  "), DUENO);

        assertThat(r.nombre()).isEqualTo("Luna");
        assertThat(r.duenoId()).isEqualTo(5L);
        assertThat(r.raza()).isNull(); // la raza vacía se guarda como null
        assertThat(r.comentario()).isEqualTo("Muy juguetona");
    }

    @Test
    void crearConNombreRepetidoResponde409() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCase(5L, "Rocky")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(request("Rocky"), DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(mascotas, never()).save(any());
    }

    @Test
    void elDuenoNoPuedeVerLaMascotaDeOtro() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.obtener(7L, OTRO_DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void obtenerUnaMascotaInexistenteResponde404() {
        when(mascotas.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener(99L, DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void elDuenoListaSoloSusMascotas() {
        when(mascotas.findByDuenoIdOrderByNombreAsc(5L)).thenReturn(List.of(rocky));

        List<MascotaResponse> lista = servicio.listar(DUENO);

        assertThat(lista).hasSize(1);
        verify(mascotas, never()).findAll(any(Sort.class));
    }

    @Test
    void elPersonalListaTodasLasMascotas() {
        when(mascotas.findAll(any(Sort.class))).thenReturn(List.of(rocky));

        List<MascotaResponse> lista = servicio.listar(RECEPCIONISTA);

        assertThat(lista).hasSize(1);
        verify(mascotas, never()).findByDuenoIdOrderByNombreAsc(any());
    }

    @Test
    void laListaIncluyeLosDatosDeContactoDelDueno() {
        ReflectionTestUtils.setField(ana, "apellidos", "Pérez");
        ReflectionTestUtils.setField(ana, "telefono", "+56911112222");
        when(mascotas.findAll(any(Sort.class))).thenReturn(List.of(rocky));

        MascotaResponse r = servicio.listar(RECEPCIONISTA).get(0);

        assertThat(r.duenoNombre()).isEqualTo("Ana Pérez");
        assertThat(r.duenoCorreo()).isEqualTo("ana@duocuc.cl");
        assertThat(r.duenoTelefono()).isEqualTo("+56911112222");
    }

    @Test
    void sinApellidosElNombreDelDuenoQuedaSoloConElNombre() {
        when(mascotas.findAll(any(Sort.class))).thenReturn(List.of(rocky));

        assertThat(servicio.listar(RECEPCIONISTA).get(0).duenoNombre()).isEqualTo("Ana");
    }

    @Test
    void actualizarCambiaLosDatosDeLaMascota() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCaseAndIdNot(5L, "Rocco", 7L)).thenReturn(false);

        MascotaResponse r = servicio.actualizar(7L, request("Rocco"), DUENO);

        assertThat(r.nombre()).isEqualTo("Rocco");
        assertThat(r.especie()).isEqualTo("Gato");
        assertThat(r.esterilizada()).isFalse();
        assertThat(r.comentario()).isEqualTo("Muy juguetona");
    }

    @Test
    void actualizarConElNombreDeOtraMascotaResponde409() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCaseAndIdNot(5L, "Luna", 7L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.actualizar(7L, request("Luna"), DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void elDuenoNoPuedeEliminarLaMascotaDeOtro() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.eliminar(7L, OTRO_DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(mascotas, never()).delete(any());
    }

    @Test
    void elDuenoEliminaSuPropiaMascota() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        servicio.eliminar(7L, DUENO);

        verify(mascotas).delete(rocky);
    }

    @Test
    void elPersonalRegistraLaMascotaDeUnDueno() {
        ana.setRol(new Rol("DUENO"));
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCase(5L, "Luna")).thenReturn(false);
        when(mascotas.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        MascotaResponse r = servicio.crearParaDueno(5L, request("  Luna  "));

        assertThat(r.nombre()).isEqualTo("Luna");
        assertThat(r.duenoId()).isEqualTo(5L);
    }

    @Test
    void registrarParaUnDuenoInexistenteResponde404() {
        when(usuarios.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crearParaDueno(99L, request("Luna")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(mascotas, never()).save(any());
    }

    @Test
    void noSePuedeRegistrarUnaMascotaAUnUsuarioQueNoEsDueno() {
        ana.setRol(new Rol("RECEPCIONISTA"));
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servicio.crearParaDueno(5L, request("Luna")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(mascotas, never()).save(any());
    }

    @Test
    void registrarParaUnDuenoConNombreRepetidoResponde409() {
        ana.setRol(new Rol("DUENO"));
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(mascotas.existsByDuenoIdAndNombreIgnoreCase(5L, "Rocky")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crearParaDueno(5L, request("Rocky")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getMessage()).isEqualTo("Este dueño ya tiene una mascota con ese nombre");
                });
        verify(mascotas, never()).save(any());
    }
}