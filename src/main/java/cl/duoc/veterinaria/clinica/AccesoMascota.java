package cl.duoc.veterinaria.clinica;

import cl.duoc.veterinaria.common.ApiException;
import cl.duoc.veterinaria.mascota.Mascota;
import cl.duoc.veterinaria.mascota.MascotaRepository;
import cl.duoc.veterinaria.security.UsuarioPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class AccesoMascota {

    private static final String DUENO = "DUENO";

    private final MascotaRepository mascotas;

    public AccesoMascota(MascotaRepository mascotas) {
        this.mascotas = mascotas;
    }

    public Mascota paraVer(Long mascotaId, UsuarioPrincipal quien) {
        Mascota m = mascotas.findById(mascotaId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Mascota no encontrada"));
        if (DUENO.equals(quien.rol()) && !m.getDueno().getId().equals(quien.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta mascota");
        }
        return m;
    }
}
