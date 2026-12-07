package cl.duoc.veterinaria.evaluacion;

import cl.duoc.veterinaria.common.ZonaHoraria;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluaciones")
public class Evaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int calificacion;

    @Column(length = 500)
    private String comentario;

    @Column(length = 100)
    private String correo;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    protected Evaluacion() {
    }

    public Evaluacion(int calificacion, String comentario, String correo) {
        this.calificacion = calificacion;
        this.comentario = comentario;
        this.correo = correo;
    }

    @PrePersist
    void alCrear() {
        this.creadaEn = LocalDateTime.now(ZonaHoraria.CHILE);
    }

    public Long getId() { return id; }
    public int getCalificacion() { return calificacion; }
    public String getComentario() { return comentario; }
    public String getCorreo() { return correo; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
}
