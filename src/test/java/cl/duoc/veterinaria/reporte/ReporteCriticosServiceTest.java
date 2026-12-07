package cl.duoc.veterinaria.reporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.cita.Cita;
import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.cita.ConteoPorServicio;
import cl.duoc.veterinaria.cita.EstadoCita;
import cl.duoc.veterinaria.reporte.ReporteDtos.CriticosResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.DiaCritico;
import cl.duoc.veterinaria.reporte.ReporteDtos.ServicioCritico;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Pruebas unitarias de los ítems críticos. No necesitan MySQL: el repositorio se simula con Mockito.
// "Ahora" se pasa como parámetro, así las pruebas no dependen del reloj ni de la zona horaria del servidor
@ExtendWith(MockitoExtension.class)
class ReporteCriticosServiceTest {

    // 4 bloques por día, para que las cuentas se puedan hacer a mano (7 días = 28 bloques)
    private static final List<String> BLOQUES = List.of("09:00", "09:30", "10:00", "10:30");
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 7);
    private static final LocalDate DOMINGO = LUNES.plusDays(6);
    // Lunes a las 08:00: todavía no ha pasado ningún bloque de hoy
    private static final LocalDateTime AHORA = LUNES.atTime(8, 0);

    @Mock
    private CitaRepository citas;

    private ReporteCriticosService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ReporteCriticosService(citas, BLOQUES, 7, 30);
    }

    private static Cita confirmada(LocalDate fecha, String hora) {
        Cita cita = new Cita(null, null, null, fecha, LocalTime.parse(hora));
        cita.setEstado(EstadoCita.CONFIRMADA);
        return cita;
    }

    // Una cita confirmada en cada bloque de los primeros "dias" días
    private static List<Cita> ocuparDias(int dias) {
        List<Cita> lista = new ArrayList<>();
        for (int i = 0; i < dias; i++) {
            for (String bloque : BLOQUES) {
                lista.add(confirmada(LUNES.plusDays(i), bloque));
            }
        }
        return lista;
    }

    private void lasConfirmadasSon(List<Cita> lista) {
        when(citas.findByFechaBetweenAndEstado(LUNES, DOMINGO, EstadoCita.CONFIRMADA)).thenReturn(lista);
    }

    // Las filas de la consulta son interfaces de Spring Data: aquí se arman a mano
    private static ConteoPorServicio fila(Long servicioId, String servicio, long total) {
        return new ConteoPorServicio() {
            @Override
            public Long getServicioId() {
                return servicioId;
            }

            @Override
            public String getServicio() {
                return servicio;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

    @Test
    void unaAgendaSinCitasTieneTodosLosBloquesLibres() {
        CriticosResponse r = servicio.criticos(AHORA);

        assertThat(r.desde()).isEqualTo(LUNES);
        assertThat(r.hasta()).isEqualTo(DOMINGO);
        assertThat(r.bloquesTotales()).isEqualTo(28);
        assertThat(r.bloquesOcupados()).isZero();
        assertThat(r.bloquesLibres()).isEqualTo(28);
        assertThat(r.disponibilidadReducida()).isFalse();
        assertThat(r.porDia()).hasSize(7).allMatch(dia -> dia.libres() == 4);
        assertThat(r.servicios()).isEmpty();
    }

    @Test
    void unaCitaConfirmadaOcupaUnBloqueDeEseDia() {
        lasConfirmadasSon(List.of(confirmada(LUNES.plusDays(1), "09:30")));

        CriticosResponse r = servicio.criticos(AHORA);

        assertThat(r.bloquesOcupados()).isEqualTo(1);
        assertThat(r.bloquesLibres()).isEqualTo(27);
        assertThat(r.porDia()).extracting(DiaCritico::fecha, DiaCritico::libres)
                .contains(tuple(LUNES.plusDays(1), 3), tuple(LUNES, 4));
    }

    @Test
    void hoyNoCuentaLosBloquesQueYaPasaron() {
        // A las 09:45 solo quedan los bloques de las 10:00 y las 10:30; la cita de las 09:00 ya no cuenta
        lasConfirmadasSon(List.of(confirmada(LUNES, "09:00")));

        CriticosResponse r = servicio.criticos(LUNES.atTime(9, 45));

        assertThat(r.bloquesTotales()).isEqualTo(26);
        assertThat(r.bloquesOcupados()).isZero();
        assertThat(r.porDia().get(0).libres()).isEqualTo(2);
    }

    @Test
    void conExactamenteElUmbralDeBloquesLibresLaAgendaEstaReducida() {
        // 20 de 28 ocupados: quedan 8 libres (28,6 %), que es menor o igual al 30 %
        lasConfirmadasSon(ocuparDias(5));

        CriticosResponse r = servicio.criticos(AHORA);

        assertThat(r.bloquesLibres()).isEqualTo(8);
        assertThat(r.umbralLibresPct()).isEqualTo(30);
        assertThat(r.disponibilidadReducida()).isTrue();
    }

    @Test
    void conUnBloqueLibreMasQueElUmbralLaAgendaNoEstaReducida() {
        // 19 de 28 ocupados: quedan 9 libres (32,1 %), por sobre el 30 %
        lasConfirmadasSon(ocuparDias(5).subList(0, 19));

        CriticosResponse r = servicio.criticos(AHORA);

        assertThat(r.bloquesLibres()).isEqualTo(9);
        assertThat(r.disponibilidadReducida()).isFalse();
    }

    @Test
    void losServiciosVienenConSusCitasActivasEnElOrdenDelRepositorio() {
        when(citas.contarPorServicioYEstados(LUNES, DOMINGO,
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA)))
                .thenReturn(List.of(fila(3L, "Consulta urgencia", 4), fila(1L, "Consulta general", 2)));

        CriticosResponse r = servicio.criticos(AHORA);

        assertThat(r.servicios())
                .extracting(ServicioCritico::servicioId, ServicioCritico::servicio, ServicioCritico::citasActivas)
                .containsExactly(tuple(3L, "Consulta urgencia", 4L), tuple(1L, "Consulta general", 2L));
    }

    @Test
    void laVentanaTieneLosDiasConfigurados() {
        var corto = new ReporteCriticosService(citas, BLOQUES, 3, 30);

        CriticosResponse r = corto.criticos(AHORA);

        assertThat(r.hasta()).isEqualTo(LUNES.plusDays(2));
        assertThat(r.porDia()).hasSize(3);
        assertThat(r.bloquesTotales()).isEqualTo(12);
    }

    @Test
    void sinBloquesPorDelanteNoSeMarcaReducida() {
        // A las 11:00 ya pasaron todos los bloques de hoy y la ventana es de un solo día
        var unDia = new ReporteCriticosService(citas, BLOQUES, 1, 30);

        CriticosResponse r = unDia.criticos(LUNES.atTime(11, 0));

        assertThat(r.bloquesTotales()).isZero();
        assertThat(r.disponibilidadReducida()).isFalse();
    }
}