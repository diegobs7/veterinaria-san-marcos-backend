package cl.duoc.veterinaria.clinica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaPorVencerResponse;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaRequest;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaResponse;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.mascota.MascotaRepository;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VacunaServiceTest {

    @Mock
    private VacunaRepository vacunas;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private MascotaRepository mascotas;

    private VacunaService servicio;

    private static final UsuarioPrincipal DUENO = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal OTRO_DUENO = new UsuarioPrincipal(9L, "otro@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private Usuario ana;
    private Usuario recepcion;
    private Mascota rocky;
    private LocalDate hoy;

    @BeforeEach
    void preparar() {
        servicio = new VacunaService(vacunas, usuarios, new AccesoMascota(mascotas));
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);
        recepcion = new Usuario("Rita", "recepcion@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(recepcion, "id", 2L);
        rocky = new Mascota(ana, "Rocky", "Perro", "Labrador", "Macho", LocalDate.of(2020, 5, 10), true, null);
        ReflectionTestUtils.setField(rocky, "id", 7L);
        hoy = LocalDate.now(ZonaHoraria.CHILE);
    }

    private VacunaRequest request(LocalDate aplicacion, LocalDate vencimiento) {
        return new VacunaRequest("  Antirrábica  ", aplicacion, vencimiento, "  ");
    }

    @Test
    void registrarGuardaLaVacuna() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(usuarios.findById(2L)).thenReturn(Optional.of(recepcion));
        when(vacunas.save(any(Vacuna.class))).thenAnswer(inv -> inv.getArgument(0));

        VacunaResponse r = servicio.registrar(7L, request(hoy, hoy.plusYears(1)), RECEPCIONISTA);

        assertThat(r.nombre()).isEqualTo("Antirrábica");
        assertThat(r.observacion()).isNull();
        assertThat(r.fechaVencimiento()).isEqualTo(hoy.plusYears(1));
        assertThat(r.registradaPor()).isEqualTo("Rita");
    }

    @Test
    void registrarRechazaUnVencimientoNoPosteriorALaAplicacion() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.registrar(7L, request(hoy, hoy), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(vacunas, never()).save(any());
    }

    @Test
    void registrarRechazaUnaAplicacionFutura() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.registrar(7L, request(hoy.plusDays(1), hoy.plusYears(1)), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(vacunas, never()).save(any());
    }

    @Test
    void unDuenoNoVeLasVacunasDeLaMascotaDeOtro() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.listar(7L, OTRO_DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void eliminarUnaVacunaDeOtraMascotaDa404() {
        Mascota luna = new Mascota(ana, "Luna", "Gato", null, null, null, false, null);
        ReflectionTestUtils.setField(luna, "id", 8L);
        Vacuna deLuna = new Vacuna(luna, recepcion, "Triple felina", hoy, hoy.plusYears(1), null);
        ReflectionTestUtils.setField(deLuna, "id", 40L);
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(vacunas.findById(40L)).thenReturn(Optional.of(deLuna));

        assertThatThrownBy(() -> servicio.eliminar(7L, 40L, RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(vacunas, never()).delete(any());
    }

    @Test
    void porVencerParaElPersonalConsultaTodasLasMascotas() {
        Vacuna v = new Vacuna(rocky, recepcion, "Antirrábica", hoy.minusYears(1), hoy.plusDays(10), null);
        ReflectionTestUtils.setField(v, "id", 40L);
        when(vacunas.porVencer(hoy, hoy.plusDays(30))).thenReturn(List.of(v));

        List<VacunaPorVencerResponse> lista = servicio.porVencer(30, RECEPCIONISTA);

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).mascotaNombre()).isEqualTo("Rocky");
        assertThat(lista.get(0).duenoNombre()).isEqualTo("Ana");
        assertThat(lista.get(0).diasRestantes()).isEqualTo(10);
        verify(vacunas, never()).porVencerDeDueno(any(), any(), any());
    }

    @Test
    void porVencerParaElDuenoSoloConsultaSusMascotas() {
        when(vacunas.porVencerDeDueno(eq(5L), eq(hoy), eq(hoy.plusDays(7)))).thenReturn(List.of());

        assertThat(servicio.porVencer(7, DUENO)).isEmpty();

        verify(vacunas, never()).porVencer(any(), any());
    }

    @Test
    void porVencerRechazaDiasFueraDeRango() {
        assertThatThrownBy(() -> servicio.porVencer(0, DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> servicio.porVencer(366, DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
