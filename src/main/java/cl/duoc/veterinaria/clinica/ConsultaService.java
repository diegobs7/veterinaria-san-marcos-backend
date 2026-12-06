package cl.duoc.veterinaria.clinica;

import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaRequest;
import cl.duoc.veterinaria.clinica.ConsultaDtos.ConsultaResponse;
import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.common.ZonaHoraria;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import cl.duoc.veterinaria.usuario.Usuario;
import cl.duoc.veterinaria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaService {

    private final ConsultaRepository consultas;
    private final UsuarioRepository usuarios;
    private final AccesoMascota acceso;

    public ConsultaService(ConsultaRepository consultas, UsuarioRepository usuarios, AccesoMascota acceso) {
        this.consultas = consultas;
        this.usuarios = usuarios;
        this.acceso = acceso;
    }

    @Transactional(readOnly = true)
    public List<ConsultaResponse> listar(Long mascotaId, UsuarioPrincipal quien) {
        acceso.paraVer(mascotaId, quien);
        return consultas.findByMascotaIdOrderByFechaDescIdDesc(mascotaId).stream()
                .map(ConsultaResponse::de)
                .toList();
    }

    @Transactional
    public ConsultaResponse registrar(Long mascotaId, ConsultaRequest r, UsuarioPrincipal quien) {
        Mascota mascota = acceso.paraVer(mascotaId, quien);
        validarFechas(r);
        Usuario autor = usuarios.findById(quien.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Consulta c = new Consulta(mascota, autor, r.fecha(), r.motivo().trim(),
                limpiar(r.diagnostico()), limpiar(r.tratamiento()), limpiar(r.medicamentos()),
                r.proximoControl());
        return ConsultaResponse.de(consultas.save(c));
    }

    @Transactional
    public void eliminar(Long mascotaId, Long consultaId, UsuarioPrincipal quien) {
        acceso.paraVer(mascotaId, quien);
        Consulta c = consultas.findById(consultaId)
                .filter(x -> x.getMascota().getId().equals(mascotaId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Consulta no encontrada"));
        consultas.delete(c);
    }

    private void validarFechas(ConsultaRequest r) {
        LocalDate hoy = LocalDate.now(ZonaHoraria.CHILE);
        if (r.fecha().isAfter(hoy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de la consulta no puede ser futura");
        }
        if (r.proximoControl() != null && !r.proximoControl().isAfter(r.fecha())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "El próximo control debe ser posterior a la fecha de la consulta");
        }
    }

    private String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
