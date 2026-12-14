# EventoITCH

Sistema web para gestionar los eventos de un instituto tecnológico: publicación, agenda, inscripciones con cupo y lista de espera, asistencia con código QR, constancias en PDF, notificaciones, clima y reportes.

Proyecto de la materia Temas Selectos de Programación Web.

## Dos versiones

| Versión | Carpeta | Interfaz | Puerto |
|---|---|---|---|
| Aplicación única | raíz del repositorio | Páginas con Thymeleaf | 8080 |
| Microservicios | `microservicios/` | API REST y página web en el Gateway | 8090 |

Las dos son independientes y usan bases de datos distintas. La versión de microservicios no necesariamente incluye todas las funciones de la aplicación única.

La descripción de las reglas de negocio está en [documentacion/ESPECIFICACION_FUNCIONAL.md](documentacion/ESPECIFICACION_FUNCIONAL.md).

## Tecnologías

- Java 25 y Spring Boot 4.1
- Spring Security y Spring Data JPA
- Spring Cloud (Eureka y Gateway) en los microservicios
- MySQL 8
- Docker Compose
- [Open-Meteo](https://open-meteo.com/) para el clima (no requiere llave)

## Requisitos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) para ejecutar cualquiera de las dos versiones
- JDK 25, solo para ejecutar o probar sin Docker

## Aplicación única

1. Copia `.env.example` como `.env` y escribe al menos `MYSQL_PASSWORD` y `ADMIN_PASSWORD`.
2. Levanta el sistema:

   ```bash
   docker compose up -d --build
   ```

3. Abre http://localhost:8080

Para detenerlo: `docker compose down` (los datos se conservan).

### Cuentas iniciales

El repositorio no incluye contraseñas. Las defines tú y las cuentas se crean al arrancar:

| Usuario | Variable con su contraseña | Rol |
|---|---|---|
| `admin` | `ADMIN_PASSWORD` | Administrador |
| `organizador` | `DEMO_PASSWORD` | Organizador |
| `docente` | `DEMO_PASSWORD` | Docente |
| `estudiante` | `DEMO_PASSWORD` | Estudiante |

Si una variable queda vacía, sus cuentas no se crean. Cambiarla después no modifica las cuentas que ya existen.

### Sin Docker

Necesitas MySQL en tu equipo con una base llamada `tspproyecto`. Copia `config/application-example.properties` como `config/application.properties`, pon tus valores y ejecuta:

```bash
./mvnw spring-boot:run
```

## Microservicios

| Servicio | Función |
|---|---|
| `eureka-server` | Registro de servicios |
| `api-gateway` | Punto de entrada y página web |
| `ms-usuarios` | Registro, inicio de sesión (JWT) y usuarios |
| `ms-eventos` | Eventos, categorías, espacios y clima |
| `ms-inscripciones` | Inscripciones, asistencia y constancias |

1. Entra a la carpeta y copia `.env.example` como `.env`:

   ```bash
   cd microservicios
   ```

2. Llena todas las contraseñas. `JWT_SECRET` debe tener 32 caracteres o más.
3. Levanta el sistema:

   ```bash
   docker compose up -d --build
   ```

4. Abre http://localhost:8090. El panel de Eureka está en http://localhost:8761

El administrador es el usuario `admin`, con la contraseña que pusiste en `ADMIN_PASSWORD`. Los servicios pueden tardar un poco en registrarse después de arrancar.

Para cargar datos de ejemplo (PowerShell, con el sistema levantado):

```powershell
powershell -ExecutionPolicy Bypass -File cargar-datos.ps1
```

## Pruebas

Aplicación única (pruebas unitarias), desde la raíz:

```bash
./mvnw test
```

Microservicios (pruebas de la API), desde `microservicios/`, con Python 3 y el sistema levantado **sobre una base limpia**:

```bash
python postman/pruebas.py
```

El script también regenera `postman/resultados.json` y la colección de Postman `postman/EventosITCH.postman_collection.json`.

> Para empezar con una base limpia se usa `docker compose down -v`, que **borra todos los datos** guardados.

## Licencia

El código del proyecto se publica bajo la [licencia MIT](LICENSE). La plantilla web y las librerías de terceros incluidas conservan sus propias licencias.
