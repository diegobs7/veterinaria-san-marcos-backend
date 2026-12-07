package cl.duoc.veterinaria.contacto;

import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoRequest;
import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactoService {

    private final MensajeContactoRepository mensajes;

    public ContactoService(MensajeContactoRepository mensajes) {
        this.mensajes = mensajes;
    }

    @Transactional
    public ContactoResponse registrar(ContactoRequest r) {
        MensajeContacto mensaje = new MensajeContacto(r.nombre().trim(), r.correo().trim(), r.mensaje().trim());
        return ContactoResponse.de(mensajes.save(mensaje));
    }

    @Transactional(readOnly = true)
    public List<ContactoResponse> listar() {
        return mensajes.findAllByOrderByCreadoEnDescIdDesc().stream()
                .map(ContactoResponse::de)
                .toList();
    }
}
