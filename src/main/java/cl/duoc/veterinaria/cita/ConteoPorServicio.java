package cl.duoc.veterinaria.cita;

// Una fila del reporte: cuántas citas tiene un servicio (la llena Spring Data)
public interface ConteoPorServicio {

    Long getServicioId();

    String getServicio();

    long getTotal();
}