package cl.duoc.veterinaria.clinica;

import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.usuario.Usuario;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "consultas")
public class Consulta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne(optional = false)
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(length = 500)
    private String diagnostico;

    @Column(length = 500)
    private String tratamiento;

    @Column(length = 255)
    private String medicamentos;

    private LocalDate proximoControl;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    protected Consulta() {
    }

    public Consulta(Mascota mascota, Usuario registradaPor, LocalDate fecha, String motivo,
            String diagnostico, String tratamiento, String medicamentos, LocalDate proximoControl) {
        this.mascota = mascota;
        this.registradaPor = registradaPor;
        this.fecha = fecha;
        this.motivo = motivo;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
        this.medicamentos = medicamentos;
        this.proximoControl = proximoControl;
    }

    @PrePersist
    void alCrear() {
        this.creadaEn = LocalDateTime.now(ZonaHoraria.CHILE);
    }

    public Long getId() { return id; }
    public Mascota getMascota() { return mascota; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public LocalDate getFecha() { return fecha; }
    public String getMotivo() { return motivo; }
    public String getDiagnostico() { return diagnostico; }
    public String getTratamiento() { return tratamiento; }
    public String getMedicamentos() { return medicamentos; }
    public LocalDate getProximoControl() { return proximoControl; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
}
