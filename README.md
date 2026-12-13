# Veterinaria San Marcos · Backend

Proyecto semestral DSY1104 · Caso: Veterinaria San Marcos
Integrantes: Diego Bergeret, Andrés Marín, Thomas Araya
Frontend: https://github.com/diegobs7/veterinaria-san-marcos-react
App Android que comparte este backend: https://github.com/diegobs7/PocketTrackKaiju

## Decisiones técnicas
Spring Boot (Java 21) · MySQL 8.4 en Docker · Flyway (migraciones) · Spring Security + JWT (HS256) · Swagger (springdoc) · ejecución en EC2

- Contraseñas guardadas con hash BCrypt, nunca en texto plano. Mínimo 8 caracteres, igual que en la página.
- El rol se asigna en el servidor al registrar (rol inicial de la aplicación); el cliente no puede elegirlo.
- Login con error genérico ("Credenciales incorrectas") para no revelar si el correo existe.
- Desactivar es un borrado lógico (`activo=false`) y se puede revertir con Reactivar; el filtro JWT consulta la base en cada solicitud, por lo que el token de un usuario desactivado deja de funcionar.
- Eliminar borra la cuenta de forma permanente. En la página solo se ofrece para cuentas ya desactivadas (dos pasos para no borrar por error).
- Eliminar es seguro: si el usuario tiene citas o historial clínico (consultas o vacunas de sus mascotas), no se elimina y responde 409 con el consejo de desactivarlo; si no tiene, sus mascotas se borran junto con la cuenta. Nadie puede eliminar su propia cuenta (409).
- Un usuario solo puede ver o modificar su propia cuenta; el administrador puede gestionar todas las de su aplicación.
- CORS: solo los orígenes indicados en `CORS_ORIGENES` pueden llamar a la API desde el navegador.
- Catálogo: consultar categorías y servicios es público (`GET`); crear, modificar y eliminar es solo para el administrador de la **veterinaria** (`Permisos.ADMIN_VETERINARIA`). Un administrador de Kaiju recibe 403.
- Las reglas de negocio se validan en el servidor y responden 409 con un mensaje claro, antes de que la base de datos rechace la operación. Si la base rechaza algo que no se previó, la API responde 409 con el mensaje genérico "El registro ya existe o viola una restricción" y la causa real queda en el log.
- Las citas guardan una mascota real (`mascota_id`), no un texto: el dueño sale del token y solo puede agendar con sus mascotas.
- El personal (recepcionista y administrador) puede registrar la mascota de un cliente con `POST /mascotas/dueno/{duenoId}`; el destino debe ser un usuario con rol `DUENO`. Las mascotas se devuelven con el nombre, el correo y el teléfono de su dueño.
- El esquema de la base lo crea y versiona Flyway (`src/main/resources/db/migration`); Hibernate solo lo valida (`ddl-auto=validate`). Ver "Base de datos y migraciones".
- El historial clínico (consultas y vacunas) lo registra solo el personal; el dueño solo lo lee, y únicamente el de sus mascotas (otro dueño recibe 403).
- Para saber si una fecha y hora ya pasaron se usa la hora de Chile (`ZonaHoraria`), no la del servidor.
- Los reportes son solo para el administrador de la veterinaria: las atenciones se cuentan según la fecha de la cita y los pacientes nuevos según la fecha en que se registró la mascota. El día `hasta` se incluye completo.
- Los ítems críticos miran la agenda de los próximos días: solo las citas `CONFIRMADA` ocupan horario (la disponibilidad es de toda la clínica), y se avisa cuando queda poco.
- Los mensajes de Contacto y las evaluaciones de la atención se guardan en la base (`mensajes_contacto` y `evaluaciones`). Cualquiera puede enviarlos sin iniciar sesión; solo el administrador de la veterinaria los lista.

## Un backend para dos aplicaciones
El mismo backend guarda los usuarios de la página de la veterinaria y de la app PocketTrack Kaiju. Cada usuario pertenece a una `aplicacion`, que se envía en el login y en el registro.

| Aplicación | Rol inicial al registrarse | Roles permitidos |
|---|---|---|
| `VETERINARIA` | `DUENO` | `ADMINISTRADOR`, `RECEPCIONISTA`, `DUENO` |
| `KAIJU` | `VENDEDOR` | `ADMINISTRADOR`, `VENDEDOR`, `ENCARGADO_INVENTARIO` |

- El correo y el RUT son únicos **por aplicación**: la misma persona puede tener una cuenta en cada app.
- Un administrador solo ve y gestiona los usuarios de su propia aplicación.
- Al arrancar se crea un administrador en cada aplicación con `ADMIN_EMAIL` y `ADMIN_PASSWORD`.

## Diagramas

### Modelo entidad-relación (MySQL)

```mermaid
erDiagram
    ROLES ||--o{ USUARIOS : "tiene"
    CATEGORIAS ||--o{ SERVICIOS : "agrupa"
    SERVICIOS ||--o{ SERVICIO_INCLUYE : "incluye"
    USUARIOS ||--o{ MASCOTAS : "registra"
    USUARIOS ||--o{ CITAS : "agenda"
    SERVICIOS ||--o{ CITAS : "se solicita en"
    MASCOTAS ||--o{ CITAS : "se atiende en"
    MASCOTAS ||--o{ CONSULTAS : "tiene"
    MASCOTAS ||--o{ VACUNAS : "recibe"
    USUARIOS ||--o{ CONSULTAS : "registra (personal)"
    USUARIOS ||--o{ VACUNAS : "registra (personal)"

    ROLES {
        bigint id PK
        varchar nombre UK
    }
    USUARIOS {
        bigint id PK
        varchar nombre
        varchar apellidos
        varchar email "único junto con aplicacion"
        varchar password_hash "BCrypt"
        bigint rol_id FK
        varchar aplicacion "VETERINARIA o KAIJU"
        boolean activo
        datetime creado_en
        varchar rut
        varchar telefono
        date fecha_nacimiento
        varchar region
        varchar direccion
    }
    CATEGORIAS {
        bigint id PK
        varchar nombre UK
        varchar slug UK
        varchar icono
        varchar descripcion
    }
    SERVICIOS {
        bigint id PK
        varchar codigo UK "lo genera el servidor"
        varchar titulo
        bigint categoria_id FK
        varchar especie
        varchar duracion
        int precio
        int descuento
        varchar observaciones
        varchar descripcion
    }
    SERVICIO_INCLUYE {
        bigint servicio_id FK
        varchar item
    }
    MASCOTAS {
        bigint id PK
        bigint usuario_id FK "dueño"
        varchar nombre
        varchar especie
        varchar raza
        varchar sexo
        date fecha_nacimiento
        boolean esterilizada
        varchar comentario
        datetime creada_en
    }
    CITAS {
        bigint id PK
        bigint usuario_id FK "dueño que agenda"
        bigint servicio_id FK
        bigint mascota_id FK
        date fecha
        time hora
        varchar estado "PENDIENTE, CONFIRMADA, CANCELADA o COMPLETADA"
        datetime creada_en
    }
    CONSULTAS {
        bigint id PK
        bigint mascota_id FK
        bigint registrada_por_id FK "personal que la registró"
        date fecha
        varchar motivo
        varchar diagnostico
        varchar tratamiento
        varchar medicamentos
        date proximo_control
        datetime creada_en
    }
    VACUNAS {
        bigint id PK
        bigint mascota_id FK
        bigint registrada_por_id FK "personal que la registró"
        varchar nombre
        date fecha_aplicacion
        date fecha_vencimiento
        varchar observacion
        datetime creada_en
    }
```

El correo es único por aplicación (`uk_usuarios_email_aplicacion`) y el RUT se valida como único por aplicación en `UsuarioService`. Una categoría con servicios no se puede eliminar (409), ni un servicio que tiene citas.

### Secuencia: inicio de sesión y llamada protegida

```mermaid
sequenceDiagram
    actor U as Usuario
    participant R as React (Axios)
    participant F as JwtAuthFilter
    participant C as Controller
    participant S as Service
    participant DB as MySQL

    U->>R: Ingresa correo y contraseña
    R->>C: POST /api/v1/auth/login
    C->>S: AuthService.login
    S->>DB: Busca el usuario por correo y aplicación
    DB-->>S: Usuario con password_hash y rol
    S->>S: Compara con BCrypt y verifica que esté activo
    alt Credenciales incorrectas
        S-->>R: 401 "Credenciales incorrectas"
    else Credenciales correctas
        S->>S: JwtService genera el JWT con rol, aplicación y vigencia
        S-->>R: 200 accessToken
        R->>R: Guarda la sesión en sessionStorage
    end

    U->>R: Abre una pantalla protegida
    R->>F: GET /api/v1/usuarios con Authorization Bearer
    F->>F: Valida firma, emisor, audiencia y vencimiento
    F->>DB: Consulta que el usuario siga activo
    alt Token ausente, alterado, vencido o usuario inactivo
        F-->>R: 401
    else Token válido
        F->>C: Pasa la solicitud con el rol del usuario
        C->>C: PreAuthorize revisa el rol
        alt Rol insuficiente
            C-->>R: 403
        else Rol permitido
            C->>S: Ejecuta la operación
            S->>DB: Consulta o modifica datos
            DB-->>S: Resultado
            S-->>R: 200 con los datos
        end
    end
```

## Estado del avance
| Operación | Estado | Diseñado | Implementado | Probado |
|---|---|---|---|---|
| Tabla de usuarios (MySQL, hash BCrypt, persistente) | Listo | Sí | Sí | Sí |
| Inicio de sesión (JWT) | Listo | Sí | Sí | Sí |
| Registro (con RUT, teléfono y dirección) | Listo | Sí | Sí | Sí |
| Crear usuario con rol (administrador) | Listo | Sí | Sí | Sí |
| Modificar usuario | Listo | Sí | Sí | Sí |
| Listar usuarios | Listo | Sí | Sí | Sí |
| Cambiar rol | Listo | Sí | Sí | Sí |
| Desactivar usuario | Listo | Sí | Sí | Sí |
| Reactivar usuario | Listo | Sí | Sí | Sí |
| Eliminar usuario (permanente) | Listo | Sí | Sí | Sí |
| Usuarios separados por aplicación (VETERINARIA / KAIJU) | Listo | Sí | Sí | Sí |
| CORS para el frontend React | Listo | Sí | Sí | Sí |
| CRUD de categorías (con Swagger) | Listo | Sí | Sí | Sí |
| CRUD de servicios (con Swagger y filtro por categoría) | Listo | Sí | Sí | Sí |
| Carga inicial del catálogo (6 categorías, 31 servicios y ofertas) | Listo | Sí | Sí | Sí |
| Catálogo conectado al frontend React | Listo | Sí | Sí | Sí |
| Citas: agendar, listar, ver, cambiar estado y eliminar (con Swagger) | Listo | Sí | Sí | Sí |
| Reglas de citas con 409 (horario ocupado, misma mascota, cita cancelada) | Listo | Sí | Sí | Sí |
| Servicio con citas no se puede eliminar (409) | Listo | Sí | Sí | Sí |
| Citas conectadas al frontend React | Listo | Sí | Sí | Sí |
| Citas: disponibilidad por fecha, reagendar y comprobante | Listo | Sí | Sí | Sí |
| Mascotas: registrar, listar, ver, modificar y eliminar (con Swagger) | Listo | Sí | Sí | Sí |
| Mascotas conectadas al frontend React | Listo | Sí | Sí | Sí |
| Mascotas: el personal registra la mascota de un dueño (`POST /mascotas/dueno/{duenoId}`) | Listo | Sí | Sí | Sí |
| Mascotas: la respuesta incluye nombre, correo y teléfono del dueño | Listo | Sí | Sí | Sí |
| Eliminar usuario seguro: conserva las cuentas con citas o historial y borra las mascotas de las que no lo tienen | Listo | Sí | Sí | Sí |
| Historial clínico: consultas y vacunas por mascota (con Swagger) | Listo | Sí | Sí | Sí |
| Aviso de vacunas por vencer (`GET /mascotas/vacunas-por-vencer?dias=30`) | Listo | Sí | Sí | Sí |
| Historial clínico y aviso de vacunas conectados al frontend React | Listo | Sí | Sí | Sí |
| Esquema versionado con Flyway (V1 y V2) y `ddl-auto=validate` | Listo | Sí | Sí | Sí |
| Reportes del administrador: atenciones y pacientes nuevos por período | Listo | Sí | Sí | Sí |
| Ítems críticos de la agenda (`/reportes/criticos`) | Listo | Sí | Sí | Sí |
| Mensajes de contacto y evaluaciones en la base (tablas de la migración V2) | Listo | Sí | Sí | Sí |
| Pantalla de Mensajes del administrador en el frontend React | Listo | Sí | Sí | Sí |
| Reportes conectados al frontend React | Listo | Sí | Sí | Sí |
| Backend como servicio de la EC2, con IP elástica | Listo | Sí | Sí | Sí |
| Pruebas unitarias automáticas (JUnit y Mockito) | Listo | Sí | Sí | Sí |
| Cobertura de las pruebas medida con JaCoCo (54,5 % de instrucciones) | Listo | Sí | Sí | Sí |

## Rutas

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/v1/auth/register` | Público |
| POST | `/api/v1/auth/login` | Público |
| GET | `/api/v1/auth/me` | Autenticado |
| GET | `/api/v1/usuarios` | Solo ADMINISTRADOR (usuarios de su aplicación) |
| POST | `/api/v1/usuarios` | Solo ADMINISTRADOR (crea con rol) |
| GET | `/api/v1/usuarios/{id}` | Propietario o ADMINISTRADOR |
| PUT | `/api/v1/usuarios/{id}` | Propietario o ADMINISTRADOR |
| PATCH | `/api/v1/usuarios/{id}/rol` | Solo ADMINISTRADOR |
| DELETE | `/api/v1/usuarios/{id}` | Solo ADMINISTRADOR (desactiva) |
| PATCH | `/api/v1/usuarios/{id}/activar` | Solo ADMINISTRADOR (reactiva) |
| DELETE | `/api/v1/usuarios/{id}/eliminar` | Solo ADMINISTRADOR (elimina; 409 si tiene citas o historial clínico o si es su propia cuenta) |
| GET | `/api/v1/categorias` | Público |
| GET | `/api/v1/categorias/{id}` | Público |
| GET | `/api/v1/categorias/slug/{slug}` | Público |
| POST | `/api/v1/categorias` | Solo ADMINISTRADOR de VETERINARIA |
| PUT | `/api/v1/categorias/{id}` | Solo ADMINISTRADOR de VETERINARIA |
| DELETE | `/api/v1/categorias/{id}` | Solo ADMINISTRADOR de VETERINARIA |
| GET | `/api/v1/servicios` (opcional `?categoria=slug`) | Público |
| GET | `/api/v1/servicios/{id}` | Público |
| POST | `/api/v1/servicios` | Solo ADMINISTRADOR de VETERINARIA |
| PUT | `/api/v1/servicios/{id}` | Solo ADMINISTRADOR de VETERINARIA |
| DELETE | `/api/v1/servicios/{id}` | Solo ADMINISTRADOR de VETERINARIA |
| GET | `/api/v1/mascotas` | Dueño (solo las suyas), Recepcionista y Administrador (todas) |
| GET | `/api/v1/mascotas/{id}` | Dueño de la mascota, Recepcionista o Administrador |
| POST | `/api/v1/mascotas` | Solo dueño |
| POST | `/api/v1/mascotas/dueno/{duenoId}` | Solo Recepcionista o Administrador de VETERINARIA |
| PUT | `/api/v1/mascotas/{id}` | Solo su dueño |
| DELETE | `/api/v1/mascotas/{id}` | Solo su dueño |
| GET | `/api/v1/mascotas/{id}/consultas` | Dueño de la mascota, Recepcionista o Administrador |
| POST | `/api/v1/mascotas/{id}/consultas` | Solo Recepcionista o Administrador de VETERINARIA |
| DELETE | `/api/v1/mascotas/{id}/consultas/{consultaId}` | Solo Recepcionista o Administrador de VETERINARIA |
| GET | `/api/v1/mascotas/{id}/vacunas` | Dueño de la mascota, Recepcionista o Administrador |
| POST | `/api/v1/mascotas/{id}/vacunas` | Solo Recepcionista o Administrador de VETERINARIA |
| DELETE | `/api/v1/mascotas/{id}/vacunas/{vacunaId}` | Solo Recepcionista o Administrador de VETERINARIA |
| GET | `/api/v1/mascotas/vacunas-por-vencer?dias=30` | Dueño (solo las suyas), Recepcionista y Administrador (todas) |
| GET | `/api/v1/reportes/atenciones?desde=&hasta=` | Solo ADMINISTRADOR de VETERINARIA |
| GET | `/api/v1/reportes/pacientes-nuevos?desde=&hasta=` | Solo ADMINISTRADOR de VETERINARIA |
| GET | `/api/v1/reportes/criticos` | Solo ADMINISTRADOR de VETERINARIA |
| POST | `/api/v1/contacto` | Público (no necesita token) |
| GET | `/api/v1/contacto` | Solo ADMINISTRADOR de VETERINARIA |
| POST | `/api/v1/evaluaciones` | Público (no necesita token) |
| GET | `/api/v1/evaluaciones` | Solo ADMINISTRADOR de VETERINARIA |

Las rutas de citas están en la sección **Citas**.

Documentación interactiva (Swagger UI): `http://34.193.175.11:8080/swagger-ui/index.html`. Usar **Authorize** y pegar solo el token (`accessToken` de la respuesta del login). Las rutas con candado son las que piden token; cada una documenta sus respuestas (200/201/204, 400, 401, 403, 404 y 409).

## Catálogo: categorías y servicios
Código en los paquetes `categoria` y `servicio`. Cada servicio pertenece a una categoría (`categoria_id`).

| Dato | Regla |
|---|---|
| Nombre de categoría | Único. Se compara por su **slug** (`Cirugía` y `cirugia` son el mismo): 409 "Ya existe una categoría con ese nombre" |
| Slug de categoría | Lo genera el servidor a partir del nombre (`Slugs.de`): sin tildes, en minúsculas y con guiones |
| Eliminar categoría | No se permite si tiene servicios: 409 "No se puede eliminar una categoría que tiene servicios" |
| Nombre de servicio | Único dentro de su categoría (sin distinguir mayúsculas): 409 "Ya existe un servicio con ese nombre en la categoría" |
| Código de servicio | Lo genera el servidor (`GeneradorCodigoServicio`): prefijo de la categoría + número correlativo (VA001, VA002…). No cambia al modificar el servicio |
| Descuento | Porcentaje entre 0 y 100. `0` o vacío se guarda como `null` (el servicio no está en oferta) |
| Lo que incluye | Lista de hasta 10 textos, guardada en la tabla `servicio_incluye` |

**Carga inicial.** Al arrancar, si las tablas están vacías:
- `CategoriasIniciales` crea las 6 categorías (Consultas, Vacunación, Cirugía, Desparasitación, Exámenes y Otros).
- `ServiciosIniciales` crea los 31 servicios desde `src/main/resources/data/servicios.json`, con sus códigos originales, y les asigna el descuento de `data/ofertas.json`.

Si ya hay datos, no se modifica nada, así se conservan los cambios del administrador.

## Citas (flujo principal)

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/api/v1/citas` | Dueño (solo las suyas), Recepcionista y Administrador (todas) de la VETERINARIA. El administrador puede filtrar con `?usuarioId=` |
| GET | `/api/v1/citas/disponibilidad?fecha=AAAA-MM-DD` | Usuarios de la VETERINARIA |
| GET | `/api/v1/citas/{id}` | Dueño de la cita, Recepcionista o Administrador |
| GET | `/api/v1/citas/{id}/comprobante` | Dueño de la cita, Recepcionista o Administrador |
| POST | `/api/v1/citas` | Solo dueño (queda `PENDIENTE`); se envía `servicioId`, `mascotaId`, `fecha` y `hora` |
| PATCH | `/api/v1/citas/{id}/estado` | Dueño (solo cancelar las suyas), Recepcionista y Administrador |
| PATCH | `/api/v1/citas/{id}/reagendar` | Solo personal (Recepcionista o Administrador); la cita vuelve a `PENDIENTE` |
| DELETE | `/api/v1/citas/{id}` | Solo Administrador |

Reglas de negocio:
- La hora debe ser uno de los bloques de atención (`AGENDA_BLOQUES`) y la fecha y hora no pueden haber pasado, en hora de Chile: **400**.
- La mascota debe existir (**404**) y ser del dueño que agenda (**403**).
- Una mascota no puede tener dos citas el mismo día a la misma hora (si no está cancelada): **409**.
- Estados válidos: `PENDIENTE` a `CONFIRMADA` o `CANCELADA`, y `CONFIRMADA` a `COMPLETADA` o `CANCELADA`. Una cita cancelada o completada no se puede modificar ni reagendar: **409**.
- No se confirma una cita (ni se reagenda) a un horario que ya tiene otra cita confirmada: **409**.
- Un dueño no puede ver ni cambiar la cita de otra persona: **403**. El dueño solo puede cancelar; confirmar, completar y reagendar es del personal.
- La disponibilidad de una fecha entrega los bloques configurados, los ocupados (citas confirmadas) y los disponibles; en el día de hoy no incluye las horas que ya pasaron.
- El comprobante incluye código, dueño y su correo, mascota y especie, servicio, precio, descuento, fecha, hora y estado.

## Mascotas

Código en el paquete `mascota`. Cada mascota pertenece a un dueño (`usuario_id`).

| Dato | Regla |
|---|---|
| Dueño | Sale del token; el cliente no lo envía (cuando registra el personal, se indica en la ruta) |
| Quién ve | El dueño solo las suyas; el personal, todas |
| Quién registra | El dueño (`POST /mascotas`) o el personal a nombre de un cliente (`POST /mascotas/dueno/{duenoId}`: **404** si el usuario no existe o no es dueño, **403** si el rol no es personal) |
| Quién modifica y elimina | Solo el dueño, y solo sus propias mascotas (otro dueño recibe 403) |
| Nombre | Único entre las mascotas del mismo dueño: **409** "Ya registraste una mascota con ese nombre" (si la registra el personal: "Este dueño ya tiene una mascota con ese nombre") |
| Sexo | `Macho` o `Hembra` (opcional) |
| Fecha de nacimiento | Opcional, anterior a hoy |
| Fecha de registro | La guarda el servidor (`creada_en`); la usa el reporte de pacientes nuevos |
| Respuesta | `id`, `duenoId`, `nombre`, `especie`, `raza`, `sexo`, `fechaNacimiento`, `esterilizada`, `comentario`, y los datos del dueño `duenoNombre` (nombre y apellidos), `duenoCorreo` y `duenoTelefono` |

## Historial clínico: consultas y vacunas

Código en el paquete `clinica`. Cada consulta y cada vacuna pertenece a una mascota y guarda quién del personal la registró.

| Dato | Regla |
|---|---|
| Quién registra y elimina | Solo Recepcionista o Administrador de la veterinaria (`Permisos.PERSONAL_VETERINARIA`). Un dueño recibe **403** |
| Quién ve | El dueño solo el historial de sus mascotas (otro dueño recibe **403**); el personal, el de todas. Mascota inexistente: **404** |
| Consulta | `fecha` (no futura) y `motivo` obligatorios; `diagnostico`, `tratamiento`, `medicamentos` y `proximoControl` opcionales. El próximo control debe ser posterior a la fecha de la consulta |
| Vacuna | `nombre`, `fechaAplicacion` (no futura) y `fechaVencimiento` obligatorios, con el vencimiento posterior a la aplicación; `observacion` opcional |
| Orden | Del registro más reciente al más antiguo |
| Fechas inválidas | **400** con el mensaje de la regla que falla |

### Aviso de vacunas por vencer

`GET /api/v1/mascotas/vacunas-por-vencer?dias=30`

- Entrega las vacunas cuyo vencimiento cae entre hoy y hoy + `dias` (por defecto 30; admite de 1 a 365, fuera de ese rango responde **400**). La fecha de hoy es la de Chile.
- Se omiten las vacunas que ya tienen una dosis posterior de la misma vacuna para la misma mascota, porque ya fueron renovadas.
- El dueño recibe solo las de sus mascotas; el personal recibe las de todas, con el nombre de la mascota y del dueño.
- Cada elemento trae `diasRestantes` (0 si vence hoy), ordenados del vencimiento más próximo al más lejano.

Ejemplo de respuesta:

```json
[
  {
    "id": 9,
    "mascotaId": 7,
    "mascotaNombre": "Rocky",
    "duenoId": 3,
    "duenoNombre": "Ana",
    "nombre": "Antirrábica",
    "fechaVencimiento": "2026-12-20",
    "diasRestantes": 14
  }
]
```

La ruta `/vacunas-por-vencer` es literal, así que tiene prioridad sobre `GET /api/v1/mascotas/{id}`.

## Reportes (administrador)

Código en el paquete `reporte`. Solo el administrador de la veterinaria; las fechas van como `AAAA-MM-DD` y las dos son obligatorias.

| Reporte | Ruta | Qué entrega |
|---|---|---|
| Atenciones | `GET /api/v1/reportes/atenciones?desde=2026-12-01&hasta=2026-12-31` | `total` de citas del período, y su desglose `porEstado` y `porServicio` (del más pedido al menos pedido) |
| Pacientes nuevos | `GET /api/v1/reportes/pacientes-nuevos?desde=2026-12-01&hasta=2026-12-31` | `total` de mascotas registradas en el período, y su desglose `porEspecie` |

Reglas:
- Las atenciones se cuentan según la **fecha de la cita**; los pacientes nuevos, según la **fecha de registro de la mascota**.
- Ambos extremos se incluyen: el día `hasta` se cuenta completo.
- `desde` posterior a `hasta`, una fecha que falta o con formato inválido: **400**. Sin token: **401**. Con un rol que no es administrador de la veterinaria: **403**.
- Los estados sin citas aparecen con total 0 en `porEstado`.

### Ítems críticos

`GET /api/v1/reportes/criticos` no recibe parámetros. Revisa la agenda desde hoy y los próximos días (por defecto 7 días contando hoy) y entrega:

| Campo | Qué es |
|---|---|
| `desde`, `hasta` | Los días revisados |
| `bloquesTotales`, `bloquesOcupados`, `bloquesLibres` | Horarios de atención en esos días, los ocupados por una cita confirmada y los que quedan libres |
| `umbralLibresPct` | Porcentaje de horarios libres bajo el cual se avisa |
| `disponibilidadReducida` | `true` cuando los libres son iguales o menos que ese porcentaje de los totales |
| `porDia` | Lista de `fecha` y `libres` de cada día |
| `servicios` | Servicios con más citas activas en esos días: `servicioId`, `servicio` y `citasActivas`, del más pedido al menos pedido |

Reglas:
- Los horarios salen de `AGENDA_BLOQUES`. Solo una cita `CONFIRMADA` ocupa su hora, igual que al confirmar (la disponibilidad es de toda la clínica).
- Hoy solo cuentan los horarios que todavía no pasaron, en hora de Chile.
- Las citas activas de `servicios` son las `PENDIENTE` y `CONFIRMADA`.
- Si no queda ningún horario por delante, `disponibilidadReducida` es `false`.
- Se configura en el `.env` con `CRITICOS_VENTANA_DIAS` y `CRITICOS_UMBRAL_LIBRES_PCT` (ver "Variables del `.env`").
- Sin token: **401**. Con un rol que no es administrador de la veterinaria: **403**.

## Contacto y evaluaciones
El formulario de Contacto y el de evaluación de la atención guardan en la base, no en el navegador. Quien los envía no necesita iniciar sesión; solo el administrador de la veterinaria puede listarlos.

| Método | Ruta | Cuerpo | Quién |
|---|---|---|---|
| POST | `/api/v1/contacto` | `nombre`, `correo`, `mensaje` | Público |
| GET | `/api/v1/contacto` | - | Solo ADMINISTRADOR de VETERINARIA |
| POST | `/api/v1/evaluaciones` | `calificacion` (1 a 5), `comentario` y `correo` opcionales | Público |
| GET | `/api/v1/evaluaciones` | - | Solo ADMINISTRADOR de VETERINARIA |

Reglas:
- Contacto: `nombre` de 3 a 100 caracteres, `correo` con formato válido (máximo 100) y `mensaje` de hasta 500. Los tres son obligatorios.
- Evaluación: `calificacion` entre 1 y 5 es obligatoria; `comentario` (hasta 500) y `correo` (válido, máximo 100) son opcionales y, si vienen vacíos, se guardan como nulos.
- La fecha de envío la pone el servidor en hora de Chile. Los listados salen del más reciente al más antiguo.
- Datos inválidos: **400** con el detalle de cada campo. Listar sin token: **401**. Listar con un rol que no es administrador de la veterinaria: **403**.
- Las tablas `mensajes_contacto` y `evaluaciones` las crea la migración `V2__contacto_y_evaluaciones.sql`.

## Pruebas unitarias automáticas
Están en `src/test/java` y usan JUnit 5 y Mockito (los repositorios se simulan, así que no necesitan MySQL encendido). Hay 95 pruebas unitarias, y el nombre de cada método describe la regla que comprueba.

| Clase | Pruebas | Qué comprueba |
|---|---|---|
| `CitaServiceTest` | 28 | Agendar con la mascota del dueño (404, 403 y 400 por bloque o fecha inválida), la misma mascota no repite horario, estados válidos y cita cancelada o completada, confirmar en horario ocupado (409), reagendar, comprobante con y sin descuento, disponibilidad por fecha, permisos del dueño y filtro por usuario |
| `ConsultaServiceTest` | 8 | Registrar una consulta limpiando los campos, fecha futura y próximo control anterior (400), mascota inexistente (404), el dueño ve el historial de su mascota y no el de otro (403), eliminar solo una consulta de esa mascota |
| `VacunaServiceTest` | 8 | Registrar una vacuna, vencimiento no posterior y aplicación futura (400), otro dueño no ve las vacunas (403), eliminar solo una vacuna de esa mascota, aviso de vencimientos para el personal (todas) y para el dueño (solo las suyas), `dias` fuera de rango (400) |
| `MascotaServiceTest` | 16 | Registrar con el dueño del token, nombre repetido al crear y al modificar (409), mascota inexistente (404), el dueño no ve ni elimina la mascota de otro (403), listado del dueño y del personal con los datos de contacto del dueño, modificar y eliminar; el personal registra la mascota de un dueño, dueño inexistente o usuario que no es dueño (404) y nombre repetido para ese dueño (409) |
| `ReporteServiceTest` | 4 | Atenciones: estados sin citas en cero, período sin citas, un solo día y `desde` posterior a `hasta` (400, sin consultar la base) |
| `ReportePacientesServiceTest` | 4 | Pacientes nuevos: total y desglose por especie, período sin mascotas, el día `hasta` completo y `desde` posterior a `hasta` (400) |
| `ReporteCriticosServiceTest` | 8 | Ítems críticos: sin citas todos los horarios libres, una cita confirmada ocupa su horario, hoy no cuenta los horarios que ya pasaron, justo en el umbral queda reducida y con un horario ocupado menos no, servicios en el orden del repositorio, ventana configurable y sin horarios por delante no hay aviso |
| `ContactoServiceTest` | 2 | Registrar un mensaje quitando los espacios sobrantes y listar los mensajes |
| `EvaluacionServiceTest` | 3 | Registrar una evaluación, comentario y correo vacíos quedan nulos, listar las evaluaciones |
| `UsuarioServiceTest` | 9 | Editar el perfil propio sin cambiar el rol, dueño y recepcionista no editan a otros, el administrador sí, nadie cambia su propio rol, no se asigna un rol de otra aplicación; eliminar un usuario sin historial borra también sus mascotas, con historial responde 409 y nadie elimina su propia cuenta |
| `HistorialDeUsuarioTest` | 4 | Un usuario sin citas ni fichas no tiene historial; una cita, una vacuna de su mascota o una consulta registrada por el personal cuentan como historial |
| `ServicioServiceTest` | 1 | No se elimina un servicio que tiene citas (409) |

Además, `VeterinariaBackendApplicationTests` comprueba que el contexto de Spring arranca (necesita MySQL encendido y el `.env`; por eso el comando de abajo solo ejecuta las clases `*ServiceTest` y `HistorialDeUsuarioTest`, que suman las 95 pruebas).

Para ejecutarlas:

```bash
./mvnw test -Dtest='*ServiceTest,HistorialDeUsuarioTest'
```

### Cobertura de las pruebas (JaCoCo)

El `pom.xml` incluye `jacoco-maven-plugin`, que mide qué código ejecutan las pruebas. El reporte se genera solo al correr el mismo comando de arriba.

El reporte queda en `target/site/jacoco/` (`index.html` para verlo en el navegador y `jacoco.csv` con los números). La carpeta `target/` no se sube al repositorio.

Resultado con las 95 pruebas unitarias (13-dic-2026):

| Medida | Cubierto | Total | Cobertura |
|---|---|---|---|
| Instrucciones | 3.317 | 6.086 | 54,5 % |
| Ramas | 143 | 271 | 52,8 % |
| Líneas | 657 | 1.201 | 54,7 % |
| Métodos | 226 | 454 | 49,8 % |

La lógica de negocio está bien cubierta: los servicios de reportes, contacto, evaluaciones, consultas, mascotas, citas y vacunas están entre 83 % y 100 %. El total baja porque los controladores, la seguridad (JWT), la configuración inicial, `AuthService` y `CategoriaService` no tienen pruebas unitarias (0 %). Esas capas se verifican con las pruebas manuales de la API que se documentan más abajo. `ServicioService` (14 %) y `UsuarioService` (49 %) tienen cobertura parcial.

## Base de datos y migraciones (Flyway)

El esquema ya no lo crea Hibernate: lo versiona Flyway con archivos SQL en `src/main/resources/db/migration`. Al arrancar, Flyway aplica las migraciones que falten y después Hibernate solo comprueba que las entidades coincidan con las tablas (`spring.jpa.hibernate.ddl-auto=validate`).

| Situación | Qué pasa al arrancar |
|---|---|
| Base vacía | Flyway aplica `V1__esquema_inicial.sql` y `V2__contacto_y_evaluaciones.sql` y crea las 11 tablas. Después se cargan el administrador y el catálogo (ver "Carga inicial") |
| Base que ya existía, creada antes con `ddl-auto=update` | Flyway la toma como la versión 1 (`baseline-on-migrate`) y aplica solo las migraciones siguientes (`V2`) |
| Una entidad cambió y no hay migración | El arranque falla con un error de `Schema-validation` que indica la tabla o la columna |

Ojo: al tomar una base existente como versión 1, Flyway **no ejecuta** `V1`. Si `V1` trae tablas que esa base no tiene (en la EC2 faltaban `consultas` y `vacunas`), hay que crearlas a mano con su `CREATE TABLE` antes de arrancar; si no, el arranque falla en la validación.

Para cambiar el esquema (agregar una columna o una tabla):
1. Cambiar la entidad en Java.
2. Crear un archivo nuevo `V2__descripcion_del_cambio.sql` (`V3`, `V4`, etc. después) con el `ALTER TABLE` o el `CREATE TABLE`. Un archivo ya aplicado no se edita.
3. Arrancar: Flyway lo aplica y registra en `flyway_schema_history`.

`V1__esquema_inicial.sql` se generó desde una base limpia creada por Hibernate con `scripts/generar-esquema-v1.sh`. Las tablas actuales son `usuarios`, `roles`, `categorias`, `servicios`, `servicio_incluye`, `mascotas`, `citas`, `consultas` y `vacunas`. La migración `V2` agrega `mensajes_contacto` y `evaluaciones`.

Para ver qué migraciones tiene aplicadas una base:

```bash
docker exec -e MYSQL_PWD="$DB_ROOT_PASSWORD" vet-mysql mysql -uroot veterinaria \
  -e "SELECT version, description, success FROM flyway_schema_history;"
```

## Variables del `.env`
El archivo `.env` no se sube a GitHub. Se crea a partir de `.env.example`.

| Variable | Para qué sirve |
|---|---|
| `DB_HOST`, `DB_PORT` | Dónde está MySQL (por defecto `localhost` y `3306`) |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_ROOT_PASSWORD` | Base de datos MySQL del contenedor `vet-mysql` |
| `JWT_SECRET` | Clave para firmar los tokens. Generarla con `openssl rand -base64 48` |
| `JWT_EXPIRATION_MINUTES` | Duración del token (por defecto 60) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Administrador que se crea al arrancar en cada aplicación |
| `CORS_ORIGENES` | Dirección de la página de React, por ejemplo `http://localhost:5173`. Varias se separan con coma |
| `AGENDA_BLOQUES` | Opcional. Horas en que se puede agendar, separadas por coma. Por defecto de 09:00 a 12:00 y de 14:00 a 17:30, cada media hora |
| `CRITICOS_VENTANA_DIAS` | Opcional. Cuántos días, contando hoy, revisa el reporte de ítems críticos. Por defecto 7 |
| `CRITICOS_UMBRAL_LIBRES_PCT` | Opcional. Porcentaje de horarios libres o menos que marca la disponibilidad como reducida. Por defecto 30 |

## Cómo ejecutar
1. `cp .env.example .env` y completar los valores
2. `docker compose up -d`
3. `./mvnw spring-boot:run` (desde la carpeta del proyecto, porque ahí se lee el `.env`)

Notas:
- La primera vez que arranca con la base vacía se cargan el administrador de cada aplicación y el catálogo (ver "Carga inicial").
- `DB_PASSWORD` y `DB_ROOT_PASSWORD` solo se aplican la primera vez que se crea el contenedor. Para cambiarlas en una base de prueba: `docker compose down -v` (borra los datos).
- `ADMIN_PASSWORD` solo se usa cuando se crea el administrador; cambiarla después no modifica al administrador ya creado.
- Si la base viene de una versión anterior (correo único sin aplicación), hay que borrar una vez el índice único antiguo de `email`, porque `ddl-auto=update` no lo elimina:
  ```bash
  docker exec -it vet-mysql mysql -u root -p veterinaria -e "SHOW INDEX FROM usuarios WHERE Column_name='email';"
  docker exec -it vet-mysql mysql -u root -p veterinaria -e "ALTER TABLE usuarios DROP INDEX NOMBRE_DEL_INDICE_ANTIGUO;"
  ```
  Se conserva `uk_usuarios_email_aplicacion`.

## Despliegue en la EC2 (servicio)

El backend corre en una instancia EC2 como servicio de systemd, así que se levanta solo cuando la instancia se enciende o se reinicia. Docker arranca con el sistema y el contenedor `vet-mysql` tiene `restart: unless-stopped`.

- Dirección: `http://34.193.175.11:8080` (IP elástica: no cambia al reiniciar la instancia).
- Documentación: `http://34.193.175.11:8080/swagger-ui/index.html`.
- Esta instancia solo ejecuta el backend y MySQL; el frontend corre en otra instancia EC2.
- Para la demostración de los ítems críticos, el servicio define `CRITICOS_UMBRAL_LIBRES_PCT=90` y `CRITICOS_VENTANA_DIAS=4` (archivo adicional de systemd `criticos.conf`); sin ellos se usan los valores por defecto (30 % y 7 días).
- El puerto `8080` está abierto en el grupo de seguridad de la instancia.

Cómo se dejó configurado:

1. Empaquetar el proyecto (genera `target/veterinaria-backend-0.0.1-SNAPSHOT.jar`):
   ```bash
   ./mvnw -DskipTests package
   ```
2. Crear `/etc/systemd/system/veterinaria-backend.service`:
   ```ini
   [Unit]
   Description=Backend Veterinaria San Marcos
   After=network.target docker.service
   Wants=docker.service

   [Service]
   User=ubuntu
   WorkingDirectory=/home/ubuntu/veterinaria-san-marcos-backend
   EnvironmentFile=/home/ubuntu/veterinaria-san-marcos-backend/.env
   ExecStart=/usr/bin/java -jar /home/ubuntu/veterinaria-san-marcos-backend/target/veterinaria-backend-0.0.1-SNAPSHOT.jar
   Restart=on-failure
   RestartSec=15

   [Install]
   WantedBy=multi-user.target
   ```
3. Activarlo:
   ```bash
   sudo systemctl daemon-reload
   sudo systemctl enable --now veterinaria-backend
   ```

Comandos útiles:

| Para | Comando |
|---|---|
| Ver si está activo | `systemctl is-active veterinaria-backend` |
| Ver el log | `sudo journalctl -u veterinaria-backend -n 50 --no-pager` |
| Actualizar el código | `git pull`, luego `sudo systemctl stop veterinaria-backend && ./mvnw -q -DskipTests clean package && sudo systemctl start veterinaria-backend` (no se empaqueta con el servicio encendido, porque el `.jar` cambia mientras corre) |

Notas:
- `EnvironmentFile` lee el `.env` con el formato `CLAVE=valor`, sin comillas ni `export`.
- Si el backend arranca antes de que MySQL esté listo, falla y reintenta cada 15 segundos hasta conectarse.
- Probado reiniciando la instancia: Swagger volvió a responder solo, con la misma IP.

Base de datos de una versión anterior. `ddl-auto=update` agrega columnas pero no borra las que sobran, y eso rompe las citas nuevas:
- La tabla `citas` antigua tiene las columnas `especie` y `mascota` (texto) como obligatorias. Sin borrarlas, agendar falla con "Field 'especie' doesn't have a default value" y la API responde el 409 genérico. Con la base encendida:
  ```bash
  docker exec -e MYSQL_PWD="$DB_PASSWORD" vet-mysql mysql -u "$DB_USER" veterinaria \
    -e "ALTER TABLE citas DROP COLUMN especie, DROP COLUMN mascota;"
  ```
- Las citas guardadas con la versión anterior no tienen una mascota válida (`mascota_id` en 0) y rompen la llave foránea. Antes de borrarlas conviene un respaldo:
  ```bash
  docker exec -e MYSQL_PWD="$DB_PASSWORD" vet-mysql mysqldump --no-tablespaces -u "$DB_USER" veterinaria citas > ~/respaldo_citas.sql
  ```
  Luego se borran esas citas y se crea la llave foránea que `ddl-auto=update` no pudo crear por los 0 (con la base antigua, `root` es quien puede hacerlo):
  ```bash
  docker exec -e MYSQL_PWD="$DB_ROOT_PASSWORD" vet-mysql mysql -uroot veterinaria \
    -e "DELETE FROM citas WHERE mascota_id = 0; ALTER TABLE citas ADD CONSTRAINT fk_citas_mascota FOREIGN KEY (mascota_id) REFERENCES mascotas(id);"
  ```
- Con Flyway, una base antigua se baselinea como la versión 1 pero **no se corrige sola**: estos arreglos de las columnas sobrantes y de la llave foránea siguen siendo manuales. Una base nueva, creada desde `V1`, no los necesita.

## Pruebas realizadas (16-nov-2026)

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 1 | Admin lista usuarios | 200 | 200 |
| 2 | Dueño lista usuarios | 403 | 403 |
| 3 | Listar sin token | 401 | 401 |
| 4 | Dueño ve su propia cuenta | 200 | 200 |
| 5 | Dueño ve la cuenta del admin | 403 | 403 |
| 6 | Dueño modifica su nombre | 200 | 200 |
| 7 | Dueño modifica a otro usuario | 403 | 403 |
| 8 | Dueño se asigna rol administrador | 403 | 403 |
| 9 | Admin cambia rol de otro usuario | 200 | 200 |
| 10 | Admin asigna rol inexistente | 400 | 400 |
| 11 | Admin se desactiva a sí mismo | 409 | 409 |
| 12 | Admin desactiva a otro usuario | 204 | 204 |
| 13 | Token de usuario desactivado | 401 | 401 |
| 14 | Login de usuario desactivado | 401 | 401 |
| 15 | Login tras reiniciar el backend (persistencia) | 200 | 200 |

## Pruebas por aplicación (22-nov-2026)
Con una base nueva, en Swagger y desde la página de React, como administrador de cada aplicación.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 16 | Al arrancar se crea un admin en VETERINARIA y otro en KAIJU con el mismo correo | 2 filas | 2 filas |
| 17 | Admin VETERINARIA crea un RECEPCIONISTA | 201 | 201 |
| 18 | Admin VETERINARIA crea un VENDEDOR (rol de otra app) | 400 | 400 |
| 19 | Admin VETERINARIA repite un correo | 409 | 409 |
| 20 | Admin VETERINARIA lista: solo usuarios de VETERINARIA | 200 | 200 |
| 21 | Admin KAIJU crea un VENDEDOR con el mismo correo de la prueba 17 | 201 | 201 |
| 22 | Admin KAIJU crea un DUENO (rol de otra app) | 400 | 400 |
| 23 | Admin KAIJU lista: solo usuarios de KAIJU | 200 | 200 |
| 24 | Admin KAIJU ve un usuario de VETERINARIA | 404 | 404 |
| 25 | Preflight CORS desde `http://localhost:5173` | 200 con `Access-Control-Allow-Origin` | 200 |
| 26 | Login desde la página de React | Entra al panel | Entra al panel |
| 27 | Admin se cambia su propio rol (desde la página) | 409 | 409 |
| 28 | Admin desactiva un usuario y ese usuario intenta iniciar sesión | 401 | 401 |
| 29 | Admin reactiva y luego elimina un usuario desactivado | 200 y 204 | 200 y 204 |
| 30 | Registro con un RUT ya usado en VETERINARIA | 409 "El RUT ya está registrado" | 409 |

## Pruebas del catálogo (27-nov-2026)
En Swagger y con `curl`, como administrador de VETERINARIA salvo donde se indica.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 31 | Listar categorías sin token | 200 con las 6 categorías | 200 |
| 32 | Listar servicios sin token | 200 con los 31 servicios | 200 |
| 33 | Filtrar servicios `?categoria=vacunacion` | 200 con los 6 de Vacunación; VA001 con descuento 10 | 200 |
| 34 | Ver servicio inexistente | 404 | 404 |
| 35 | Filtrar por una categoría inexistente | 404 | 404 |
| 36 | Crear servicio sin token | 401 | 401 |
| 37 | Crear servicio en Vacunación | 201 con código VA007 | 201 |
| 38 | Repetir el nombre del servicio en la misma categoría | 409 | 409 |
| 39 | Crear servicio con una categoría inexistente | 404 | 404 |
| 40 | Crear servicio con precio negativo o título vacío | 400 | 400 |
| 41 | Modificar otro servicio con un nombre ya usado en esa categoría | 409 | 409 |
| 42 | Modificar el precio del servicio creado | 200; el código sigue siendo VA007 | 200 |
| 43 | Eliminar una categoría que tiene servicios | 409 "No se puede eliminar una categoría que tiene servicios" | 409 |
| 44 | Eliminar el servicio creado | 204 | 204 |
| 45 | Admin KAIJU crea un servicio | 403 | 403 |
| 46 | Página de React: catálogo público, CRUD del administrador y mensaje de error con el backend apagado | Funciona | Funciona |

## Pruebas de citas (29-nov-2026)
En Swagger y desde la página de React, con una cuenta de dueño, otra de administrador y una de recepcionista.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 47 | Dueño agenda una cita | 201, estado PENDIENTE | 201 (SOL-0002, PENDIENTE) |
| 48 | Dueño lista sus citas | 200, solo las suyas | 200 |
| 49 | Administrador confirma la cita | 200, estado CONFIRMADA | 200 |
| 50 | Se confirma otra cita en el mismo horario | 409 | 409 "El horario ya está ocupado por otra cita confirmada" |
| 51 | Dueño intenta confirmar su cita | 403 | 403 "Solo puedes cancelar tus citas" |
| 52 | Dueño cancela su cita | 200, estado CANCELADA | 200 |
| 53 | Administrador modifica una cita cancelada | 409 | 409 "Una cita cancelada no se puede modificar" |
| 54 | Se elimina un servicio que tiene citas | 409 | 409 "No se puede eliminar un servicio que tiene citas" |
| 55 | La misma mascota repite día y hora (desde la página) | 409 | 409 "Tu mascota ya tiene una cita ese día a esa hora" |

## Pruebas de reportes, mascotas y despliegue (05-dic-2026)
Con `curl` y desde la página de React, como administrador y como cliente de VETERINARIA.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 56 | Reporte de atenciones del año con token de administrador | 200 con `total`, `porEstado` y `porServicio` | 200 |
| 57 | Reporte de pacientes nuevos del año con token de administrador | 200 con `total` y `porEspecie` | 200 |
| 58 | Reporte con `desde` posterior a `hasta` | 400 | 400 |
| 59 | Reporte sin token | 401 | 401 |
| 60 | Cliente registra una mascota (`POST /mascotas`) | La mascota queda a nombre del dueño del token | Creada (id 3) |
| 61 | Cliente agenda 3 citas con esa mascota | Quedan `PENDIENTE` | SOL-0004, SOL-0005 y SOL-0006 |
| 62 | Cliente agenda una cita desde la página (formulario con su mascota) | Solicitud enviada, `PENDIENTE` | SOL-0007 |
| 63 | Página de React: reportes de atenciones y pacientes nuevos con los datos anteriores | Los totales coinciden con los estados de las citas | Funciona |
| 64 | Reiniciar la instancia EC2 | Docker, MySQL y el backend vuelven solos, con la misma IP | Swagger carga sin intervención |

## Pruebas de ítems críticos (06-dic-2026)
En la EC2 con `curl` y desde la página de React, como administrador.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 65 | `GET /api/v1/reportes/criticos` con token de administrador | 200 con `bloquesTotales`, `bloquesLibres`, `porDia` y `servicios` | 200 |
| 66 | Lo mismo sin token | 401 | 401 |
| 67 | Página de React: Reportes muestra los ítems críticos | Badge de disponibilidad, horarios libres por día y servicios con citas activas | Muestra "Disponibilidad normal", 90 de 90 horarios libres y 2 servicios |

## Pruebas de contacto y evaluaciones (06-dic-2026)
En la EC2 con `curl` y desde la página de React.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 68 | `POST /api/v1/contacto` con nombre, correo y mensaje válidos, sin token | 201 | 201 |
| 69 | `POST /api/v1/contacto` con campos inválidos | 400 con el detalle de `nombre`, `correo` y `mensaje` | 400 |
| 70 | `POST /api/v1/evaluaciones` con calificación 5, sin token | 201 | 201 |
| 71 | `POST /api/v1/evaluaciones` con calificación 6 | 400 "La calificación máxima es 5" | 400 |
| 72 | `GET /api/v1/contacto` sin token | 401 | 401 |
| 73 | Página de React: enviar el formulario de Contacto y el de evaluación | Una fila nueva en `mensajes_contacto` y otra en `evaluaciones`, con hora de Chile | Filas con id 2 en ambas tablas |
| 74 | Página de React: Mensajes como administrador | Lista los mensajes y las evaluaciones con el promedio | Muestra ambos listados y "Promedio 4.5 de 5" |

## Pruebas de mascotas por el personal y perfil (11-dic-2026)
Desde Swagger y con `curl`, como administrador.

| # | Prueba | Esperado | Obtenido |
|---|--------|----------|----------|
| 75 | `POST /api/v1/mascotas/dueno/{duenoId}` sin token o con un token inválido | 401 "Token ausente, inválido o vencido" | 401 |
| 76 | Lo mismo con token de administrador y datos válidos | 201 con la mascota y los datos del dueño | 201 |
| 77 | Repetir la misma mascota para el mismo dueño | 409 "Este dueño ya tiene una mascota con ese nombre" | 409 |
| 78 | `PUT /api/v1/usuarios/{id}` cambiando el nombre del administrador | 200 con el nombre nuevo | 200 |
| 79 | `POST /api/v1/mascotas/10/consultas` y `POST /api/v1/mascotas/10/vacunas` como administrador | 201 en ambas, registradas por el personal | 201 (consulta 2 y vacuna 2, "registradaPor": "Administrador") |
| 80 | `GET /api/v1/mascotas/vacunas-por-vencer?dias=30` | 200 con la vacuna nueva y `diasRestantes` 15 | 200 (Firulais con 15 días y Rocky con 8) |
| 81 | `GET /api/v1/mascotas/10/consultas` con el token de otro dueño (Cliente Demo) y luego `/mascotas/3/consultas` con el mismo token | 403 con la mascota ajena y 200 con la propia | 403 "No tienes permiso para ver esta mascota" y 200 |
| 82 | `PATCH /api/v1/citas/12/reagendar` a un horario que ya tiene una cita confirmada (14-12-2026 15:00) | 409 "El horario ya está ocupado por otra cita confirmada" | 409 |

## Uso desde la app PocketTrack Kaiju

La app Android **PocketTrackKaiju** (https://github.com/diegobs7/PocketTrackKaiju) usa este backend para sus usuarios. Todas sus cuentas pertenecen a la aplicación `KAIJU`, así que no se mezclan con las de la página de la veterinaria.

### Rutas que consume la app

| Función en la app | Método y ruta |
|---|---|
| Iniciar sesión (con `email`, `password` y `aplicacion = "KAIJU"`) | `POST /api/v1/auth/login` |
| Registrarse (queda como VENDEDOR) | `POST /api/v1/auth/register` |
| Restaurar la sesión ("Recordarme") | `GET /api/v1/auth/me` |
| Listar usuarios (administrador) | `GET /api/v1/usuarios` |
| Crear usuario con rol (administrador) | `POST /api/v1/usuarios` |
| Editar nombre y correo | `GET` y luego `PUT /api/v1/usuarios/{id}` |
| Cambiar rol (administrador) | `PATCH /api/v1/usuarios/{id}/rol` |
| Desactivar usuario (administrador) | `DELETE /api/v1/usuarios/{id}` |
| Reactivar usuario (administrador) | `PATCH /api/v1/usuarios/{id}/activar` |
| Eliminar usuario definitivamente (administrador) | `DELETE /api/v1/usuarios/{id}/eliminar` |

Después del login, la app envía el `accessToken` en cada petición con la cabecera `Authorization: Bearer <token>`. El token dura 60 minutos (`JWT_EXPIRATION_MINUTES`); cuando vence, la app vuelve al login.

La edición usa `GET` antes del `PUT` porque el `PUT` reemplaza el perfil completo: la app reenvía los datos que no cambia (RUT, teléfono, dirección) para no borrarlos. La lista de la app muestra también los usuarios desactivados, para poder reactivarlos.

### Puesta en marcha para la app

1. Seguir los pasos de **Cómo ejecutar** de este README. En el `.env`, `ADMIN_EMAIL` y `ADMIN_PASSWORD` definen el administrador de KAIJU (y el de VETERINARIA) que se crea al arrancar. Con ese usuario se entra por primera vez en la app.
2. Abrir el puerto `8080` en el grupo de seguridad de la instancia (regla de entrada TCP).
3. La app se conecta por HTTP (sin TLS), igual que Swagger.
4. En la pantalla de inicio de sesión de la app, tocar el **engranaje** y escribir la dirección del backend, por ejemplo `http://34.193.175.11:8080/`. Se guarda en el teléfono y se puede cambiar sin recompilar. El botón **Restablecer** vuelve a la dirección por defecto.
   - Emulador de Android Studio con el backend en el mismo computador: `http://10.0.2.2:8080/`.
   - Celular real con el backend en el computador: la IP local del computador, por ejemplo `http://192.168.1.20:8080/`, con ambos en la misma red.

**Importante:** el backend debe estar encendido mientras se prueba la app. La instancia de AWS usa una IP elástica (`34.193.175.11`), por lo que la dirección no cambia al reiniciarla.

Link Drive: https://drive.google.com/drive/folders/1V6GZy7kpqRMFlPZa9oV5EDltnO8Kaddy?usp=sharing
