package cl.duoc.veterinaria.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.servicio.Servicio;
import cl.duoc.veterinaria.servicio.ServicioRepository;
import cl.duoc.veterinaria.usuario.Aplicacion;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

// Pruebas unitarias de las reglas de las citas. No necesitan MySQL: los repositorios se simulan con Mockito
@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    @Mock
    private CitaRepository citas;
    @Mock
    private ServicioRepository servicios;
    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private CitaService servicio;

    private static final UsuarioPrincipal DUENO = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal OTRO_DUENO = new UsuarioPrincipal(9L, "otro@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private static final LocalDate FECHA = LocalDate.now().plusDays(3);
    private static final LocalTime HORA = LocalTime.of(10, 0);

    private Usuario ana;
    private Servicio consulta;
    private Cita cita;

    @BeforeEach
    void preparar() {
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);
        consulta = new Servicio("SV001", "Consulta general", null, "Perro / Gato", "30 min", 15000);
        ReflectionTestUtils.setField(consulta, "id", 1L);
        cita = new Cita(ana, consulta, "Firulais", "Perro", FECHA, HORA);
        ReflectionTestUtils.setField(cita, "id", 7L);
    }

    @Test
    void confirmarEnUnHorarioOcupadoResponde409() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));
        when(citas.existsByFechaAndHoraAndEstadoAndIdNot(FECHA, HORA, EstadoCita.CONFIRMADA, 7L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.cambiarEstado(7L, EstadoCita.CONFIRMADA, RECEPCIONISTA))
                .isInstanceOf(ApiException.class)
                .hasMessage("El horario ya está ocupado por otra cita confirmada")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
        assertThat(cita.getEstado()).isEqualTo(EstadoCita.PENDIENTE);
    }

    @Test
    void confirmarEnUnHorarioLibreCambiaElEstado() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));
        when(citas.existsByFechaAndHoraAndEstadoAndIdNot(FECHA, HORA, EstadoCita.CONFIRMADA, 7L)).thenReturn(false);

        var respuesta = servicio.cambiarEstado(7L, EstadoCita.CONFIRMADA, RECEPCIONISTA);

        assertThat(respuesta.estado()).isEqualTo(EstadoCita.CONFIRMADA);
        assertThat(respuesta.codigo()).isEqualTo("SOL-0007");
        assertThat(respuesta.hora()).isEqualTo("10:00");
    }

    @Test
    void unDuenoNoPuedeConfirmarSuCita() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));

        assertThatThrownBy(() -> servicio.cambiarEstado(7L, EstadoCita.CONFIRMADA, DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void unDuenoPuedeCancelarSuCita() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));

        var respuesta = servicio.cambiarEstado(7L, EstadoCita.CANCELADA, DUENO);

        assertThat(respuesta.estado()).isEqualTo(EstadoCita.CANCELADA);
    }

    @Test
    void unDuenoNoPuedeVerLaCitaDeOtro() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));

        assertThatThrownBy(() -> servicio.obtener(7L, OTRO_DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void unaCitaCanceladaNoSePuedeModificar() {
        cita.setEstado(EstadoCita.CANCELADA);
        when(citas.findById(7L)).thenReturn(Optional.of(cita));

        assertThatThrownBy(() -> servicio.cambiarEstado(7L, EstadoCita.CONFIRMADA, RECEPCIONISTA))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void laMismaMascotaNoPuedeTenerDosCitasALaMismaHora() {
        when(servicios.findById(1L)).thenReturn(Optional.of(consulta));
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(citas.existsByUsuarioIdAndMascotaIgnoreCaseAndFechaAndHoraAndEstadoNot(
                eq(5L), eq("Firulais"), eq(FECHA), eq(HORA), eq(EstadoCita.CANCELADA))).thenReturn(true);

        CitaRequest pedido = new CitaRequest(1L, "Firulais", "Perro", FECHA, "10:00");

        assertThatThrownBy(() -> servicio.crear(pedido, DUENO))
                .isInstanceOf(ApiException.class)
                .hasMessage("Tu mascota ya tiene una cita ese día a esa hora")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
        verify(citas, never()).save(any());
    }

    @Test
    void agendarConUnServicioInexistenteResponde404() {
        when(servicios.findById(anyLong())).thenReturn(Optional.empty());

        CitaRequest pedido = new CitaRequest(99L, "Firulais", "Perro", FECHA, "10:00");

        assertThatThrownBy(() -> servicio.crear(pedido, DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);
        verify(usuarios, never()).findById(anyLong());
        verify(citas, never()).existsByUsuarioIdAndMascotaIgnoreCaseAndFechaAndHoraAndEstadoNot(
                anyLong(), anyString(), any(), any(), any());
    }
}
