package cl.duoc.veterinaria.cita;

// Una fila del reporte: cuántas citas hay en un estado (la llena Spring Data)
public interface ConteoPorEstado {

    EstadoCita getEstado();

    long getTotal();
}