package cl.duoc.veterinaria.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.cita.CitaDtos.CitaRequest;
import cl.duoc.veterinaria.cita.CitaDtos.ReagendarCitaRequest;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.mascota.MascotaRepository;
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

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    @Mock
    private CitaRepository citas;
    @Mock
    private ServicioRepository servicios;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private MascotaRepository mascotas;

    @InjectMocks
    private CitaService servicio;

    private static final UsuarioPrincipal DUENO = new UsuarioPrincipal(5L, "ana@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal OTRO_DUENO = new UsuarioPrincipal(9L, "otro@duocuc.cl", "DUENO", Aplicacion.VETERINARIA);
    private static final UsuarioPrincipal RECEPCIONISTA = new UsuarioPrincipal(2L, "recepcion@duocuc.cl", "RECEPCIONISTA", Aplicacion.VETERINARIA);

    private static final LocalDate FECHA = LocalDate.now().plusDays(3);
    private static final LocalTime HORA = LocalTime.of(10, 0);

    private Usuario ana;
    private Usuario beto;
    private Servicio consulta;
    private Mascota firulais;
    private Mascota rockyAjeno;
    private Cita cita;

    @BeforeEach
    void preparar() {
        ana = new Usuario("Ana", "ana@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(ana, "id", 5L);

        beto = new Usuario("Beto", "beto@duocuc.cl", "hash", null, Aplicacion.VETERINARIA);
        ReflectionTestUtils.setField(beto, "id", 9L);

        consulta = new Servicio("SV001", "Consulta general", null, "Perro / Gato", "30 min", 15000);
        ReflectionTestUtils.setField(consulta, "id", 1L);

        firulais = new Mascota(ana, "Firulais", "Perro", "Mestizo", "Macho", null, false, null);
        ReflectionTestUtils.setField(firulais, "id", 11L);

        rockyAjeno = new Mascota(beto, "Rocky", "Perro", "Labrador", "Macho", null, true, null);
        ReflectionTestUtils.setField(rockyAjeno, "id", 22L);

        cita = new Cita(ana, consulta, firulais, FECHA, HORA);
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
        assertThat(respuesta.mascotaId()).isEqualTo(11L);
        assertThat(respuesta.mascota()).isEqualTo("Firulais");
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
        when(mascotas.findById(11L)).thenReturn(Optional.of(firulais));
        when(citas.existsByMascotaIdAndFechaAndHoraAndEstadoNot(
                eq(11L), eq(FECHA), eq(HORA), eq(EstadoCita.CANCELADA))).thenReturn(true);

        CitaRequest pedido = new CitaRequest(1L, 11L, FECHA, "10:00");

        assertThatThrownBy(() -> servicio.crear(pedido, DUENO))
                .isInstanceOf(ApiException.class)
                .hasMessage("Tu mascota ya tiene una cita ese día a esa hora")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
        verify(citas, never()).save(any());
    }

    @Test
    void agendarConUnServicioInexistenteResponde404() {
        when(servicios.findById(anyLong())).thenReturn(Optional.empty());

        CitaRequest pedido = new CitaRequest(99L, 11L, FECHA, "10:00");

        assertThatThrownBy(() -> servicio.crear(pedido, DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);
        verify(usuarios, never()).findById(anyLong());
        verify(mascotas, never()).findById(anyLong());
        verify(citas, never()).existsByMascotaIdAndFechaAndHoraAndEstadoNot(anyLong(), any(), any(), any());
    }

    @Test
    void agendarConMascotaDeOtroDuenoResponde403() {
        when(servicios.findById(1L)).thenReturn(Optional.of(consulta));
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));
        when(mascotas.findById(22L)).thenReturn(Optional.of(rockyAjeno));

        CitaRequest pedido = new CitaRequest(1L, 22L, FECHA, "10:00");

        assertThatThrownBy(() -> servicio.crear(pedido, DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
        verify(citas, never()).save(any());
    }

    @Test
    void reagendarEnHorarioOcupadoResponde409() {
        LocalDate nuevaFecha = FECHA.plusDays(1);
        LocalTime nuevaHora = LocalTime.of(11, 0);
        when(citas.findById(7L)).thenReturn(Optional.of(cita));
        when(citas.existsByFechaAndHoraAndEstadoAndIdNot(nuevaFecha, nuevaHora, EstadoCita.CONFIRMADA, 7L))
                .thenReturn(true);

        ReagendarCitaRequest pedido = new ReagendarCitaRequest(nuevaFecha, "11:00");

        assertThatThrownBy(() -> servicio.reagendar(7L, pedido, RECEPCIONISTA))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
        assertThat(cita.getFecha()).isEqualTo(FECHA);
        assertThat(cita.getHora()).isEqualTo(HORA);
    }

    @Test
    void verComprobanteDeOtroDuenoResponde403() {
        when(citas.findById(7L)).thenReturn(Optional.of(cita));

        assertThatThrownBy(() -> servicio.comprobante(7L, OTRO_DUENO))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void filtrarPorUsuarioIdSinRolAdminResponde403() {
        assertThatThrownBy(() -> servicio.listar(RECEPCIONISTA, 5L))
                .isInstanceOf(ApiException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
    }
}