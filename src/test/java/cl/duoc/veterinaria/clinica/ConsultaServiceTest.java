package cl.duoc.veterinaria.clinica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaRequest;
import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaResponse;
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
class ConsultaServiceTest {

    @Mock
    private ConsultaRepository consultas;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private MascotaRepository mascotas;

    private ConsultaService servicio;

    private static final UsuarioPrincipal DUENO = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal OTRO_DUENO = new UsuarioPrincipal(9L, "otro@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private Usuario ana;
    private Usuario recepcion;
    private Mascota rocky;

    @BeforeEach
    void preparar() {
        servicio = new ConsultaService(consultas, usuarios, new AccesoMascota(mascotas));
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);
        recepcion = new Usuario("Rita", "recepcion@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(recepcion, "id", 2L);
        rocky = new Mascota(ana, "Rocky", "Perro", "Labrador", "Macho", LocalDate.of(2020, 5, 10), true, null);
        ReflectionTestUtils.setField(rocky, "id", 7L);
    }

    private ConsultaRequest request(LocalDate fecha, LocalDate proximoControl) {
        return new ConsultaRequest(fecha, "  Control anual  ", " Sano ", "", "  ", proximoControl);
    }

    @Test
    void registrarGuardaLaConsultaConLosCamposLimpios() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(usuarios.findById(2L)).thenReturn(Optional.of(recepcion));
        when(consultas.save(any(Consulta.class))).thenAnswer(inv -> inv.getArgument(0));
        LocalDate hoy = LocalDate.now(ZonaHoraria.CHILE);

        ConsultaResponse r = servicio.registrar(7L, request(hoy, hoy.plusMonths(6)), RECEPCIONISTA);

        assertThat(r.motivo()).isEqualTo("Control anual");
        assertThat(r.diagnostico()).isEqualTo("Sano");
        assertThat(r.tratamiento()).isNull();
        assertThat(r.medicamentos()).isNull();
        assertThat(r.registradaPor()).isEqualTo("Rita");
        assertThat(r.mascotaId()).isEqualTo(7L);
    }

    @Test
    void registrarRechazaUnaFechaFutura() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        LocalDate manana = LocalDate.now(ZonaHoraria.CHILE).plusDays(1);

        assertThatThrownBy(() -> servicio.registrar(7L, request(manana, null), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(consultas, never()).save(any());
    }

    @Test
    void registrarRechazaUnProximoControlAnteriorALaConsulta() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        LocalDate hoy = LocalDate.now(ZonaHoraria.CHILE);

        assertThatThrownBy(() -> servicio.registrar(7L, request(hoy, hoy.minusDays(1)), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(consultas, never()).save(any());
    }

    @Test
    void registrarEnUnaMascotaInexistenteDa404() {
        when(mascotas.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar(99L, request(LocalDate.now(ZonaHoraria.CHILE), null), RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void elDuenoVeElHistorialDeSuMascota() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        Consulta c = new Consulta(rocky, recepcion, LocalDate.of(2026, 3, 1), "Control", null, null, null, null);
        when(consultas.findByMascotaIdOrderByFechaDescIdDesc(7L)).thenReturn(List.of(c));

        List<ConsultaResponse> lista = servicio.listar(7L, DUENO);

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).motivo()).isEqualTo("Control");
    }

    @Test
    void unDuenoNoVeElHistorialDeLaMascotaDeOtro() {
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));

        assertThatThrownBy(() -> servicio.listar(7L, OTRO_DUENO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(consultas, never()).findByMascotaIdOrderByFechaDescIdDesc(any());
    }

    @Test
    void eliminarUnaConsultaDeOtraMascotaDa404() {
        Mascota luna = new Mascota(ana, "Luna", "Gato", null, null, null, false, null);
        ReflectionTestUtils.setField(luna, "id", 8L);
        Consulta deLuna = new Consulta(luna, recepcion, LocalDate.of(2026, 3, 1), "Control", null, null, null, null);
        ReflectionTestUtils.setField(deLuna, "id", 30L);
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(consultas.findById(30L)).thenReturn(Optional.of(deLuna));

        assertThatThrownBy(() -> servicio.eliminar(7L, 30L, RECEPCIONISTA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(consultas, never()).delete(any());
    }

    @Test
    void eliminarBorraLaConsultaDeLaMascota() {
        Consulta c = new Consulta(rocky, recepcion, LocalDate.of(2026, 3, 1), "Control", null, null, null, null);
        ReflectionTestUtils.setField(c, "id", 30L);
        when(mascotas.findById(7L)).thenReturn(Optional.of(rocky));
        when(consultas.findById(30L)).thenReturn(Optional.of(c));

        servicio.eliminar(7L, 30L, RECEPCIONISTA);

        verify(consultas).delete(c);
    }
}
