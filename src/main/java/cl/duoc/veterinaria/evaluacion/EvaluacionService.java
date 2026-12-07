package cl.duoc.veterinaria.evaluacion;

import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionRequest;
import cl.duoc.veterinaria.evaluacion.EvaluacionDtos.EvaluacionResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvaluacionService {

    private final EvaluacionRepository evaluaciones;

    public EvaluacionService(EvaluacionRepository evaluaciones) {
        this.evaluaciones = evaluaciones;
    }

    @Transactional
    public EvaluacionResponse registrar(EvaluacionRequest r) {
        Evaluacion evaluacion = new Evaluacion(r.calificacion(), limpiar(r.comentario()), limpiar(r.correo()));
        return EvaluacionResponse.de(evaluaciones.save(evaluacion));
    }

    @Transactional(readOnly = true)
    public List<EvaluacionResponse> listar() {
        return evaluaciones.findAllByOrderByCreadaEnDescIdDesc().stream()
                .map(EvaluacionResponse::de)
                .toList();
    }

    // Un campo opcional vacío o con solo espacios se guarda como nulo
    private static String limpiar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
