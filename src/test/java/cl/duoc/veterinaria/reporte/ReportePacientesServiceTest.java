package cl.duoc.veterinaria.reporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.ConteoPorEspecie;
import cl.duoc.veterinaria.mascota.MascotaRepository;
import cl.duoc.veterinaria.reporte.ReporteDtos.ConteoEspecie;
import cl.duoc.veterinaria.reporte.ReporteDtos.PacientesNuevosResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

// Pruebas unitarias del reporte de pacientes nuevos. No necesitan MySQL: el repositorio se simula con Mockito
@ExtendWith(MockitoExtension.class)
class ReportePacientesServiceTest {

    @Mock
    private MascotaRepository mascotas;

    @InjectMocks
    private ReportePacientesService servicio;

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    // El límite superior es el inicio del día siguiente a 'hasta', para incluir todo ese día
    private static final LocalDateTime INICIO = DESDE.atStartOfDay();
    private static final LocalDateTime FIN = HASTA.plusDays(1).atStartOfDay();

    // Las filas de la consulta son interfaces de Spring Data: aquí se arman a mano
    private static ConteoPorEspecie fila(String especie, long total) {
        return new ConteoPorEspecie() {
            @Override
            public String getEspecie() {
                return especie;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

    @Test
    void sumaElTotalYConservaElDesglosePorEspecie() {
        when(mascotas.contarPorEspecie(INICIO, FIN))
                .thenReturn(List.of(fila("perro", 4), fila("gato", 2), fila("ave", 1)));

        PacientesNuevosResponse r = servicio.pacientesNuevos(DESDE, HASTA);

        assertThat(r.total()).isEqualTo(7);
        assertThat(r.porEspecie())
                .extracting(ConteoEspecie::especie, ConteoEspecie::total)
                .containsExactly(tuple("perro", 4L), tuple("gato", 2L), tuple("ave", 1L));
        assertThat(r.desde()).isEqualTo(DESDE);
        assertThat(r.hasta()).isEqualTo(HASTA);
    }

    @Test
    void unPeriodoSinMascotasNuevasDevuelveTotalCeroYListaVacia() {
        when(mascotas.contarPorEspecie(INICIO, FIN)).thenReturn(List.of());

        PacientesNuevosResponse r = servicio.pacientesNuevos(DESDE, HASTA);

        assertThat(r.total()).isZero();
        assertThat(r.porEspecie()).isEmpty();
    }

    @Test
    void incluyeElDiaHastaCompletoConsultandoHastaElInicioDelDiaSiguiente() {
        // Con otros límites el stub no coincide y la prueba falla
        when(mascotas.contarPorEspecie(LocalDateTime.of(2026, 12, 31, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0)))
                .thenReturn(List.of(fila("gato", 1)));

        PacientesNuevosResponse r = servicio.pacientesNuevos(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 31));

        assertThat(r.total()).isEqualTo(1);
    }

    @Test
    void siDesdeEsPosteriorAHastaResponde400SinConsultarLaBase() {
        assertThatThrownBy(() -> servicio.pacientesNuevos(HASTA, DESDE))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(mascotas);
    }
}