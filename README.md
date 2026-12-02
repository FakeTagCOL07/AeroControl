# AeroControl — Sistema de Gestión de Aero-Operaciones

Aplicación web académica para coordinar vuelos, tripulaciones, licencias, horas de vuelo, condiciones meteorológicas, despacho y notificaciones. El proyecto existente se conserva y se ejecuta con Java 21, Spring Boot 3.3.5, Spring MVC, Thymeleaf, Spring Data JPA, MySQL y Chart.js 4.4.3.

## 1. Tecnologías

- Java 21 y Maven.
- Spring Boot 3.3.5: Web/MVC, Thymeleaf, Validation, Data JPA y Mail.
- MySQL 8 y Hibernate.
- BCrypt mediante `spring-security-crypto` (sin migrar el esquema de autenticación basado en sesión e interceptor).
- Bootstrap 5.3.3, Bootstrap Icons, JavaScript, CSS3 y Chart.js 4.4.3.
- Leaflet para radar/mapa.

## 2. Requisitos previos

- JDK 21.
- Maven 3.8+ (o Maven integrado en Spring Tools for Eclipse).
- MySQL 8.
- Navegador moderno con JavaScript habilitado.

## 3. Preparar MySQL y variables de entorno

1. Crear una base de datos MySQL vacía o importar `database/aerocontrol.sql`.
2. Copiar `.env.example` como referencia; Spring Boot **no carga archivos `.env` automáticamente**. Exportar sus variables en la terminal o declararlas en *Run Configurations → Environment* de Spring Tools for Eclipse.
3. Configurar como mínimo:

| Variable | Uso |
|---|---|
| `DB_URL` | URL JDBC de MySQL. Por defecto apunta a `localhost:3306/aerocontrol`. |
| `DB_USERNAME` | Usuario MySQL. |
| `DB_PASSWORD` | Contraseña MySQL. |
| `AEROCONTROL_DEMO_PASSWORD` | Contraseña inicial de cuentas demo; obligatoria solo si `usuarios` está vacía. |
| `AEROCONTROL_DEMO_DATOS_EXTRA` | `true` para sembrar vuelos, licencias, horas y reportes de demostración; por defecto `false`. |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Credenciales SMTP opcionales. |
| `AEROCONTROL_RECUPERACION_MOSTRAR_ENLACE` | `true` solo en pruebas locales para mostrar el enlace cuando SMTP no esté configurado; por defecto `false`. |
| `AEROCONTROL_CONTACTO_TELEFONO` | Teléfono institucional opcional para el footer. |

No guardar secretos en `application.properties`, `.env.example` ni en el repositorio. Las variables deben configurarse en el entorno de ejecución. La aplicación usa `spring.jpa.hibernate.ddl-auto=update`; para una entrega productiva se recomienda gestionar cambios de esquema mediante migraciones revisadas y respaldos.

### Primera inicialización

`DataInitializer` crea los cinco perfiles y aeropuertos cuando las tablas correspondientes están vacías. Para inicializar una base nueva, definir `AEROCONTROL_DEMO_PASSWORD` con una contraseña propia que cumpla la política del sistema. No existe una contraseña demo fija embebida en el código. Los usuarios ya existentes no se sobrescriben. Los vuelos/licencias/horas de demostración solo se insertan si se activa expresamente `AEROCONTROL_DEMO_DATOS_EXTRA=true`; por defecto no se generan métricas ficticias.

## 4. Ejecución

### Terminal

```bash
mvn clean test
mvn spring-boot:run
```

### Spring Tools for Eclipse

1. `File → Import → Maven → Existing Maven Projects`.
2. Seleccionar la carpeta del proyecto que contiene `pom.xml`.
3. Configurar las variables de entorno de la sección anterior en `Run Configurations`.
4. Ejecutar `AeroControlApplication.java` con `Run As → Spring Boot App`.
5. Abrir `http://localhost:8080/`.

## 5. Landing y rutas

La ruta pública `/` presenta la landing de AeroControl. Incluye presentación del sistema, características, cinco perfiles, flujo operativo, indicadores derivados de la base de datos, gráficas y acceso al login. Los contadores y gráficas no fabrican cifras: cuando no hay datos, muestran valores vacíos/cero identificados.

Rutas públicas: `/`, `/login`, `/registro`, `/recuperar`, `/restablecer`, recursos estáticos y `/error`.

Rutas privadas: `/dashboard`, `/perfil`, `/notificaciones`, `/seguimiento` y las áreas de administración, planificación, licencias y despacho. Los prefijos `/admin/**`, `/planificador/**`, `/licencias/**`, `/despacho/**` y `/piloto/**` se controlan por `AuthInterceptor`. Las API `/api/**` también exigen sesión; calendario y mapa aplican además restricciones de rol.

## 6. Roles

| Rol | Responsabilidad principal |
|---|---|
| Administrador | Usuarios, roles, aprobación de registros y auditoría. |
| Planificador de Rutas | Vuelos, aeropuertos, horarios, requerimientos y asignaciones. |
| Gestor de Licencias | Licencias médicas/técnicas, validación y horas acumuladas. |
| Despachador de Vuelo | Reportes meteorológicos, checklist y check-in operativo. |
| Piloto / Tripulante | Itinerario propio, notificaciones, licencias y horas personales. |

El registro público no permite solicitar el rol Administrador y las cuentas nuevas quedan inactivas hasta su aprobación.

### Seguridad y alcance de sesión

- Contraseñas almacenadas con BCrypt; recuperación con token aleatorio, hash SHA-256 y vencimiento de 30 minutos.
- `AuthInterceptor` verifica sesión y rol, y revalida usuario activo/rol contra MySQL cada 30 segundos.
- La sesión expira tras 30 minutos de inactividad; el login rota el identificador y el logout invalida la sesión.
- Cookie de sesión HttpOnly y SameSite=Lax; activar `SESSION_COOKIE_SECURE=true` detrás de HTTPS.
- El dashboard, la vista de seguimiento y el radar del piloto solo exponen vuelos en los que está asignado.
- Calendario reservado al planificador; las API de calendario y radar aplican permisos adicionales.
- Pendiente antes de producción: protección CSRF con token y limitación de intentos de autenticación.

## 7. Flujo funcional

1. El planificador crea un vuelo y define requerimientos de tripulación.
2. Asigna tripulantes; el sistema verifica habilitación, licencias y horas conforme a las reglas configuradas.
3. El planificador envía el vuelo a validación cuando la tripulación está completa.
4. El despachador registra reportes para origen y destino. La visibilidad mínima y el viento máximo son configurables.
5. El check-in solo se aprueba si la tripulación está completa, sus licencias y horas cumplen y ambos aeropuertos tienen reportes meteorológicos aptos.
6. Se actualiza el estado, se registra auditoría y se generan notificaciones internas; el correo se intenta cuando SMTP está configurado.

## 8. Gráficas

- Dashboard: contenedor de dibujo controlado de 320 px en escritorio (280 px en móvil), independiente del encabezado de tarjeta.
- Landing: área de dibujo de 260 px en escritorio (240 px en móvil).
- Chart.js 4.4.3, `responsive: true`, `maintainAspectRatio: false`; los gráficos mixtos declaran un tipo base `bar` y mantienen el tipo específico de cada dataset.
- Los filtros día/semana/mes actualizan las instancias existentes; no se reconstruyen en cada actualización.

## 9. Correo y recuperación de contraseña

Las notificaciones internas se persisten independientemente del resultado SMTP. El correo se envía solo si `MAIL_USERNAME` y `MAIL_PASSWORD` son válidos. La recuperación genera un token aleatorio, almacena su hash SHA-256 y limita su validez a 30 minutos; el enlace en pantalla debe permanecer desactivado fuera de desarrollo.

## 10. Pruebas

Ejecutar `mvn test`. Las pruebas unitarias añadidas cubren límites de aptitud meteorológica y autorización de los endpoints de calendario/mapa. La prueba no requiere conexión MySQL. La integración completa, persistencia, navegación real y renderizado responsive requieren ejecutar el proyecto con MySQL y probarlo en navegador; no se consideran verificadas por la mera compilación.

## 11. Matriz de trazabilidad de historias

El código fuente identifica expresamente HU-01 a HU-10. El archivo de planteamiento académico con las once historias no venía incluido en el ZIP, por lo que no es correcto inventar el enunciado de HU-11. La matriz refleja lo que puede trazarse desde el código recibido:

| Historia | Implementación localizada | Prueba/estado de verificación |
|---|---|---|
| HU-01 — Autenticación | `AuthController`, `UsuarioService`, `AuthInterceptor`, `UsuarioSesion` | BCrypt y sesión identificados en código; requiere prueba de integración. |
| HU-02 — Administración y auditoría | `AdminController`, `UsuarioService`, `AuditoriaService` | CRUD de usuarios, roles, estados y registro de auditoría presentes; requiere integración. |
| HU-03 — Gestión de vuelos | `PlanificadorController`, `VueloService`, `VueloRepository` | Crear/editar/cancelar/eliminar y UTC/local localizados; requiere persistencia. |
| HU-04 — Tripulación | `TripulacionService`, `PlanificadorController` | Requerimientos, asignaciones y completitud localizados; requiere escenarios de integración. |
| HU-05 — Licencias | `LicenciasController`, `LicenciaService`, `CumplimientoService` | Registro, validación, revocación y vencimientos localizados; requiere pruebas de servicio. |
| HU-06 — Horas de vuelo | `LicenciaService`, `CumplimientoService` | Acumulados y límites configurables localizados; requiere pruebas de límites temporales. |
| HU-07 — Meteorología | `ClimaService`, `ClimaCentroController` | Umbrales y bloqueo/desbloqueo localizados; prueba unitaria de umbrales añadida. |
| HU-08 — Check-in operativo | `DespachoService`, `DespachoController` | Validación previa a aprobación localizada; requiere pruebas de integración de aprobación. |
| HU-09 — Notificaciones | `NotificacionService`, `CorreoService`, `CorreoAsyncService`, `NotificacionesController` | Persistencia y envío condicionado a SMTP localizados; requiere servidor SMTP de prueba. |
| HU-10 — Itinerario del piloto | `PilotoController`, `PilotoService`, `PerfilController` | Consultas personales localizadas; requiere pruebas de autorización y datos. |
| HU-11 — No identificable | El ZIP no contiene el documento de planteamiento ni una referencia HU-11 en el código. | Pendiente: recuperar el enunciado original y vincularlo con su implementación y prueba. |

## 12. Estado y limitaciones conocidas de esta revisión

- Se conservó la arquitectura MVC/servicio/repositorio y el mecanismo de sesión existente.
- La landing pública ya existía; se perfeccionó en lugar de duplicarla.
- Se corrigió el layout de canvas y el tipo base de gráficas mixtas.
- Se retiraron credenciales MySQL expuestas de `application.properties`. Si esas credenciales fueron compartidas fuera del repositorio, deben rotarse en el proveedor MySQL.
- Se retiró la contraseña demo fija y se exige configurarla por variable de entorno para inicializar una base vacía.
- La ruta pública no muestra cifras ficticias cuando no hay registros.
- Se añadieron controles de rol a los endpoints de calendario y radar para evitar exponer el conjunto de vuelos a perfiles que no necesitan esa vista.
- No se ejecutaron Maven, pruebas ni conexión a MySQL en el entorno de revisión si Maven/servicio de base de datos no están disponibles. No se declara la aplicación como compilada o desplegada hasta ejecutar esos pasos.
- La revisión visual final en navegadores/dispositivos y la verificación de SMTP quedan pendientes de entorno de ejecución.
