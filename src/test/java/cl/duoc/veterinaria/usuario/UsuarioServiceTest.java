package cl.duoc.veterinaria.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.auth.AuthDtos.UsuarioResponse;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.mascota.MascotaRepository;
import cl.duoc.veterinaria.rol.Rol;
import cl.duoc.veterinaria.rol.RolRepository;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.usuario.UsuarioDtos.ActualizarUsuarioRequest;
import cl.duoc.veterinaria.usuario.UsuarioDtos.CambiarRolRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

// Pruebas unitarias de las reglas de acceso al perfil. No necesitan MySQL: los repositorios se simulan con Mockito
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private RolRepository roles;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private MascotaRepository mascotas;
    @Mock
    private HistorialDeUsuario historial;

    @InjectMocks
    private UsuarioService servicio;

    private static final UsuarioPrincipal ANA = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal ADMIN = new UsuarioPrincipal(1L, "admin@duocuc.cl", "ADMINISTRADOR", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private Rol rolDueno;
    private Usuario ana;
    private Usuario beto;

    @BeforeEach
    void preparar() {
        rolDueno = new Rol("DUENO");
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", rolDueno, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);
        beto = new Usuario("Beto", "beto@duocuc.cl", "hash", rolDueno, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(beto, "id", 9L);
    }

    private ActualizarUsuarioRequest perfil(String nombre, String email) {
        return new ActualizarUsuarioRequest(nombre, email, null, null, null, null, "Maule", "Calle Los Aromos 245");
    }

    @Test
    void actualizarElPerfilPropioNoCambiaElRol() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        UsuarioResponse r = servicio.actualizar(5L, perfil("Ana Pérez", "ana@duocuc.cl"), ANA);

        assertThat(r.nombre()).isEqualTo("Ana Pérez");
        assertThat(r.rol()).isEqualTo("DUENO");
        assertThat(ana.getRol()).isSameAs(rolDueno);
        verifyNoInteractions(roles); // ni siquiera se consulta la tabla de roles
    }

    @Test
    void unDuenoNoPuedeEditarLaCuentaDeOtroUsuario() {
        assertThatThrownBy(() -> servicio.actualizar(9L, perfil("Hackeado", "beto@duocuc.cl"), ANA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(usuarios, never()).findById(any());
        assertThat(beto.getNombre()).isEqualTo("Beto");
    }

    @Test
    void laRecepcionistaNoPuedeEditarLaCuentaDeOtroUsuario() {
        assertThatThrownBy(() -> servicio.actualizar(9L, perfil("Hackeado", "beto@duocuc.cl"), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(usuarios, never()).findById(any());
    }

    @Test
    void elAdministradorSiPuedeEditarElPerfilDeOtro() {
        when(usuarios.findById(9L)).thenReturn(Optional.of(beto));

        UsuarioResponse r = servicio.actualizar(9L, perfil("Beto Soto", "beto@duocuc.cl"), ADMIN);

        assertThat(r.nombre()).isEqualTo("Beto Soto");
        assertThat(r.rol()).isEqualTo("DUENO"); // editar el perfil tampoco cambia el rol
    }

    @Test
    void nadiePuedeCambiarSuPropioRol() {
        assertThatThrownBy(() -> servicio.cambiarRol(1L, new CambiarRolRequest("RECEPCIONISTA"), ADMIN))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(usuarios, never()).findById(any());
    }

    @Test
    void eliminarUnUsuarioSinHistorialBorraTambienSusMascotas() {
        Mascota luna = mock(Mascota.class);
        when(usuarios.findById(9L)).thenReturn(Optional.of(beto));
        when(historial.tiene(9L)).thenReturn(false);
        when(mascotas.findByDuenoIdOrderByNombreAsc(9L)).thenReturn(List.of(luna));

        servicio.eliminar(9L, ADMIN);

        verify(mascotas).deleteAll(List.of(luna));
        verify(usuarios).delete(beto);
    }

    @Test
    void unUsuarioConHistorialNoSeEliminaYDa409() {
        when(usuarios.findById(9L)).thenReturn(Optional.of(beto));
        when(historial.tiene(9L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminar(9L, ADMIN))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(mascotas, never()).deleteAll(any());
        verify(usuarios, never()).delete(any());
    }

    @Test
    void nadiePuedeEliminarSuPropiaCuenta() {
        assertThatThrownBy(() -> servicio.eliminar(1L, ADMIN))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(usuarios, never()).delete(any());
    }

    @Test
    void noSePuedeAsignarUnRolDeOtraAplicacion() {
        when(usuarios.findById(9L)).thenReturn(Optional.of(beto));
        when(roles.findByNombre("VENDEDOR")).thenReturn(Optional.of(new Rol("VENDEDOR")));

        assertThatThrownBy(() -> servicio.cambiarRol(9L, new CambiarRolRequest("vendedor"), ADMIN))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(beto.getRol()).isSameAs(rolDueno);
    }
}