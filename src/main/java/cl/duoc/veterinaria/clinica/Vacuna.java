package cl.duoc.veterinaria.clinica;

import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.usuario.Usuario;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vacunas")
public class Vacuna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne(optional = false)
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false)
    private LocalDate fechaAplicacion;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(length = 255)
    private String observacion;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    protected Vacuna() {
    }

    public Vacuna(Mascota mascota, Usuario registradaPor, String nombre, LocalDate fechaAplicacion,
            LocalDate fechaVencimiento, String observacion) {
        this.mascota = mascota;
        this.registradaPor = registradaPor;
        this.nombre = nombre;
        this.fechaAplicacion = fechaAplicacion;
        this.fechaVencimiento = fechaVencimiento;
        this.observacion = observacion;
    }

    @PrePersist
    void alCrear() {
        this.creadaEn = LocalDateTime.now(ZonaHoraria.CHILE);
    }

    public Long getId() { return id; }
    public Mascota getMascota() { return mascota; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public String getNombre() { return nombre; }
    public LocalDate getFechaAplicacion() { return fechaAplicacion; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public String getObservacion() { return observacion; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
}
