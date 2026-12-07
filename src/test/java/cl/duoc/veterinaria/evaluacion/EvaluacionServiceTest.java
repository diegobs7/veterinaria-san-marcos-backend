package cl.duoc.veterinaria.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionRequest;
import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EvaluacionServiceTest {

    @Mock
    private EvaluacionRepository evaluaciones;

    private EvaluacionService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EvaluacionService(evaluaciones);
    }

    @Test
    void registrarGuardaLaCalificacionYLimpiaElComentarioYElCorreo() {
        when(evaluaciones.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse respuesta = servicio.registrar(
                new EvaluacionRequest(5, "  Muy buena atención ", " cliente@duocuc.cl "));

        assertThat(respuesta.calificacion()).isEqualTo(5);
        assertThat(respuesta.comentario()).isEqualTo("Muy buena atención");
        assertThat(respuesta.correo()).isEqualTo("cliente@duocuc.cl");
    }

    @Test
    void elComentarioYElCorreoEnBlancoSeGuardanComoNulos() {
        when(evaluaciones.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse respuesta = servicio.registrar(new EvaluacionRequest(3, "   ", null));

        assertThat(respuesta.calificacion()).isEqualTo(3);
        assertThat(respuesta.comentario()).isNull();
        assertThat(respuesta.correo()).isNull();
    }

    @Test
    void listarEntregaLasEvaluacionesEnElOrdenDelRepositorio() {
        Evaluacion reciente = new Evaluacion(4, "Buena", null);
        Evaluacion antigua = new Evaluacion(5, null, "ana@duocuc.cl");
        ReflectionTestUtils.setField(reciente, "id", 2L);
        ReflectionTestUtils.setField(antigua, "id", 1L);
        when(evaluaciones.findAllByOrderByCreadaEnDescIdDesc()).thenReturn(List.of(reciente, antigua));

        List<EvaluacionResponse> lista = servicio.listar();

        assertThat(lista).extracting(EvaluacionResponse::id).containsExactly(2L, 1L);
        assertThat(lista).extracting(EvaluacionResponse::calificacion).containsExactly(4, 5);
    }
}
