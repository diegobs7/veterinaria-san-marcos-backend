package cl.duoc.veterinaria.servicio;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.categoria.CategoriaRepository;
import cl.duoc.veterinaria.cita.CitaRepository;
import cl.duoc.veterinaria.common.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    private ServicioRepository servicios;
    @Mock
    private CategoriaRepository categorias;
    @Mock
    private GeneradorCodigoServicio generadorCodigo;
    @Mock
    private CitaRepository citas;

    @InjectMocks
    private ServicioService servicio;

    @Test
    void noSeEliminaUnServicioQueTieneCitas() {
        Servicio consulta = new Servicio("SV001", "Consulta general", null, "Perro / Gato", "30 min", 15000);
        when(servicios.findById(1L)).thenReturn(Optional.of(consulta));
        when(citas.existsByServicioId(1L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminar(1L))
                .isInstanceOf(ApiException.class)
                .hasMessage("No se puede eliminar un servicio que tiene citas")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
        verify(servicios, never()).delete(consulta);
    }
}
