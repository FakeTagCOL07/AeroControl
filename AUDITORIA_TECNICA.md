# Auditoría técnica — AeroControl v2

Fecha de revisión: 1 de diciembre de 2026. Fuente revisada: `AeroControl_v2.zip`.

## Diagnóstico de arquitectura

El proyecto no estaba vacío ni requería reconstrucción. Contiene una aplicación Spring Boot 3.3.5 / Java 21 con MVC y Thymeleaf, servicios de negocio, repositorios Spring Data JPA, entidades para vuelos/usuarios/licencias/clima/check-in/notificaciones/auditoría, control de sesión propio mediante `AuthInterceptor`, MySQL y recursos frontend separados.

La landing pública ya existía en `/` mediante `MainController` y `landing.html`; se mejoró esa misma página.

## Hallazgos priorizados

| Prioridad | Hallazgo | Acción aplicada / situación |
|---|---|---|
| Crítica | `application.properties` incluía URL, usuario y contraseña de una base MySQL remota. | Retirados y sustituidos por `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; añadido `.env.example`. Rotar las credenciales expuestas en el proveedor. |
| Alta | Las gráficas del dashboard no tenían un wrapper con altura independiente y el helper podía construir configuraciones mixtas sin `type` base. | Wrapper `.chart-canvas-wrap`, área dashboard 320px, responsive y tipo base `bar`; se conserva el tipo por dataset. |
| Alta | El dashboard del piloto y el seguimiento podían incluir vuelos de otros tripulantes. | Filtrado de resumen, vista de seguimiento y radar por asignaciones del piloto; calendario restringido al planificador. |
| Alta | El identificador de sesión no se rotaba al autenticar y el cierre solo quitaba atributos. | Login rota la sesión; logout invalida la sesión completa. Cookie HttpOnly/SameSite y timeout 30m configurados. |
| Alta | Existía una contraseña demo fija en el inicializador y también se rellenaba automáticamente en el navegador. | Eliminada; la semilla requiere `AEROCONTROL_DEMO_PASSWORD`. Los chips del login solo completan el correo. |
| Media | El inicializador insertaba vuelos/licencias de demostración por defecto. | La semilla demo completa solo se activa con `AEROCONTROL_DEMO_DATOS_EXTRA=true`. |
| Media | La landing sustituía estadísticas vacías por cantidades de demostración. | Eliminados los valores sintéticos; muestra ceros/estado vacío y cifras derivadas de datos existentes. |
| Media | La landing no tenía una sección explícita del flujo operativo y solo mostraba cuatro tarjetas de capacidades. | Añadidos ocho elementos de capacidades y el flujo de seis pasos, manteniendo el diseño existente. |
| Media | Los endpoints autenticados de calendario/mapa no aplicaban permisos propios por endpoint. | Calendario limitado al planificador; mapa limitado a perfiles operativos y filtra los vuelos propios del piloto. |
| Pendiente | No hay protección CSRF basada en token ni limitación de intentos de autenticación visible en el proyecto. | No se introdujo una dependencia de seguridad nueva ni se alteró el mecanismo de autenticación; requiere endurecimiento antes de producción. |
| Pendiente | `ddl-auto=update` permanece habilitado y no hay migraciones versionadas. | No se ejecutó ninguna operación destructiva; preparar Flyway/Liquibase y backups antes de producción. |
| Pendiente | El documento de planteamiento con once historias no estaba dentro del ZIP. El código identifica HU-01 a HU-10. | Matriz trazable incluida en README; HU-11 queda pendiente de recuperar el enunciado original. |

## Funcionalidades localizadas

- Autenticación BCrypt, cuentas pendientes de aprobación, recuperación de contraseña con token hash y vencimiento, cambio de contraseña.
- Administración de usuarios, roles, estado y auditoría.
- CRUD de vuelos, conversión UTC/local, requerimientos y asignaciones de tripulación.
- Validación de licencias médicas/técnicas, vencimientos y límites configurables de horas.
- Reportes meteorológicos por origen/destino y bloqueo/desbloqueo por aptitud.
- Check-in operativo con verificación de tripulación, licencias, horas y clima.
- Notificaciones persistidas y envío SMTP asíncrono condicionado a configuración.
- Itinerarios personales, panel por rol, seguimiento, tablero, radar y estadísticas.

La presencia de estas implementaciones en código no equivale a una verificación end-to-end: requieren una base MySQL configurada y ejecución de la aplicación.

## Verificaciones realizadas en este entorno

- Estructura ZIP inspeccionada: 125 archivos extraídos para revisión.
- POM parseado como XML.
- HTML de landing, dashboard y fragmento de gráficas tokenizado con `HTMLParser`.
- CSS revisado por balance de llaves.
- `node --check` ejecutado para `dashboard.js` y `landing.js`.
- Búsqueda de las credenciales MySQL originales y de la contraseña demo fija en el árbol editado: no se encontraron coincidencias.
- No fue posible ejecutar `mvn test` ni `mvn package`: Maven no está instalado en el entorno de revisión. No se tuvo conexión a MySQL ni SMTP. No se declara compilación, pruebas JUnit, persistencia ni renderizado visual real como exitosos.

## Próximos pasos obligatorios

1. Rotar en Clever Cloud la contraseña MySQL expuesta en el ZIP original y configurar nuevas variables de entorno.
2. Ejecutar `mvn clean test` con JDK 21 y resolver cualquier incompatibilidad del entorno local.
3. Ejecutar la aplicación contra una base de pruebas aislada e importar `database/aerocontrol.sql`.
4. Probar flujos de aprobación, rechazo, licencias vencidas, exceso de horas, clima no apto, notificaciones y permisos con cuentas de los cinco roles.
5. Verificar SMTP con credenciales de prueba y revisar la persistencia del indicador `enviada_por_correo`.
6. Revisar la interfaz en navegador en escritorio, tablet y móvil; la validación estática no sustituye una inspección visual.
7. Recuperar el documento académico de las once historias para completar la trazabilidad de HU-11 y cotejar los tres sprints.
8. Antes de producción, incorporar protección CSRF con tokens, rate limiting, HTTPS obligatorio (`SESSION_COOKIE_SECURE=true`), gestión de secretos y migraciones versionadas.
