package cl.duoc.veterinaria.contacto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoRequest;
import cl.duoc.veterinaria.contacto.ContactoDtos.ContactoResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ContactoServiceTest {

    @Mock
    private MensajeContactoRepository mensajes;

    private ContactoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ContactoService(mensajes);
    }

    @Test
    void registrarGuardaElMensajeSinEspaciosSobrantes() {
        when(mensajes.save(any(MensajeContacto.class))).thenAnswer(inv -> inv.getArgument(0));

        ContactoResponse respuesta = servicio.registrar(
                new ContactoRequest("  Ana Pérez ", " ana@gmail.com ", "  ¿Atienden conejos?  "));

        assertThat(respuesta.nombre()).isEqualTo("Ana Pérez");
        assertThat(respuesta.correo()).isEqualTo("ana@gmail.com");
        assertThat(respuesta.mensaje()).isEqualTo("¿Atienden conejos?");
    }

    @Test
    void listarEntregaLosMensajesEnElOrdenDelRepositorio() {
        MensajeContacto reciente = new MensajeContacto("Luis Soto", "luis@duocuc.cl", "Hola");
        MensajeContacto antiguo = new MensajeContacto("Ana Pérez", "ana@gmail.com", "Buenas");
        ReflectionTestUtils.setField(reciente, "id", 2L);
        ReflectionTestUtils.setField(antiguo, "id", 1L);
        when(mensajes.findAllByOrderByCreadoEnDescIdDesc()).thenReturn(List.of(reciente, antiguo));

        List<ContactoResponse> lista = servicio.listar();

        assertThat(lista).extracting(ContactoResponse::id).containsExactly(2L, 1L);
        assertThat(lista).extracting(ContactoResponse::nombre).containsExactly("Luis Soto", "Ana Pérez");
    }
}
