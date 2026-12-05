package cl.duoc.veterinaria.cita;

import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.servicio.Servicio;
import cl.duoc.veterinaria.usuario.Usuario;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "citas")
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoCita estado = EstadoCita.PENDIENTE;

    @Column(name = "creada_en", nullable = false, updatable = false)
    private LocalDateTime creadaEn;

    @PrePersist
    void alCrear() {
        // Hora de Chile: es la "fecha de emisión" que ve el dueño en el comprobante
        this.creadaEn = LocalDateTime.now(ZonaHoraria.CHILE);
    }

    protected Cita() {
    }

    public Cita(Usuario usuario, Servicio servicio, Mascota mascota, LocalDate fecha, LocalTime hora) {
        this.usuario = usuario;
        this.servicio = servicio;
        this.mascota = mascota;
        this.fecha = fecha;
        this.hora = hora;
    }

    public void reagendar(LocalDate nuevaFecha, LocalTime nuevaHora) {
        this.fecha = nuevaFecha;
        this.hora = nuevaHora;
        this.estado = EstadoCita.PENDIENTE;
    }

    public String getCodigo() {
        return id == null ? null : String.format("SOL-%04d", id);
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Servicio getServicio() { return servicio; }
    public Mascota getMascota() { return mascota; }
    public LocalDate getFecha() { return fecha; }
    public LocalTime getHora() { return hora; }
    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
}
