package co.edu.uts.aerocontrol.security;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.ui.ModelMap;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.WebRequestInterceptor;
import org.springframework.web.server.ResponseStatusException;

import co.edu.uts.aerocontrol.exception.SesionInvalidaException;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;

@Component
public class AuthInterceptor implements WebRequestInterceptor {

    private static final Map<String, Set<Rol>> PERMISOS = Map.of(
        "/admin",       EnumSet.of(Rol.ADMINISTRADOR),
        "/planificador", EnumSet.of(Rol.PLANIFICADOR_RUTAS),
        "/licencias",   EnumSet.of(Rol.GESTOR_LICENCIAS),
        "/despacho",    EnumSet.of(Rol.DESPACHADOR),
        "/piloto",      EnumSet.of(Rol.PILOTO)
    );

    public static final String REVALIDADO = "usuarioRevalidadoEn";
    private static final long REVALIDAR_MS = 30_000;

    private final UsuarioRepository usuarios;

    public AuthInterceptor(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public void preHandle(WebRequest req) {
        // Lee la sesión sin crearla (scope SESSION de Spring)
        UsuarioSesion actual = (UsuarioSesion) req.getAttribute(UsuarioSesion.ATRIBUTO, RequestAttributes.SCOPE_SESSION);

        if (actual == null) {
            throw new SesionInvalidaException("/login");
        }

        // Revalida usuario activo y rol contra la BD como maximo cada 30 s.
        long ahora = System.currentTimeMillis();
        Long ultima = (Long) req.getAttribute(REVALIDADO, RequestAttributes.SCOPE_SESSION);
        if (ultima == null || ahora - ultima > REVALIDAR_MS) {
            Usuario bd = usuarios.findById(actual.getId()).orElse(null);
            if (bd == null || !bd.isActivo()) {
                req.removeAttribute(UsuarioSesion.ATRIBUTO, RequestAttributes.SCOPE_SESSION);
                req.removeAttribute(REVALIDADO, RequestAttributes.SCOPE_SESSION);
                throw new SesionInvalidaException("/login?desactivado");
            }
            if (bd.getRol() != actual.getRol()) {
                actual = new UsuarioSesion(bd);
                req.setAttribute(UsuarioSesion.ATRIBUTO, actual, RequestAttributes.SCOPE_SESSION);
            }
            req.setAttribute(REVALIDADO, ahora, RequestAttributes.SCOPE_SESSION);
        }

        String ruta = req.getDescription(false).substring("uri=".length());
        for (Map.Entry<String, Set<Rol>> e : PERMISOS.entrySet()) {
            String prefijo = e.getKey();
            if ((ruta.equals(prefijo) || ruta.startsWith(prefijo + "/")) && !e.getValue().contains(actual.getRol())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
        }
    }

    @Override
    public void postHandle(WebRequest req, ModelMap model) {
        // sin acciones
    }

    @Override
    public void afterCompletion(WebRequest req, Exception ex) {
        // sin acciones
    }
}
