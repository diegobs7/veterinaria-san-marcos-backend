package cl.duoc.veterinaria.clinica;

import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaPorVencerResponse;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaRequest;
import cl.duoc.veterinaria.clinica.VacunaDtos.VacunaResponse;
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
public class VacunaService {

    private static final String DUENO = "DUENO";
    static final int DIAS_MAXIMO = 365;

    private final VacunaRepository vacunas;
    private final UsuarioRepository usuarios;
    private final AccesoMascota acceso;

    public VacunaService(VacunaRepository vacunas, UsuarioRepository usuarios, AccesoMascota acceso) {
        this.vacunas = vacunas;
        this.usuarios = usuarios;
        this.acceso = acceso;
    }

    @Transactional(readOnly = true)
    public List<VacunaResponse> listar(Long mascotaId, UsuarioPrincipal quien) {
        acceso.paraVer(mascotaId, quien);
        return vacunas.findByMascotaIdOrderByFechaAplicacionDescIdDesc(mascotaId).stream()
                .map(VacunaResponse::de)
                .toList();
    }

    @Transactional
    public VacunaResponse registrar(Long mascotaId, VacunaRequest r, UsuarioPrincipal quien) {
        Mascota mascota = acceso.paraVer(mascotaId, quien);
        LocalDate hoy = LocalDate.now(ZonaHoraria.CHILE);
        if (r.fechaAplicacion().isAfter(hoy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de aplicación no puede ser futura");
        }
        if (!r.fechaVencimiento().isAfter(r.fechaAplicacion())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La fecha de vencimiento debe ser posterior a la de aplicación");
        }
        Usuario autor = usuarios.findById(quien.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        String observacion = r.observacion() == null || r.observacion().isBlank() ? null : r.observacion().trim();
        Vacuna v = new Vacuna(mascota, autor, r.nombre().trim(), r.fechaAplicacion(),
                r.fechaVencimiento(), observacion);
        return VacunaResponse.de(vacunas.save(v));
    }

    @Transactional
    public void eliminar(Long mascotaId, Long vacunaId, UsuarioPrincipal quien) {
        acceso.paraVer(mascotaId, quien);
        Vacuna v = vacunas.findById(vacunaId)
                .filter(x -> x.getMascota().getId().equals(mascotaId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vacuna no encontrada"));
        vacunas.delete(v);
    }

    @Transactional(readOnly = true)
    public List<VacunaPorVencerResponse> porVencer(int dias, UsuarioPrincipal quien) {
        if (dias < 1 || dias > DIAS_MAXIMO) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "El rango de días debe estar entre 1 y " + DIAS_MAXIMO);
        }
        LocalDate hoy = LocalDate.now(ZonaHoraria.CHILE);
        LocalDate limite = hoy.plusDays(dias);
        List<Vacuna> lista = DUENO.equals(quien.rol())
                ? vacunas.porVencerDeDueno(quien.id(), hoy, limite)
                : vacunas.porVencer(hoy, limite);
        return lista.stream().map(v -> VacunaPorVencerResponse.de(v, hoy)).toList();
    }
}
