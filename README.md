# JPGym

Aplicación web para gestionar las clases dirigidas de un gimnasio. Los socios se registran, consultan el horario y solicitan plaza en una clase. El administrador gestiona clases, instructores y usuarios, y aprueba o rechaza cada solicitud. La aplicación avisa por correo en cada paso y envía un recordatorio el día antes de la clase.

Proyecto académico desarrollado en la Universidad de Cádiz (convocatoria de septiembre de 2024) con Java 17, Spring Boot y Vaadin, y desplegado en AWS Elastic Beanstalk.

<!--
CAPTURAS: añade aquí 3 o 4 imágenes guardadas en docs/img/ y descomenta el bloque.

## Capturas

| Clases disponibles | Peticiones de reserva (admin) |
| --- | --- |
| ![Listado de clases](docs/img/clases.png) | ![Peticiones](docs/img/peticiones.png) |
-->

## Funcionalidades

**Socios**

- Registro con validación de datos y contraseña cifrada con BCrypt.
- Activación de la cuenta mediante un código enviado por correo. Una cuenta sin activar no puede iniciar sesión.
- Consulta de clases con instructor, horario y ocupación (plazas confirmadas sobre el aforo).
- Solicitud de reserva de una clase. La aplicación impide pedir dos veces la misma clase.
- Vista "Mis clases" con el estado de cada reserva.
- Listado de instructores.

**Administrador**

- Bandeja de peticiones para confirmar o cancelar reservas pendientes, con control de aforo al confirmar.
- Alta, edición y baja de clases (nombre, descripción, fecha y hora, aforo e instructor).
- Alta, edición y baja de instructores.
- Edición y baja de usuarios.

**Procesos automáticos**

- Correo al socio cuando su petición se confirma o se cancela.
- Recordatorio por correo para las reservas confirmadas cuya clase empieza en las próximas 24 horas. Una tarea programada revisa las reservas cada minuto y marca cada recordatorio como enviado para no repetirlo.

## Ciclo de vida de una reserva

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: el socio solicita plaza
    PENDIENTE --> CONFIRMADA: el administrador confirma y queda aforo
    PENDIENTE --> CANCELADA: el administrador cancela
    CONFIRMADA --> [*]: recordatorio 24 h antes de la clase
    CANCELADA --> [*]
```

## Tecnologías

| Capa | Tecnología |
| --- | --- |
| Lenguaje | Java 17 |
| Backend | Spring Boot 3.2 (Web, Data JPA, Security, Mail, Validation, Scheduling) |
| Interfaz | Vaadin Flow 24, con las vistas escritas en Java |
| Persistencia | Hibernate y MySQL 8 |
| Seguridad | Spring Security con roles `USER` y `ADMIN`, contraseñas con BCrypt |
| Correo | JavaMailSender sobre SMTP de Gmail |
| Pruebas | JUnit 5, Mockito, H2, Cucumber y Selenium |
| Despliegue | AWS Elastic Beanstalk con base de datos en RDS |

## Arquitectura

La aplicación sigue una arquitectura en capas. Las vistas de Vaadin solo hablan con los servicios, y los servicios acceden a los datos a través de repositorios de Spring Data.

```mermaid
flowchart LR
    N[Navegador] --> V[Vistas Vaadin]
    N --> R[API REST de usuarios]
    V --> S[Servicios]
    R --> S
    T[Tarea programada] --> S
    S --> P[Repositorios Spring Data JPA]
    P --> D[(MySQL)]
    S --> E[EmailService]
    E --> G[SMTP]
```

El envío de correo está detrás de la interfaz `EmailService`. En ejecución se usa `EmailRealService` y en las pruebas una implementación falsa que no envía nada.

### Modelo de datos

```mermaid
erDiagram
    USER ||--o{ RESERVATION : solicita
    CLASS ||--o{ RESERVATION : recibe
    INSTRUCTOR ||--o{ CLASS : imparte

    USER {
        uuid id PK
        string nombre
        string email UK
        string password
        boolean active
        string register_code
    }
    INSTRUCTOR {
        long id PK
        string name
    }
    CLASS {
        long id PK
        string name
        string description
        datetime schedule
        int capacity
        long instructor_id FK
    }
    RESERVATION {
        long id PK
        uuid user_id FK
        long class_id FK
        datetime reservation_time
        string status
        boolean reminder_sent
    }
```

Diagramas de diseño originales:

- [Modelo C4, nivel de contexto](https://drive.google.com/file/d/1z_4QHCHrv77vFeHT9UBoz2o6SM0xGLXa/view?usp=drive_link)
- [Modelo C4, nivel de contenedores](https://drive.google.com/file/d/16LA_zN-_rNdSSEbSmiFh6mL4QQKtsKNy/view?usp=drive_link)
- [Modelo de clases](https://drive.google.com/file/d/1DhbwmeCheAk52EZb83UAN1lhjuDVrgb2/view?usp=sharing)

### Rutas

| Ruta | Vista | Acceso |
| --- | --- | --- |
| `/login` | Inicio de sesión | Público |
| `/register` | Registro | Público |
| `/useractivation` | Activación de cuenta | Público |
| `/` | Inicio | Usuario autenticado |
| `/classes` | Clases y reserva | Usuario autenticado |
| `/user/reservations` | Mis clases | Usuario autenticado |
| `/instructors` | Instructores | Usuario autenticado |
| `/admin/requests` | Peticiones de reserva | Administrador |
| `/admin/classes` | Gestión de clases | Administrador |
| `/admin/instructors` | Gestión de instructores | Administrador |
| `/admin/users` | Gestión de usuarios | Administrador |

También hay una API REST mínima de usuarios en `/api/users` (listado de usuarios activos, consulta por identificador y alta).

## Puesta en marcha

### Requisitos

- JDK 17 o superior
- MySQL 8
- Una cuenta SMTP para el envío de correos (opcional en local)

Maven no hace falta porque el repositorio incluye el wrapper. Vaadin descarga Node.js por su cuenta si no lo encuentra instalado.

### 1. Base de datos

```bash
mysql -u root -p -e "CREATE DATABASE jpgym"
```

Las tablas se crean solas en el primer arranque.

### 2. Configuración

La aplicación lee sus credenciales de variables de entorno:

| Variable | Descripción | Valor por defecto |
| --- | --- | --- |
| `DB_URL` | URL JDBC de la base de datos | `jdbc:mysql://localhost:3306/jpgym` |
| `DB_USERNAME` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacío |
| `MAIL_USERNAME` | Cuenta de Gmail que envía los correos | vacío |
| `MAIL_PASSWORD` | Contraseña de aplicación de esa cuenta | vacío |
| `APP_URL` | URL pública, usada en el enlace de activación | `http://localhost:8080/` |

Sin `MAIL_USERNAME` y `MAIL_PASSWORD` la aplicación arranca igual, pero no envía correos y los usuarios nuevos no reciben su código de activación.

### 3. Arranque

```bash
export DB_PASSWORD=tu_contraseña
./mvnw spring-boot:run
```

En Windows se usa `mvnw.cmd`. La aplicación queda disponible en http://localhost:8080.

En el primer arranque, con la base de datos vacía, se crea un usuario administrador ya activado con nombre `admin` y contraseña `admin`. Sirve para probar en local y hay que cambiarlo antes de exponer la aplicación.

## Pruebas

```bash
./mvnw test
```

- Pruebas unitarias de la entidad `User`.
- Pruebas del repositorio de usuarios sobre H2 en memoria.
- Pruebas del servicio de usuarios y del controlador REST con Mockito. Levantan el contexto completo de Spring, así que necesitan MySQL accesible.
- Un escenario de aceptación en Gherkin para el registro y la activación, pensado para ejecutarse con Cucumber y Selenium sobre Chrome.

## Despliegue

Para generar el paquete de producción:

```bash
./mvnw clean package -Pproduction
java -jar target/jpgym-1.0-SNAPSHOT.jar --spring.profiles.active=prod
```

El perfil `prod` escucha en el puerto 5000 y toma la conexión a la base de datos de las variables que inyecta Elastic Beanstalk al asociar una instancia de RDS: `rds_hostname`, `rds_port`, `rds_db_name`, `rds_username` y `rds_password`.

## Estructura del proyecto

```
src/main/java/com/example/application
├── Application.java              Punto de entrada
├── SecurityConfiguration.java    Spring Security y vista de login
├── DatabasePopulator.java        Crea el administrador inicial
├── MainLayout.java               Menú lateral y cabecera
├── *View.java                    Vistas de socio y de administrador
├── Controllers/                  API REST de usuarios
├── data/                         Entidades JPA
├── repository/                   Repositorios Spring Data
└── service/                      Lógica de negocio, correo y tarea programada
```

## Limitaciones conocidas

- El aforo se comprueba contra las reservas confirmadas, de modo que una clase puede acumular más peticiones pendientes que plazas.
- Una reserva cancelada impide volver a solicitar la misma clase.
- Las pruebas cubren el registro y la activación de usuarios. La lógica de reservas no tiene pruebas automáticas y el escenario de aceptación no está actualizado a la interfaz actual.
- En la API REST, la modificación y el borrado de usuarios están sin implementar.

## Autor

Juan Pedro Romero Rodríguez

## Licencia

Código liberado al dominio público bajo [The Unlicense](LICENSE.md).
