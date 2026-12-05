package cl.duoc.veterinaria.mascota;

// Una fila del reporte: cuántas mascotas de una especie se registraron (la llena Spring Data)
public interface ConteoPorEspecie {

    String getEspecie();

    long getTotal();
}