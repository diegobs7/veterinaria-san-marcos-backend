package cl.duoc.veterinaria.reporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.cita.ConteoPorEstado;
import cl.duoc.veterinaria.cita.ConteoPorServicio;
import cl.duoc.veterinaria.cita.EstadoCita;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.reporte.ReporteDtos.AtencionesResponse;
import cl.duoc.veterinaria.reporte.ReporteDtos.ConteoEstado;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

// Pruebas unitarias del reporte de atenciones. No necesitan MySQL: el repositorio se simula con Mockito
@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private CitaRepository citas;

    @InjectMocks
    private ReporteService servicio;

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    // Las filas de las consultas son interfaces de Spring Data: aquí se arman a mano
    private static ConteoPorEstado fila(EstadoCita estado, long total) {
        return new ConteoPorEstado() {
            @Override
            public EstadoCita getEstado() {
                return estado;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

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
    void atencionesCompletaConCeroLosEstadosSinCitas() {
        when(citas.contarPorEstado(DESDE, HASTA))
                .thenReturn(List.of(fila(EstadoCita.PENDIENTE, 3), fila(EstadoCita.CONFIRMADA, 2)));
        when(citas.contarPorServicio(DESDE, HASTA))
                .thenReturn(List.of(fila(1L, "Consulta general", 4), fila(2L, "Vacuna triple felina", 1)));

        AtencionesResponse r = servicio.atenciones(DESDE, HASTA);

        assertThat(r.total()).isEqualTo(5);
        assertThat(r.porEstado())
                .extracting(ConteoEstado::estado, ConteoEstado::total)
                .containsExactly(
                        tuple(EstadoCita.PENDIENTE, 3L),
                        tuple(EstadoCita.CONFIRMADA, 2L),
                        tuple(EstadoCita.CANCELADA, 0L),
                        tuple(EstadoCita.COMPLETADA, 0L));
        assertThat(r.porServicio()).hasSize(2);
        assertThat(r.porServicio().get(0).servicio()).isEqualTo("Consulta general");
        assertThat(r.porServicio().get(0).total()).isEqualTo(4);
    }

    @Test
    void unPeriodoSinCitasDevuelveTodoEnCero() {
        when(citas.contarPorEstado(DESDE, HASTA)).thenReturn(List.of());
        when(citas.contarPorServicio(DESDE, HASTA)).thenReturn(List.of());

        AtencionesResponse r = servicio.atenciones(DESDE, HASTA);

        assertThat(r.total()).isZero();
        assertThat(r.porEstado()).hasSize(4).allMatch(e -> e.total() == 0);
        assertThat(r.porServicio()).isEmpty();
    }

    @Test
    void unSoloDiaEsUnPeriodoValido() {
        when(citas.contarPorEstado(DESDE, DESDE)).thenReturn(List.of(fila(EstadoCita.COMPLETADA, 1)));
        when(citas.contarPorServicio(DESDE, DESDE)).thenReturn(List.of(fila(1L, "Consulta general", 1)));

        AtencionesResponse r = servicio.atenciones(DESDE, DESDE);

        assertThat(r.desde()).isEqualTo(DESDE);
        assertThat(r.hasta()).isEqualTo(DESDE);
        assertThat(r.total()).isEqualTo(1);
    }

    @Test
    void siDesdeEsPosteriorAHastaResponde400SinConsultarLaBase() {
        assertThatThrownBy(() -> servicio.atenciones(HASTA, DESDE))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(citas);
    }
}