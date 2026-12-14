# Especificación funcional de EventoITCH

Sistema web para gestionar los eventos de un instituto tecnológico: publicación, agenda, inscripciones con cupo y lista de espera, solicitudes, asistencia con QR, constancias en PDF, notificaciones, clima y reportes.

---

## 0. Instrucciones para Claude (el del proyecto destino)

1. Tu tarea es **replicar la FUNCIONALIDAD** descrita aquí en el proyecto donde estás trabajando.
2. **Conserva el diseño, los colores, la tipografía, el logo, los componentes y el estilo de este proyecto destino.** No copies la plantilla, los colores, los logos ni el pie de página del original. Donde aquí se diga "insignia de éxito / aviso / neutro / peligro", usa el equivalente de tu sistema de diseño.
3. Antes de escribir código, revisa el proyecto destino y entrega al usuario un plan: qué ya existe, qué falta, qué choca con esta especificación y en qué orden lo harás. Pregunta lo que no puedas deducir.
4. Usa el lenguaje y framework que ya tenga el proyecto destino. La sección 1 solo describe el original.
5. Los textos propios de la institución (nombre del tecnológico, prefijo de folio `ITCH-`, ciudad y coordenadas, firma "Directora") confírmalos con el usuario.
6. Las reglas de negocio (secciones 5 a 13) son lo más importante: respétalas tal cual. La sección 17 lista detalles del original que conviene corregir; pregunta antes de apartarte del comportamiento original.
7. Si algo no queda claro y tienes acceso a la misma computadora, el código original está en
   `C:\JAIRHDD\Escuela\8_Semestre\Temas Selectos de Programacion web\erick\Proyectofinal\EventoITCH`.
   Úsalo **solo como lectura**.

---

## 1. Tecnología y estructura del original

- Java 25, Spring Boot 4.1.1 (Web MVC, Data JPA, Thymeleaf, Security), MySQL.
- Interfaz: plantilla AdminLTE 4 (Bootstrap 5.3) y Font Awesome. **No replicar.**
- Librerías: OpenPDF (PDF), ZXing (QR), Chart.js (gráficas).
- Microservicio aparte `clima-servicio` (puerto 8082) que consulta la API gratuita Open-Meteo.

```
EventoITCH/
├── pom.xml
├── clima-servicio/                 microservicio de clima (proyecto Maven aparte)
│   └── src/main/java/com/guevara/climaservicio/
│       ├── controller/ClimaController.java        GET /api/clima/pronostico
│       ├── model/{Pronostico, RespuestaOpenMeteo}
│       └── service/{IPronosticoService, PronosticoServiceOpenMeteo}
├── respaldo/                       scripts SQL de migración y respaldos
├── documentacion/
└── src/main/
    ├── java/com/guevara/eventoitch/
    │   ├── EventoItchApplication.java
    │   ├── config/WebConfig.java               sirve las imágenes subidas en /logos/**
    │   ├── security/DatabaseWebSecurity.java   login y permisos por URL
    │   ├── controller/
    │   │   ├── InicioController                inicio, login, registro
    │   │   ├── MiCuentaController              /mi/**
    │   │   ├── UsuarioController               /usuario/**
    │   │   ├── SolicitudOrganizadorController  /solicitudorganizador/**
    │   │   ├── CategoriaController             /categoria/**
    │   │   ├── EspacioController               /espacio/**
    │   │   ├── EventoController                /evento/**
    │   │   ├── AgendaController                /agenda/**
    │   │   ├── InscripcionController           /inscripcion/**
    │   │   ├── ParticipanteController          /participante/**
    │   │   ├── AsistenciaController            /asistencia/**
    │   │   ├── CodigoQRController              /qr/**
    │   │   ├── ConstanciaController            /constancia/**
    │   │   ├── NotificacionController          /notificacion/**
    │   │   ├── ClimaController                 /clima/**
    │   │   ├── ReporteController               /reporte/**
    │   │   ├── UsuarioSesionAdvice             datos del usuario en la barra + último acceso
    │   │   └── RevisionAdvice                  tareas automáticas + contador de notificaciones
    │   ├── model/          entidades y enums (sección 3)
    │   ├── repositorio/    un repositorio JPA por entidad
    │   ├── service/        interfaces; service/jpa/ tiene las reglas de negocio
    │   └── util/           GeneradorPdf, GeneradorQR, Utileria (archivos y fechas)
    └── resources/
        ├── application.properties
        ├── static/{adminlte, images, js}
        └── templates/
            ├── home.html, login.html, formRegistro.html
            ├── fragments/{menu, footer}
            ├── error/403.html
            ├── mi/{misInscripciones, misConstancias}
            ├── usuario/ categoria/ espacio/        lista + formulario
            ├── solicitudorganizador/{formSolicitud, listarSolicitud}
            ├── evento/{listar, form, detalle}
            ├── agenda/{listar, form, detalle}
            ├── inscripcion/{listar, form, inscripcionesEvento, solicitudes}
            ├── participante/{listar, panel}
            ├── asistencia/{listar, asistenciaEvento, registrarAsistencia, miRegistro,
            │                historialAsistencia, buscarEstudiantes}
            ├── qr/{codigosQR, qrEvento}
            ├── constancia/listarConstancia
            ├── notificacion/listarNotificacion
            ├── clima/listarClima
            ├── reporte/{listarReporte, verReporte, resultado}
            └── pdf/vistaPrevia
```

### Parámetros configurables
| Parámetro | Para qué |
|---|---|
| Carpeta de imágenes | fotos de perfil y de espacios |
| Carpeta de PDF | constancias generadas |
| URL base del sistema | va dentro de los QR (para escanear con celular debe ser la IP de la PC, no `localhost`) |
| Clave secreta de QR | genera el código diario del QR del evento |
| URL del microservicio de clima, ciudad, latitud, longitud | pronóstico |
| Tamaño máximo de archivo | 20 MB |

---

## 2. Roles

Son 5, guardados como registros fijos en una tabla (`tipousuario`). Cada usuario tiene **un solo** rol.

| Rol | Cómo se obtiene | Identificador | En resumen |
|---|---|---|---|
| ESTUDIANTE | se registra solo | Número de control (8) | se inscribe directo |
| INVITADO | se registra solo | RFC (13) | persona externa; se inscribe con solicitud |
| DOCENTE | lo da de alta el administrador | Número de control (8) | se inscribe con solicitud; consulta asistencias de alumnos |
| ORGANIZADOR | el administrador lo asigna, o acepta la solicitud de un estudiante o docente | control o RFC | administra **sus** eventos |
| ADMINISTRADOR | lo da de alta otro administrador | control o RFC | todo el sistema |

Además existe el **visitante sin sesión**.

### Permisos y restricciones de cada rol

Esta sección resume el análisis de permisos por rol (capturas de la revisión del proyecto de referencia), adaptado a las rutas del proyecto destino. El **administrador no participa como asistente**: no tiene "Mis inscripciones", "Mis QR" ni registro con QR del evento.

**ESTUDIANTE**
- Permisos: se registra solo con su número de control; se inscribe directo a eventos; escanea el QR del evento con su celular para registrar su asistencia; ve sus asistencias, su historial, sus QR y constancias; ve sus notificaciones y las alertas de clima; puede pedir ser ORGANIZADOR.
- Restricciones: no pasa lista, no administra eventos, agenda, inscripciones de otros, reportes, usuarios, categorías ni espacios; solo ve su propio historial; QR y constancias solo si son suyos.

**DOCENTE**
- Permisos: lo mismo que el estudiante, pero **sin auto-registro** (lo da de alta el administrador); busca estudiantes y ve su historial de asistencia; ve su propio historial; puede pedir ser ORGANIZADOR.
- Restricciones: no ve el historial de otros docentes, organizadores ni invitados; en QR y constancias, si no tiene inscripciones, ve "No tienes acceso"; no administra eventos ni pasa lista.

**INVITADO**
- Permisos: se registra solo con su RFC; pide inscripción por solicitud; ve sus QR y constancias; escanea el QR del evento; ve notificaciones y alertas de clima.
- Restricciones: es el rol más limitado: no tiene "Mis asistencias" ni historial de asistencias; no puede pedir ser organizador, buscar estudiantes ni administrar nada.

**ORGANIZADOR**
- Permisos: gestiona **sus** eventos, su agenda, sus inscripciones, sus solicitudes de inscripción, los participantes, las constancias y los reportes; pasa lista, hace registro rápido, escanea QR personales y proyecta el QR del evento; consulta el clima y decide qué hacer con un evento en riesgo; busca estudiantes, ve su historial y sus propias asistencias. También puede participar como asistente.
- Restricciones: en eventos ajenos ve "No tienes acceso"; no cambia ni elimina asistencias ni registra días pasados; no administra usuarios, categorías ni espacios; no aprueba solicitudes de organizador; no habilita fines de semana en la agenda; no ve el panel de reportes exclusivo del administrador.

**ADMINISTRADOR**
- Permisos: acceso a todo lo que no sea participación personal; CRUD de usuarios, categorías y espacios; aprueba o rechaza solicitudes de organizador; ve todos los eventos y todas las notificaciones; ve todos los reportes; y es el **único** que puede habilitar fines de semana en la agenda, cambiar, eliminar o registrar asistencias de días pasados.
- Restricciones: no puede quitarse a sí mismo el tipo ADMINISTRADOR; no usa "Mis QR", "Mis inscripciones" ni el registro con QR del evento; nadie se registra como administrador desde el formulario público: cualquier otro tipo se convierte en ESTUDIANTE.

### Capacidades según el documento de matriz de roles

Fuente: *Matriz de Roles y Permisos - EventoITCH.docx*. Solo se incorporan aquí las reglas que coinciden con este proyecto; las que chocan están en la sección 17 para decidir.

- **Filtrar asistencias** (por evento, tipo de participante, nombre o número de control y rango de fechas): ADMINISTRADOR y ORGANIZADOR, este último solo en sus eventos. DOCENTE también, aunque en este proyecto solo puede consultar el historial de estudiantes (ver 17.13).
- **Ver la tabla de asistencias** con número de control, nombre, tipo de participante, evento, día, hora de ingreso y método (QR o manual): ADMINISTRADOR, ORGANIZADOR y DOCENTE.
- **Emitir constancias:** ADMINISTRADOR y ORGANIZADOR (en este proyecto, el organizador solo en sus eventos).
- **Eliminar o dar de baja asistencias:** solo ADMINISTRADOR. Coincide con la regla de la sección 10.
- **Registrar asistencia manual y escanear QR:** ADMINISTRADOR y ORGANIZADOR, en sus eventos. ESTUDIANTE, DOCENTE e INVITADO no pasan lista; su entrada se registra al escanear el QR del evento.
- **Asignar eventos a participantes sin traslape:** ADMINISTRADOR y ORGANIZADOR. Este proyecto lo hace con la inscripción directa de la sección 9 y la regla de choque de horario.
- **Pase QR imprimible o en PDF:** ESTUDIANTE e INVITADO (cuando su inscripción está aprobada), DOCENTE si asiste. ADMINISTRADOR y ORGANIZADOR: opcional según el documento. En este proyecto el administrador no tiene pase (ver 17.14).
- **Vista de impresión:** el pase QR debe imprimirse sin barra lateral ni pie de página (`@media print`).
- **Seguridad:** el documento pide que cada endpoint de asistencia y constancias tenga protección en Spring Security además de la vista. En este proyecto la regla está en `SecurityConfig` por ruta y el controlador revisa el dueño del dato.

**Mensajes de acceso**
- Rol insuficiente (opción de la barra lateral o ruta a la que no tiene acceso): página con el texto **"No tienes el rol requerido para acceder a este módulo"**.
- Registro de otra persona (evento, solicitud, QR, constancia ajenos): **"No tienes acceso"**.

Datos iniciales necesarios (semilla): los 5 roles y al menos un administrador (en el original, usuario `ADMIN001`; las cuentas de prueba usan la contraseña `Itch2026`).

---

## 3. Modelo de datos

| Entidad | Campos |
|---|---|
| **TipoUsuario** | id, nombre, descripcion |
| **Usuario** | id, nombre, apellidos, numeroControl (único), email, telefono, fotografia (`noImagen.jpg` por defecto), tipoUsuario, estatus (1 activo / 0 baja) |
| **Autenticacion** | id, usuario (1 a 1), username (único, = numeroControl), passwordHash (BCrypt), rol (= tipo del usuario), ultimoAcceso |
| **SolicitudOrganizador** | id, usuario, motivo (500), fechaSolicitud, estado, fechaRespuesta |
| **Categoria** | id, nombre (único), descripcion, colorIdentificador (hex), estatus |
| **Espacio** | id, nombre (único), fotoLugar, tipo, capacidad, esAlAireLibre, ubicacionFisica, estado, estatus |
| **Evento** | id, titulo, descripcion, categoria, espacio, organizador (Usuario), cupoMaximo, esAlAireLibre (copiado del espacio), estado, porcentajeAsistencia (1 a 100, por defecto 100) |
| **Agenda** | id, evento (**uno solo por evento**), espacio, fechaInicio, fechaFin, horaInicio, horaFin, estadoDisponibilidad, permitirFinDeSemana |
| **Inscripcion** | id, evento, estudiante (Usuario, de cualquier rol), fechaInscripcion (con segundos), estado, recordatorioEnviado. **Un registro por persona y evento** (se reutiliza) |
| **CodigoQR** | id, inscripcion, fechaValida, codigoHash (único), qrImagenBase64, fechaGeneracion, fechaExpiracion, fueUsado |
| **Asistencia** | id, inscripcion, evento, estudiante, fechaHoraEntrada, metodoValidacion, asistio |
| **Constancia** | id, estudiante, evento, folioUnico, fechaEmision, urlDocumentoPDF, plantillaUsada |
| **Notificacion** | id, usuario, titulo, mensaje (500), tipo, fechaEnvio, leido |
| **PronosticoDiaEvento** (proyectoTSPW) | id, evento, fechaPronostico, temperaturaMaxima, probabilidadLluvia, condicionClimatica, velocidadVientoMaxima, rafagasMaximas, fechaConsulta, riesgoMeteorologico |
| **Clima** (original) | id, evento, ciudad, latitud, longitud, fechaPronostico, temperatura, probabilidadLluvia, condicionClimatica, velocidadViento, fechaConsulta, alertaRiesgo |
| **Reporte** | id, tipoReporte, fechaDesde, fechaHasta, filtroEvento, filtroCategoria, filtroOrganizador, parametrosFiltro (texto legible), fechaGeneracion, personasDistintas, usuario |
| **ReporteDetalle** | id, reporte, nombre, descripcion, eventos, inscritos, personas, asistencias, constancias |

### Estados (enums)
- **Evento:** PROGRAMADO (inicial), EN_RIESGO, MANTENIDO, REPROGRAMADO, CAMBIO_UBICACION, CANCELADO, FINALIZADO
- **Inscripción:** INSCRITO, EN_LISTA_ESPERA, SOLICITADA, SIN_CUPO, CANCELADO, RECHAZADA
- **Solicitud de organizador:** PENDIENTE, ACEPTADA, RECHAZADA
- **Espacio (estado):** DISPONIBLE, MANTENIMIENTO
- **Espacio (tipo):** AULA, AUDITORIO, CANCHA, LABORATORIO, EXPLANADA
- **Agenda:** OCUPADO (inicial), DISPONIBLE
- **Método de asistencia:** QR, MANUAL
- **Tipo de notificación:** SISTEMA, EMAIL (EMAIL no se usa)
- **Tipo de reporte:** ASISTENCIA_POR_EVENTO, PARTICIPACION_POR_CATEGORIA, EVENTOS_POR_ESTADO, PARTICIPACION_POR_TIPO_USUARIO

Inscripciones "activas" = INSCRITO, EN_LISTA_ESPERA o SOLICITADA.

---

## 4. Navegación

### Barra lateral izquierda (sustituye la barra superior y los menús desplegables)
- Fija a la izquierda; el contenido de la página se corre a la derecha. En pantallas pequeñas se apila arriba.
- Arriba: logotipo **EventosJaguar** (la palabra "Eventos" en azul), y justo debajo la **foto, nombre y rol** del usuario conectado (enlace a cambiar contraseña).
- Debajo, **todas las secciones y opciones se muestran a cualquier usuario**, sin importar su rol. Las restricciones se aplican al entrar (ver sección 6.1 y "Mensajes de acceso" en la sección 2).
- La barra se desplaza hacia abajo para ver todas las opciones.

### Menú lateral: secciones y opciones

| Sección | Opciones |
|---|---|
| GENERAL | Inicio · Eventos (públicos) |
| MI ESPACIO | Inscribirme · Solicitar inscripción · Mis inscripciones · Mis QR · Mis asistencias · Alertas de clima · Mis constancias · Notificaciones (con contador) · Asistencia de alumnos · Quiero ser organizador |
| ORGANIZACIÓN | Eventos · Agenda · Inscripciones · Solicitudes de inscripción · Participantes · Asistencia · Códigos QR · Constancias · Clima · Riesgo por evento · Reportes |
| ADMINISTRACIÓN | Usuarios · Solicitudes de organizador · Categorías · Espacios |
| CUENTA | Ingresar y Registrarse (sin sesión) · Notificaciones (con contador) · Salir (con sesión) |

Sin sesión, la barra muestra las mismas secciones; las opciones que requieren sesión llevan a Ingresar.

---

## 5. Acceso: inicio de sesión, registro y sesión

### Iniciar sesión (`/login`)
- Campos: **número de control o RFC** (se ve en mayúsculas) y **contraseña**.
- Enlaces: "Crear una cuenta (estudiantes e invitados)" y "Ver los eventos sin iniciar sesión".
- Mensajes: "Usuario o contraseña incorrectos (o la cuenta está dada de baja)", "Cerraste sesión correctamente", y el de cuenta recién creada.
- Un usuario con estatus 0 no puede entrar.
- Al entrar va al inicio, o a la página que intentó abrir antes (importante para el QR del evento).
- Se guarda el último acceso (como máximo una actualización por minuto).
- Cerrar sesión se hace por POST (con token CSRF).

### Registro (`/registro`)
- Elegir: **Estudiante del Tecnológico** o **Invitado (de otra institución)**. Cualquier otro valor se fuerza a ESTUDIANTE.
- Campos: número de control o RFC*, nombre*, apellidos*, email*, teléfono, contraseña* (mínimo 8), fotografía opcional. El teléfono solo acepta números y los signos `+ ( ) -` (7 a 20 caracteres); el navegador no debe rellenarlo con el nombre de usuario.
- Al terminar va al login con el aviso "Cuenta creada. Ya puedes iniciar sesión con tu número de control / RFC (...)".
- Si hay error se conserva lo escrito.

### Validaciones de usuario (registro y alta por administrador)
1. Nombre y apellidos obligatorios; rol obligatorio.
2. El identificador se limpia de espacios y se pasa a MAYÚSCULAS.
3. ESTUDIANTE y DOCENTE: `[A-Z0-9]{8}`. INVITADO: RFC `[A-ZÑ&]{4}[0-9]{6}[A-Z0-9]{3}`. ORGANIZADOR y ADMINISTRADOR: cualquiera de los dos.
4. No se repite. Si existía dado de baja y es un alta nueva, **se reactiva** con los datos nuevos (ver sección 17).
5. Contraseña obligatoria al crear; al editar, vacía = no cambia.
6. El username de la cuenta es el identificador y el rol de la cuenta siempre es igual al tipo del usuario.

---

## 6. Permisos

Leyenda: ✔ puede · "propio" = solo lo suyo · "sus eventos" = solo los eventos donde es el organizador · — no puede.

| Función | Visitante | Estudiante | Docente | Invitado | Organizador | Administrador |
|---|---|---|---|---|---|---|
| Ver eventos presentes y futuros | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Registrarse / iniciar sesión | ✔ | — | — | — | — | — |
| Inscripción directa propia | — | ✔ | — | — | — | — |
| Solicitar inscripción | — | — | ✔ | ✔ | ✔ (no en sus eventos) | — |
| Mis inscripciones / darse de baja | — | ✔ | ✔ | ✔ | ✔ | — |
| Mis QR personales | — | propio | propio | propio | propio y sus eventos | todos |
| Registrarse con el QR del evento | — | ✔ | ✔ | ✔ | ✔ | — |
| Mis asistencias | — | ✔ | ✔ | — | ✔ | ✔ |
| Mis constancias (pantalla) | — | ✔ | solo si está inscrito a algo | ✔ | solo si está inscrito a algo | — |
| Ver/descargar un PDF de constancia | — | propia | propia | propia | propia y sus eventos | todas |
| Buscar alumnos y ver su historial | — | — | ✔ (solo estudiantes) | — | ✔ (cualquiera) | ✔ (cualquiera) |
| Solicitar ser organizador | — | ✔ | ✔ | — | — | — |
| Revisar solicitudes de organizador | — | — | — | — | — | ✔ |
| Usuarios (CRUD y cambio de rol) | — | — | — | — | — | ✔ |
| Categorías y espacios | — | — | — | — | — | ✔ |
| Eventos, agenda, inscripciones, solicitudes | — | — | — | — | sus eventos | todos |
| Habilitar fines de semana en la agenda | — | — | — | — | — | ✔ |
| Participantes y su panel | — | — | — | — | ✔ | ✔ |
| Pasar asistencia (QR, registro rápido, lista) | — | — | — | — | sus eventos | todos |
| Corregir o borrar asistencias y capturar días pasados | — | — | — | — | — | ✔ |
| QR del evento para proyectar | — | — | — | — | sus eventos | todos |
| Generar constancias | — | — | — | — | sus eventos | todos |
| Ver alertas de clima | — | ✔ | ✔ | ✔ | ✔ | ✔ |
| Consultar clima y decidir | — | — | — | — | sus eventos | todos |
| Reportes | — | — | — | — | sus eventos y sus reportes guardados | todos |
| Notificaciones | — | propias | propias | propias | propias | ve todas; marca solo las propias |

### 6.1 Matriz por ruta (proyecto destino)

Esta es la referencia para validar cada ruta. Leyenda: ✔ permitido · ✖ prohibido · "propio" = solo sus datos · "sus eventos" = solo donde es el organizador · ⚠ el código aún no coincide (ver sección 17).

| Ruta (proyectoTSPW) | Estudiante | Docente | Invitado | Organizador | Administrador | Estado |
|---|---|---|---|---|---|---|
| `/`, `/login`, `/registro`, `/publico/**` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ (también sin sesión) |
| `/inscripcion/mias`, `/codigoqr/mios`, `/constancia/mias` (Mis inscripciones, QR, constancias) | ✔ propio | ✔ propio | ✔ propio | ✔ propio | ✖ | ✔ (regla de ruta en SecurityConfig) |
| `/asistencia/mias` (Mis asistencias) | ✔ | ✔ | ✖ | ✔ | ✔ | ✔ |
| `/asistencia/registrarme/**` (escanear QR del evento) | ✔ | ✔ | ✔ | ✔ | ✖ | ✔ |
| `/clima/eventos` (alertas de clima, lectura) | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| `/notificacion/listar`, `/leer/**`, `/marcartodas` | ✔ propias | ✔ propias | ✔ propias | ✔ propias | ✔ (ve todas; marca solo las suyas) | ✔ |
| `/notificacion/enviar`, `/guardar` | ✖ | ✖ | ✖ | ✔ | ✔ | ✔ |
| `/docente/estudiantes`, `/docente/historial/{id}` | ✖ | ✔ (solo estudiantes) | ✖ | ✔ | ✔ | ✔ (`puedeConsultar` en DocenteWebController) |
| `/solicitudorganizador/nueva`, `/enviar` | ✔ | ✔ | ✖ | ✖ | ✖ | ✔ |
| `/solicitudorganizador/listar`, `/aceptar/**`, `/rechazar/**` | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ |
| `/inscripcion/crear`, `/guardar` | ✔ propia | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ (`guardar` rechaza eventos ajenos; `crear` solo lista los suyos) |
| `/solicitud/nueva`, `/enviar` | ✖ | ✔ | ✔ | ✔ (no en sus eventos) | ✖ | ✔ |
| `/solicitud/**` (aprobar, rechazar, listar) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/evento/**`, `/agenda/**`, `/inscripcion/**` (gestión) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ en la regla de ruta; el dueño se revisa en el controlador |
| `/asistencia/**` (pase de lista, registro rápido) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ en la regla de ruta; el dueño se revisa en el controlador |
| Cambiar o eliminar asistencia (`/asistencia/cambiar/**`, `/asistencia/eliminar/**`) | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ (regla de ruta y revisión en el controlador) |
| Capturar un día pasado (`/asistencia/lista` con fecha distinta de hoy) | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ (el controlador lo rechaza para cualquier otro rol) |
| `/qr/evento/**` (QR del evento para proyectar) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/codigoqr/listar`, `/validar`, `/inscripcion/{id}` (gestión de QR) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/constancia/descargar/**`, `/constancia/vista/**` | ✔ propia | ✔ propia | ✔ propia | ✔ propia y de sus eventos | ✔ todas | ✔ |
| `/constancia/listar`, `/generar-evento` | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/clima`, `/clima/accion` (consultar y decidir) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/clima/eventos/consultar` (pedir pronóstico) | ✖ | ✖ | ✖ | ✔ (sus eventos) | ✔ | ✔ |
| `/reporte/**` | ✖ | ✖ | ✖ | ✔ (sus eventos y sus reportes) | ✔ todos | ✔ |
| `/participante/**` | ✖ | ✖ | ✖ | ✔ | ✔ | ✔ |
| `/usuario/**`, `/api/usuarios/**` | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ |
| `/categoria/**`, `/espacio/**` | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ |
| Cualquier otra ruta no declarada | ✖ | ✖ | ✖ | ✖ | ✔ | ✔ |

Reglas generales:
- Los permisos se validan **en el servidor**, por ruta y además por propiedad del dato. Ocultar botones no basta.
- Cualquier ruta no declarada es solo para el administrador.
- Visitante en ruta protegida → login y luego regresa a esa ruta.

---

## 7. Inicio (`/`)

Muestra, sin buscador, las agendas cuya fecha de fin es hoy o posterior, sin eventos CANCELADOS ni FINALIZADOS, ordenadas por fecha y hora de inicio.

Una **tarjeta por evento** con: foto del lugar · etiqueta de categoría con su color · etiqueta "En curso" si ya empezó · título · descripción · alerta de clima si la hay · horario en palabras ("el 10/12/2026, de 10:00 a 14:00" o "del ... al ... (sin sábados ni domingos), de ... a ...") · lugar (ubicación) · lugares libres de N · estado.

Pie de la tarjeta:
| Situación | Muestra |
|---|---|
| Visitante y evento abierto | "Inicia sesión para inscribirte" |
| Ya tiene registro activo | "Tu registro: ESTADO" + enlace a Mis inscripciones |
| Estudiante, evento abierto | botón **Inscribirme** |
| Docente / invitado / organizador ajeno, abierto | botón **Solicitar inscripción** |
| Organizador del evento o administrador | botón **Administrar** (detalle) |
| Evento cerrado | "Ya no recibe inscripciones" |

Sin eventos: "Por ahora no hay eventos próximos."

---

## 8. Eventos, categorías, espacios y agenda

### Categorías (administrador)
- Lista (ID, nombre, descripción, color), buscar por ID o nombre, crear, editar, eliminar.
- Nombre obligatorio y único. Crear con el nombre de una eliminada la reactiva.
- Borrado lógico; **no se puede eliminar si tiene eventos**.

### Espacios (administrador)
- Lista (ID, imagen, nombre, tipo, capacidad, al aire libre, ubicación, estado), buscar por nombre.
- Formulario: nombre, tipo, capacidad (≥1), al aire libre sí/no, ubicación, foto opcional; el **estado** solo al editar.
- Nombre único (reactivación igual que categorías).
- No se puede bajar la capacidad por debajo del cupo de un evento suyo.
- Cambiar "al aire libre" actualiza sus eventos.
- Borrado lógico; no si tiene eventos. La foto anterior se borra del disco.

### Eventos
- **Lista:** ID, título, categoría, lugar, organizador, cupo, aire libre, estado. Acciones: Ver detalle, Inscripciones, Editar, Eliminar (con confirmación). Buscar por ID, nombre o lugar.
- **Formulario:** título*, descripción, categoría*, espacio* (solo activos y DISPONIBLES, mostrando capacidad), organizador* (el organizador se ve a sí mismo fijo; el administrador elige), cupo*, % de asistencia mínima*, estado (solo al editar; nace PROGRAMADO).
- **Validaciones:** el cupo no supera la capacidad del espacio; al editar no puede ser menor que los ya inscritos; % entre 1 y 100; FINALIZADO solo si ya pasó el último día a la hora de fin; al cambiar de espacio no debe chocar con otro horario ahí.
- **Efectos al editar:**
  - Pasa a CANCELADO → libera el espacio en la agenda, cancela todas las inscripciones activas y avisa.
  - Pasa a REPROGRAMADO o CAMBIO_UBICACION → avisa; las inscripciones siguen igual.
  - Sube el cupo y no ha empezado → entra la lista de espera en orden.
- **Eliminar:** borrado real, solo si no tiene agenda ni inscripciones; si no, se sugiere cancelarlo.
- **Detalle:**
  - Tarjeta del evento: foto, título, descripción, ID, estado, categoría y color, lugar, aire libre, cupo de capacidad, % mínimo (X de Y días), organizador y email.
  - Tarjeta de horario: fechas, días, horario, espacio; "Editar horario" o "Agregar horario".
  - Tarjeta de participación: lugares ocupados, en espera, constancias, solicitudes por revisar. Botones: Inscribir participante (si acepta), Ver inscripciones, Asistencia, QR del evento, Generar constancias (solo FINALIZADO).
  - Tarjeta de clima (solo al aire libre).

### Agenda
- **Lista:** ID, evento, espacio, fecha inicio, fecha fin, días de evento, hora inicio, hora fin, estado. Ver detalle, Editar, Eliminar.
- **6 búsquedas:** fecha exacta, rango de fechas, "en curso a las", "inicia entre horas", nombre del evento, espacio. Si el rango viene invertido, se intercambia.
- **Formulario:** evento (solo los propios sin horario y no cancelados/finalizados; fijo al editar), lugar (se precarga el del evento, se puede cambiar), fecha inicio/fin, hora inicio/fin, casilla de fines de semana (solo administrador), estado (solo al editar).
- **Detalle:** además lista cada día efectivo con su nombre, resaltando fines de semana.
- **Reglas:**
  1. Un evento tiene un solo horario.
  2. El horario se repite cada día entre las fechas.
  3. Sábados y domingos no cuentan (ni QR, ni asistencia, ni constancia) salvo autorización del administrador; sin ella no se puede iniciar ni terminar en fin de semana.
  4. Fin ≥ inicio; hora de fin > hora de inicio; no se agenda en fecha pasada (al editar se permite conservar la misma).
  5. Espacio activo, DISPONIBLE y con capacidad ≥ cupo.
  6. **Sin traslapes:** dos horarios OCUPADOS del mismo espacio chocan si comparten algún día efectivo y las horas se enciman.
  7. Cambiar el lugar en la agenda cambia el lugar del evento.
  8. Un evento cancelado o finalizado no puede OCUPAR un espacio.
  9. No se elimina el horario si hay inscritos o lista de espera.
- **Avisos:** cambio de fecha/hora → "Cambio de horario" y se rearma el recordatorio; cambio de lugar → "Cambio de lugar". Si estaba EN_RIESGO, pasa a CAMBIO_UBICACION (si cambió el lugar) o REPROGRAMADO.

---

## 9. Inscripciones y solicitudes

### Quién y cómo
- Estudiante: inscripción **directa**.
- Docente, invitado, organizador: **solicitud** (queda SOLICITADA y **no aparta lugar**).
- Organizador (sus eventos) o administrador: pueden **inscribir directamente** a cualquier participante.

### Reglas (en este orden, para inscribir, solicitar y aceptar)
1. El evento existe y no está CANCELADO ni FINALIZADO.
2. Tiene horario y **todavía no empieza**.
3. La persona está activa y es estudiante, docente, invitado u organizador.
4. El organizador no se inscribe a su propio evento.
5. Sin duplicados: no puede tener ya un registro activo (si se canceló o rechazó, puede volver).
6. **Sin choque de horario** con otro evento donde tenga un registro activo.

### Cupo y lista de espera
- Hay lugar si INSCRITOS < cupo → INSCRITO; si no → EN_LISTA_ESPERA.
- La fila se ordena por fecha de inscripción; la posición se calcula, no se guarda.
- Al aceptar una solicitud entra con la hora de aceptación (si no hay cupo, al final de la fila).
- Reinscribirse tras una baja lo manda al final.
- Si un INSCRITO se da de baja (o sube el cupo), entra el primero de la fila y se le avisa.
- Darse de baja solo si el registro está activo y el evento no ha empezado. La baja no borra: pasa a CANCELADO.
- Al comenzar el evento: las solicitudes sin revisar → RECHAZADA; la lista de espera → SIN_CUPO.

### Pantallas
- **Mis inscripciones:** evento, horario, fecha del registro, estado (con posición en espera o "Esperando respuesta del organizador"), botones **Mis QR** (si INSCRITO) y **Darme de baja / Cancelar solicitud** (con confirmación).
- **Inscripciones (organización):** ID, evento, participante, tipo, fecha, estado y posición; Ver evento, QR, Dar de baja. Buscar por evento o participante. Botón "Nueva inscripción".
- **Nueva inscripción:** elegir evento (solo los que aceptan) y **buscar** al participante por nombre, apellido o número de control (no hay lista completa). Cada resultado tiene botón "Inscribir" o la marca "Ya está registrado". El evento o el participante vienen fijos según desde dónde se llegó, y al terminar se regresa a ese lugar.
- **Inscripciones de un evento:** resumen y cuatro tablas: Solicitudes por revisar (Aceptar/Rechazar), Inscritos (numerados), Lista de espera (posición), y Cancelados/rechazados/sin cupo.
- **Solicitudes de inscripción:** todas las pendientes de sus eventos; Aceptar, o Rechazar con confirmación.
- **Participantes:** estudiantes, docentes e invitados activos (ID, nombre, control, correo, tipo, avisos sin leer); Ver panel, Inscribir; buscador.
- **Panel del participante:** datos, sus inscripciones, constancias y (solo para el administrador) sus notificaciones.

### Solicitud para ser organizador
- Pantalla "Quiero ser organizador": texto "¿Qué evento quieres organizar y por qué?" (obligatorio, 500) y tabla de mis solicitudes (fecha, motivo, estado, respuesta).
- Solo una PENDIENTE a la vez.
- Administrador: tabla de pendientes (Aceptar / Rechazar) e historial.
- Al aceptar, su rol cambia a ORGANIZADOR; **debe cerrar sesión y volver a entrar**. Si se rechaza, puede volver a enviar.

---

## 10. Códigos QR y asistencia

### Dos tipos de QR
**A) QR personal** (uno por inscripción y por día efectivo)
- Solo para INSCRITOS. Se generan al abrir la pantalla de QR.
- Código = SHA-256 de (inscripción + día + valor aleatorio). La imagen contiene `{URL_BASE}/asistencia/validar/{codigo}`.
- **Lo escanea el organizador o administrador** con su sesión (o teclea el código en "Registrar con código QR").
- Un solo uso; solo sirve su día; vence a la hora de fin.
- Pantalla: tarjeta por día ("Día 1 - fecha"), el de hoy resaltado, estado Usado / Pendiente / Vencido sin usar, código en texto y vencimiento.

**B) QR del evento** (el organizador lo proyecta)
- Uno por evento y día, calculado como SHA-256 de (evento + día + clave secreta); no se guarda.
- Contiene `{URL_BASE}/asistencia/registrarme/{idEvento}/{codigo}`.
- **Lo escanea el participante** con su sesión iniciada y registra SU asistencia (si no hay sesión, entra y regresa).
- Resultado: "Llevas X de Y días. Para tu constancia necesitas Z."

### Otras formas (organizador / administrador)
- **Registro rápido:** escribir el número de control o RFC y Enter (el cursor queda listo para el siguiente).
- **Pase de lista:** casillas, "seleccionar todos" y un botón para registrar a los marcados.

### Reglas para registrar
1. Inscripción en estado INSCRITO.
2. Evento no cancelado ni finalizado, con horario.
3. Hoy es un día efectivo del evento.
4. Desde **30 minutos antes** del inicio hasta la hora de fin.
5. **Una asistencia por persona por día.**
Registrar por cualquier vía deja usado el QR personal de ese día.

### Solo administrador
- Cambiar "asistió" Sí/No, eliminar un registro, y capturar un día pasado (se guarda con la hora de inicio de ese día; nunca días futuros).

### Pantallas
- **Asistencia del evento:** horario; indicadores "Hay evento / No hay evento / Asistencia abierta / cerrada"; mínimo para constancia; tabla de inscritos (días asistidos de total, "Cumple para constancia", asistió hoy, QR); tabla de registros de entrada (fecha, método, asistió, acciones del administrador). Los controles de registro solo aparecen con la asistencia abierta.
- **Asistencia (lista general):** ID, evento, participante, fecha y hora, método, asistió; buscar por evento o participante.
- **Mis asistencias / historial:** por evento (fechas, estado, días asistidos, mínimo y "Cumple") y cada entrada (día, hora, método, asistió).
- **Asistencia de alumnos:** buscador de estudiantes → "Ver asistencias".

---

## 11. Constancias

- Se generan **a mano**, con el botón del detalle de un evento FINALIZADO.
- Días mínimos = `ceil(totalDias * porcentaje / 100)`.
- Solo INSCRITOS que cumplan; una por persona y evento (el botón se puede repetir sin duplicar).
- Mensaje resultado: constancias nuevas, cuántos ya tienen y cuántos no llegaron.
- Folio `ITCH-{año}-{id con 5 dígitos}`; el PDF se guarda como `{folio}.pdf` y se regenera si se borra.
- **PDF** (carta horizontal, con marco): logos del TecNM e instituto, "TECNOLÓGICO NACIONAL DE MÉXICO", nombre del instituto, "otorga la presente CONSTANCIA a:", nombre, número de control/RFC, "por su participación en el evento «título», de la categoría X, realizado en LUGAR del ... al ..., de HH:MM a HH:MM horas, con asistencia a (su único día / los N días / X de los N días)", ciudad y fecha de emisión, línea de firma "Directora", folio.
- **Vista previa:** pantalla con el PDF embebido y botones Descargar y Regresar (la misma para reportes).
- Listas: general (folio, participante, evento, emisión, plantilla; buscar por folio, participante o evento) y "Mis constancias".

---

## 12. Notificaciones

Son **internas** (no se envían correos ni push). Campana y menú muestran el número sin leer. Tabla ordenada de la más nueva a la más vieja: fecha, para, título, mensaje, tipo, leída. Las no leídas van en negritas con la marca "Nueva". Acciones: Marcar leída, Marcar todas mis notificaciones como leídas, buscar por título (el administrador también por persona).

| Cuándo | Para | Título |
|---|---|---|
| Queda inscrito | participante | Inscripción confirmada (horario, lugar y % requerido) |
| Entra a lista de espera | participante | Estás en lista de espera (posición) |
| Envía solicitud | organizador del evento y todos los administradores | Nueva solicitud de inscripción |
| Envía solicitud | participante | Solicitud enviada |
| Se rechaza | participante | Solicitud rechazada |
| Evento empezó sin revisar la solicitud | participante | Solicitud sin revisar |
| Cancela su solicitud | participante | Solicitud cancelada |
| Baja de inscripción | participante | Inscripción cancelada |
| Se libera lugar | primero de la fila | ¡Se liberó un lugar! Ya estás dentro |
| Evento empezó y seguía en espera | participante | No alcanzaste cupo |
| Evento cancelado | todos los activos | Evento cancelado |
| Estado REPROGRAMADO | todos los activos | Evento reprogramado |
| Estado CAMBIO_UBICACION | todos los activos | Cambio de lugar |
| Cambia lugar en la agenda | inscritos y en espera | Cambio de lugar |
| Cambia fecha u hora | inscritos y en espera | Cambio de horario |
| Faltan menos de 24 h | inscritos (una vez) | Recordatorio: tu evento es hoy / mañana |
| Constancia generada | participante | Tu constancia está lista (folio) |
| Piden ser organizador | administradores | Solicitud para ser organizador |
| Aceptada | solicitante | Ya eres organizador |
| Rechazada | solicitante | Solicitud para ser organizador rechazada |
| Pronóstico con riesgo | organizador | Evento en riesgo por condiciones meteorológicas |
| Pronóstico mejora | organizador | El clima mejoró |

**Tareas automáticas:** el original no usa un programador; al abrir cualquier página revisa (a) eventos que ya empezaron (rechaza solicitudes y marca SIN_CUPO), (b) recordatorios de 24 h y (c) una vez al día el clima.

---

## 13. Clima

- Solo para eventos **al aire libre**.
- **Proyecto destino (proyectoTSPW):** sin microservicio. La aplicación consulta Open-Meteo directamente (`/forecast` con `daily`: `weather_code, temperature_2m_max, precipitation_probability_max, wind_speed_10m_max, wind_gusts_10m_max`, `timezone=auto`). Lugar de consulta: `app.clima.ciudad`, `app.clima.latitud`, `app.clima.longitud`. Pronóstico máximo hoy + 15 días.
- Se traduce el código WMO a texto (Despejado, Lluvia, Tormenta, etc.).
- **Riesgo (por día):** tormenta (código WMO ≥ 95) **o** probabilidad de lluvia ≥ 80% **o** viento máximo ≥ 50 km/h **o** ráfagas máximas ≥ 70 km/h.
- **Revisión automática:** cada hora se revisan los eventos al aire libre próximos; cada evento se consulta **una vez al día**.
- **Pantallas:** `/clima` (consultar un lugar y decidir sobre un evento) y `/clima/eventos` (Riesgo por evento: pronóstico de cada día de cada evento, con botones Consultar pronóstico y las decisiones).
- Al consultar se reemplaza el pronóstico guardado (solo días efectivos). Con riesgo, un evento PROGRAMADO, REPROGRAMADO o CAMBIO_UBICACION pasa a EN_RIESGO. Si mejora, EN_RIESGO vuelve a PROGRAMADO.
- **El sistema nunca cancela solo.** El organizador o administrador elige: **Mantener** (→ MANTENIDO), **Cambiar ubicación** o **Reprogramar** (abre la agenda), o **Cancelar** (con confirmación).
- Pantalla: una tarjeta por evento al aire libre con tabla del pronóstico, días de riesgo resaltados, fecha de consulta, botón "Consultar clima" y las 4 opciones.
- Si el microservicio no responde, se muestra un mensaje y el sistema sigue funcionando.

---

## 14. Reportes

- Filtros: tipo, desde y hasta (por defecto el mes actual), título del evento, categoría, y organizador (solo administrador). Entran los eventos con algún día en el rango; las asistencias se cuentan solo dentro del rango y solo las que dicen "asistió".
- Tipos y renglón de cada uno:
  1. **Asistencia por evento:** un renglón por evento (con fechas y organizador).
  2. **Participación por categoría:** por categoría (con número de eventos).
  3. **Eventos por estado:** un renglón por cada estado, aunque tenga 0.
  4. **Participación por tipo de usuario:** por rol.
- Columnas: Inscritos, Personas que asistieron, Asistencias registradas, Constancias; renglón TOTAL.
- 4 tarjetas de totales: personas distintas, asistencias, inscritos, constancias.
- Gráfica de barras: personas y asistencias (en "por estado", número de eventos).
- Botones: Buscar, Limpiar, **Guardar reporte** (guarda una copia fija de los datos), Vista previa del PDF.
- Lista de reportes guardados: ID, tipo, filtros, fecha, autor; Ver y PDF. No se editan ni borran.
- PDF carta horizontal: encabezado con logos, título, filtros, autor, totales, tabla y gráfica.

---

## 15. Administración de usuarios

- Tabla: foto, nombre, usuario, tipo, email, teléfono, último acceso, estatus.
- Acciones: **Editar / cambiar rol**, **Dar de baja** (con confirmación) o **Activar**. Buscar por nombre, apellidos o identificador.
- Formulario: nombre, apellidos, rol (con su descripción), identificador, email, teléfono, contraseña, foto; al editar muestra los datos de la cuenta.
- El administrador no puede darse de baja a sí mismo ni cambiar su propio rol.

---

## 16. Comportamiento común de la interfaz

- Mensajes de éxito y error arriba de la página, que se muestran una sola vez tras redirigir.
- Confirmación en ventana modal antes de borrar, dar de baja, rechazar o cancelar.
- El mismo formulario sirve para crear y editar; si hay error conserva lo escrito.
- Cada búsqueda es un campo con su botón; muestra "Resultados de la búsqueda: ..." y "Ver todos".
- Tablas vacías muestran un mensaje.
- Los campos que no se pueden cambiar se muestran bloqueados.
- Fechas `dd/MM/yyyy`, horas de 24 h.
- Diseño adaptable a celular.
- Archivos subidos con nombre único; al reemplazar se borra el anterior.

---

## 17. Detalles del original que conviene decidir antes de copiar

1. **Un usuario dado de baja puede reactivarse solo** registrándose con el mismo número de control o RFC: eso anula el bloqueo, y quien conozca ese número hereda su historial. Recomendado: que solo el administrador reactive.
2. Aceptar, rechazar, eliminar, dar de baja y decidir sobre el clima son enlaces GET. Recomendado: POST/DELETE con protección CSRF.
3. Las tareas automáticas dependen de que alguien abra una página. Recomendado: tarea programada.
4. Cambiar el espacio desde "Editar evento" **no avisa** a los inscritos (salvo que además se cambie el estado a CAMBIO_UBICACION); desde la agenda sí avisa.
5. El texto de Participantes dice "todavía no hay inicio de sesión": está desactualizado, no copiarlo.
6. **Resuelto en proyectoTSPW:** la barra lateral muestra todas las secciones a todos; el servidor valida cada ruta y muestra "No tienes el rol requerido". Pendientes de la sección 6.1 marcados con ⚠.
7. **Resuelto en proyectoTSPW:** la URL base de los QR es `app.base-url` (por defecto `http://localhost:8080`, y se cambia con `APP_BASE_URL`). Ya no apunta al microservicio, que no existe en el destino.
8. **Resuelto en proyectoTSPW:** la contraseña de la base de datos se toma de la variable `MYSQL_PASSWORD` (en `config/application.properties`, que no se sube al repositorio). La clave del QR del evento se toma de `app.qr.secreto` y todavía tiene un valor por defecto en el código: hay que definirla.
9. **Resuelto en proyectoTSPW:** el administrador ya no entra a "Mis inscripciones", "Mis QR" ni "Mis constancias" (regla de ruta en SecurityConfig). En el original cualquier cuenta autenticada podía entrar.

10. **Según el documento de matriz:** el ORGANIZADOR asigna eventos disponibles a estudiantes, invitados y docentes, sin traslape de fechas. **Pendiente de confirmar:** el documento no dice si "eventos disponibles" son todos o solo los suyos. El resto de esta especificación dice "sus eventos" (secciones 2, 6 y 19); hay que escoger una de las dos.
11. **Según el documento de matriz:** el registro asigna ESTUDIANTE si el número de control tiene 8 dígitos, e INVITADO si el campo está vacío o tiene otro formato. **Pendiente de confirmar:** el documento no dice qué identificador usa el INVITADO; aquí se mantiene el RFC de 13 caracteres.
12. **Según el documento de matriz:** el ESTUDIANTE no escanea. Su entrada la valida el staff escaneando su pase QR o registrándola a mano. **Pendiente de confirmar:** el documento no menciona el QR del evento que escanea el participante (sección 10, tipo B). Hay que decidir si se elimina.
13. **Según el documento de matriz:** el DOCENTE puede filtrar asistencias de cualquier tipo de participante (estudiante, invitado o docente), por evento, nombre, número de control y fechas. **Pendiente de confirmar:** esto da al docente acceso a la asistencia de otros docentes e invitados, que la sección 6.1 hoy le niega.
14. **Según el documento de matriz:** el obtener el pase QR es opcional para ADMINISTRADOR y ORGANIZADOR. Se puede habilitar. **Pendiente:** la matriz 6.1 y las rutas de `SecurityConfig` que bloquean "Mis QR" para el administrador hay que cambiarlas si se confirma.
15. **Según el documento de matriz:** el ESTUDIANTE no tiene acceso a paneles de staff. Pedir ser ORGANIZADOR no es un panel, así que la solicitud se mantiene. El documento no la menciona.

## 18. Lo que NO existe en el original (no inventarlo sin pedirlo)

Recuperación o cambio de contraseña por el usuario · edición del propio perfil · verificación de correo · envío de correos o notificaciones push · pagos · comentarios o calificaciones · buscador en la página de inicio · borrado de constancias o reportes · API pública.

## 19. Lista de verificación

- [ ] Registro de estudiante e invitado, login y bloqueo de cuentas dadas de baja
- [ ] Los 5 roles con sus permisos validados en el servidor
- [ ] El organizador solo toca sus eventos
- [ ] Categorías, espacios, eventos y agenda sin traslapes ni fines de semana no autorizados
- [ ] Inscripción directa, solicitudes, cupo, lista de espera y choques de horario
- [ ] Solicitud para ser organizador
- [ ] Los dos tipos de QR, registro rápido, pase de lista y ventana de 30 minutos
- [ ] Constancias solo con evento FINALIZADO y % cumplido
- [ ] Las 22 notificaciones y el contador de la campana
- [ ] Clima con las 4 decisiones
- [ ] 4 reportes con gráfica y PDF
- [ ] El diseño y los colores del proyecto destino se conservaron

---

## 20. Rutas del proyecto destino (proyectoTSPW)

Prefijos por controlador. Las reglas de acceso de cada ruta están en la sección 6.1.

| Prefijo | Controlador | Rutas principales |
|---|---|---|
| `/` , `/login`, `/registro`, `/cambiar-password`, `/acceso-denegado` | HomeController, AuthController | Inicio, ingresar, registrarse, cambiar contraseña |
| `/publico` | PublicoController | `/publico/eventos` (eventos sin sesión) |
| `/evento` | EventoController | listar, buscar, crear, editar, detalle, eliminar |
| `/agenda` | AgendaController | listar, crear, editar, detalle, eliminar, buscar |
| `/espacio`, `/categoria` | EspacioController, CategoriaController | listar, crear, editar, detalle, eliminar, buscar |
| `/usuario` | UsuarioWebController | listar, nuevo, editar, guardar, estatus, eliminar |
| `/inscripcion` | InscripcionWebController | `/mias`, `/cancelarmia/{id}`, `/listar`, `/evento/{id}`, `/crear`, `/guardar`, `/aceptar/{id}`, `/rechazar/{id}`, `/cancelar/{id}` |
| `/solicitud` | SolicitudWebController | `/nueva`, `/enviar`, `/listar` |
| `/solicitudorganizador` | SolicitudOrganizadorWebController | `/nueva`, `/enviar`, `/listar`, `/aceptar/{id}`, `/rechazar/{id}` |
| `/participante` | ParticipanteWebController | `/listar`, `/panel/{id}` |
| `/asistencia` | AsistenciaWebController | `/mias`, `/dias`, `/rapido`, `/lista`, `/cambiar/{id}`, `/eliminar/{id}`, `/validar/{codigo}`, `/listar` |
| `/asistencia/registrarme/{idEvento}/{codigo}` | QrEventoController | escanear el QR del evento |
| `/qr/evento/{id}` | QrEventoController | QR del evento para proyectar |
| `/codigoqr` | CodigoQRWebController | `/listar`, `/mios`, `/inscripcion/{id}`, `/validar` |
| `/constancia` | ConstanciaWebController | `/listar`, `/mias`, `/generar-evento`, `/vista/{id}`, `/descargar/{id}` |
| `/notificacion` | NotificacionWebController | `/listar`, `/enviar`, `/guardar`, `/marcartodas`, `/leer/{id}` |
| `/clima` | ClimaWebController | consultar un lugar, `/lugares`, `/accion` (decidir) |
| `/clima/eventos` | RiesgoEventoWebController | Riesgo por evento (lista), `/consultar` (pedir pronóstico) |
| `/reporte` | ReporteWebController | `/vista-previa`, `/generar`, `/listar`, `/ver/{id}`, `/pdf/{id}`, `/vista-pdf`, `/pdf-previa` |
| `/docente` | DocenteWebController | `/estudiantes`, `/historial/{id}` |

Las rutas del original que no aparecen aquí no existen en el destino. Por ejemplo, el prefijo `/mi/**` del original se reparte en `/inscripcion/mias`, `/codigoqr/mios` y `/constancia/mias`.
