package cl.duoc.veterinaria.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.clinica.ConsultaRepository;
import cl.duoc.veterinaria.clinica.VacunaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Un usuario "tiene historial" si hay una cita, consulta o vacuna ligada a él, como cliente o como personal
@ExtendWith(MockitoExtension.class)
class HistorialDeUsuarioTest {

    @Mock
    private CitaRepository citas;
    @Mock
    private ConsultaRepository consultas;
    @Mock
    private VacunaRepository vacunas;

    @InjectMocks
    private HistorialDeUsuario historial;

    @Test
    void unUsuarioSinCitasNiFichasNoTieneHistorial() {
        assertThat(historial.tiene(7L)).isFalse();
    }

    @Test
    void unaCitaDelClienteCuentaComoHistorial() {
        when(citas.existsByUsuarioId(7L)).thenReturn(true);

        assertThat(historial.tiene(7L)).isTrue();
    }

    @Test
    void unaVacunaDeSuMascotaCuentaComoHistorial() {
        when(vacunas.existsByMascotaDuenoId(7L)).thenReturn(true);

        assertThat(historial.tiene(7L)).isTrue();
    }

    @Test
    void unaConsultaQueRegistroComoPersonalCuentaComoHistorial() {
        when(consultas.existsByRegistradaPorId(7L)).thenReturn(true);

        assertThat(historial.tiene(7L)).isTrue();
    }
}
