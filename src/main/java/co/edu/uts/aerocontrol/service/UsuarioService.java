package co.edu.uts.aerocontrol.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.RegistroForm;
import co.edu.uts.aerocontrol.dto.UsuarioForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;

/**
 * Cuentas: autenticación (BCrypt), registro público con aprobación, alta por el administrador,
 * cambio de rol/estado, recuperación y cambio de contraseña.
 */
@Service
public class UsuarioService {

    private static final Pattern CLAVE = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,60}$");
    private static final String MSG_CLAVE = "La contraseña debe tener mínimo 8 caracteres, con al menos una letra y un número.";
    private static final long MINUTOS_TOKEN = 30;

    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;
    private final CorreoService correo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public UsuarioService(UsuarioRepository usuarios, AuditoriaService auditoria, CorreoService correo) {
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.correo = correo;
    }

    // ---------- Autenticación ----------

    /** Devuelve el usuario solo si existe, está activo y la clave coincide con el hash BCrypt. */
    public Optional<Usuario> autenticar(String email, String password) {
        return credencialesCorrectas(email, password).filter(Usuario::isActivo);
    }

    /** Correo y clave correctos, sin importar si la cuenta está activa (sirve para explicar por qué no entra). */
    public Optional<Usuario> credencialesCorrectas(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        return usuarios.findByEmail(email.trim().toLowerCase())
                .filter(u -> encoder.matches(password, u.getPassword()));
    }

    // ---------- Consultas ----------

    public List<Usuario> listarTodos() {
        return usuarios.findAll(Sort.by("nombre"));
    }

    public List<Usuario> listarPendientes() {
        return usuarios.findByPendienteTrueOrderByFechaCreacionAsc();
    }

    public long contar() {
        return usuarios.count();
    }

    public long contarActivos() {
        return usuarios.countByActivoTrue();
    }

    public long contarPendientes() {
        return usuarios.countByPendienteTrue();
    }

    public Optional<Usuario> buscar(Long id) {
        return usuarios.findById(id);
    }

    // ---------- Alta por el administrador ----------

    @Transactional
    public Usuario registrar(UsuarioForm f, Long actorId) {
        String email = f.getEmail().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new ReglaNegocioException("email", "Ya existe un usuario con ese correo.");
        }
        String documento = limpiar(f.getDocumento());
        if (documento != null && usuarios.existsByDocumento(documento)) {
            throw new ReglaNegocioException("documento", "Ya existe un usuario con ese documento.");
        }
        Usuario u = new Usuario();
        u.setNombre(f.getNombre().trim());
        u.setEmail(email);
        u.setDocumento(documento);
        u.setTelefono(limpiar(f.getTelefono()));
        u.setPassword(encoder.encode(f.getPassword()));
        u.setRol(f.getRol());
        u.setActivo(true);
        u.setPendiente(false);
        u = usuarios.save(u);
        auditoria.registrar(actorId, "CREAR_USUARIO", "Usuario", "Creó a " + email + " con rol " + u.getRol());
        return u;
    }

    // ---------- Registro público ----------

    /** La cuenta queda inactiva y pendiente: solo un administrador puede habilitarla. Nunca se crea un ADMINISTRADOR aquí. */
    @Transactional
    public Usuario registroPublico(RegistroForm f) {
        if (f.getRol() == Rol.ADMINISTRADOR) {
            throw new ReglaNegocioException("rol", "El perfil de administrador solo lo crea otro administrador.");
        }
        if (!f.getPassword().equals(f.getConfirmacion())) {
            throw new ReglaNegocioException("confirmacion", "Las contraseñas no coinciden.");
        }
        String email = f.getEmail().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new ReglaNegocioException("email", "Ya existe una cuenta con ese correo.");
        }
        String documento = f.getDocumento().trim();
        if (usuarios.existsByDocumento(documento)) {
            throw new ReglaNegocioException("documento", "Ya existe una cuenta con ese documento.");
        }
        Usuario u = new Usuario();
        u.setNombre(f.getNombre().trim());
        u.setEmail(email);
        u.setDocumento(documento);
        u.setTelefono(f.getTelefono().trim());
        u.setPassword(encoder.encode(f.getPassword()));
        u.setRol(f.getRol());
        u.setActivo(false);
        u.setPendiente(true);
        u = usuarios.save(u);
        auditoria.registrar(u.getId(), "REGISTRO_SOLICITADO", "Usuario",
                "Solicitud de cuenta " + email + " con perfil " + u.getRol());
        return u;
    }

    @Transactional
    public void aprobar(Long id, Long actorId) {
        Usuario u = existente(id);
        if (!u.isPendiente()) {
            throw new ReglaNegocioException("Esa cuenta no está pendiente de aprobación.");
        }
        u.setPendiente(false);
        u.setActivo(true);
        usuarios.save(u);
        auditoria.registrar(actorId, "APROBAR_REGISTRO", "Usuario", u.getEmail() + " como " + u.getRol());
        correo.enviar(u.getEmail(), "AeroControl: tu cuenta fue aprobada",
                "Hola " + u.getNombre() + ",\n\nTu cuenta con el perfil " + u.getRol().getEtiqueta()
                        + " ya está activa. Ya puedes iniciar sesión en AeroControl.");
    }

    @Transactional
    public void rechazar(Long id, Long actorId) {
        Usuario u = existente(id);
        if (!u.isPendiente()) {
            throw new ReglaNegocioException("Esa cuenta no está pendiente de aprobación.");
        }
        u.setPendiente(false);
        u.setActivo(false);
        usuarios.save(u);
        auditoria.registrar(actorId, "RECHAZAR_REGISTRO", "Usuario", u.getEmail());
    }

    // ---------- Modificación por el administrador ----------

    @Transactional
    public void cambiarRol(Long id, Rol nuevo, Long actorId) {
        if (id.equals(actorId)) {
            throw new IllegalArgumentException("No puedes cambiar tu propio rol.");
        }
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        Rol anterior = u.getRol();
        if (anterior == nuevo) {
            return;
        }
        u.setRol(nuevo);
        usuarios.save(u);
        auditoria.registrar(actorId, "CAMBIAR_ROL", "Usuario", u.getEmail() + ": " + anterior + " -> " + nuevo);
    }

    /** Activa o desactiva; devuelve el nuevo estado. */
    @Transactional
    public boolean cambiarEstado(Long id, Long actorId) {
        if (id.equals(actorId)) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
        }
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        u.setActivo(!u.isActivo());
        u.setPendiente(false);
        usuarios.save(u);
        auditoria.registrar(actorId, u.isActivo() ? "ACTIVAR_USUARIO" : "DESACTIVAR_USUARIO", "Usuario", u.getEmail());
        return u.isActivo();
    }

    @Transactional
    public void actualizarDatos(Long id, String nombre, String documento, String telefono, Long actorId) {
        Usuario u = existente(id);
        if (nombre == null || nombre.isBlank() || nombre.length() > 120) {
            throw new ReglaNegocioException("El nombre es obligatorio (máximo 120 caracteres).");
        }
        String doc = limpiar(documento);
        if (doc != null) {
            if (!doc.matches("^[0-9A-Za-z]{5,20}$")) {
                throw new ReglaNegocioException("El documento debe tener entre 5 y 20 letras o números.");
            }
            Optional<Usuario> otro = usuarios.findByDocumento(doc);
            if (otro.isPresent() && !otro.get().getId().equals(id)) {
                throw new ReglaNegocioException("Ese documento ya pertenece a otra cuenta.");
            }
        }
        String tel = limpiar(telefono);
        if (tel != null && !tel.matches("^[0-9+ ()-]{7,20}$")) {
            throw new ReglaNegocioException("El teléfono no es válido.");
        }
        u.setNombre(nombre.trim());
        u.setDocumento(doc);
        u.setTelefono(tel);
        usuarios.save(u);
        auditoria.registrar(actorId, "MODIFICAR_USUARIO", "Usuario", "Actualizó los datos de " + u.getEmail());
    }

    // ---------- Contraseñas ----------

    /** Genera un token de un solo uso (30 min). Devuelve el token en claro solo si la cuenta existe y está activa. */
    @Transactional
    public Optional<String> solicitarRecuperacion(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        Optional<Usuario> opt = usuarios.findByEmail(email.trim().toLowerCase()).filter(Usuario::isActivo);
        if (opt.isEmpty()) {
            auditoria.registrar(null, "RECUPERACION_SIN_CUENTA", "Usuario", "Solicitud para " + email.trim());
            return Optional.empty();
        }
        Usuario u = opt.get();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        u.setTokenRecuperacion(hash(token));
        u.setTokenExpira(LocalDateTime.now().plusMinutes(MINUTOS_TOKEN));
        usuarios.save(u);
        auditoria.registrar(u.getId(), "RECUPERACION_SOLICITADA", "Usuario", "Token de recuperación generado");
        return Optional.of(token);
    }

    @Transactional(readOnly = true)
    public boolean tokenValido(String token) {
        return token != null && !token.isBlank()
                && usuarios.findByTokenRecuperacion(hash(token))
                        .filter(u -> u.getTokenExpira() != null && u.getTokenExpira().isAfter(LocalDateTime.now()))
                        .isPresent();
    }

    @Transactional
    public void restablecer(String token, String nueva, String confirmacion) {
        if (nueva == null || !CLAVE.matcher(nueva).matches()) {
            throw new ReglaNegocioException(MSG_CLAVE);
        }
        if (!nueva.equals(confirmacion)) {
            throw new ReglaNegocioException("Las contraseñas no coinciden.");
        }
        Usuario u = (token == null ? Optional.<Usuario>empty() : usuarios.findByTokenRecuperacion(hash(token)))
                .filter(x -> x.getTokenExpira() != null && x.getTokenExpira().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ReglaNegocioException("El enlace no es válido o ya venció. Solicita uno nuevo."));
        u.setPassword(encoder.encode(nueva));
        u.setTokenRecuperacion(null);
        u.setTokenExpira(null);
        usuarios.save(u);
        auditoria.registrar(u.getId(), "CLAVE_RESTABLECIDA", "Usuario", "Contraseña restablecida con enlace");
    }

    @Transactional
    public void cambiarPassword(Long id, String actual, String nueva, String confirmacion) {
        Usuario u = existente(id);
        if (actual == null || !encoder.matches(actual, u.getPassword())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        if (nueva == null || !CLAVE.matcher(nueva).matches()) {
            throw new ReglaNegocioException(MSG_CLAVE);
        }
        if (!nueva.equals(confirmacion)) {
            throw new ReglaNegocioException("Las contraseñas nuevas no coinciden.");
        }
        u.setPassword(encoder.encode(nueva));
        usuarios.save(u);
        auditoria.registrar(id, "CLAVE_CAMBIADA", "Usuario", "Cambio de contraseña");
    }

    @Transactional
    public void actualizarFoto(Long id, String url) {
        Usuario u = existente(id);
        String limpia = limpiar(url);
        if (limpia != null && (!limpia.startsWith("https://") || limpia.length() > 300)) {
            throw new ReglaNegocioException("La foto debe ser un enlace https de máximo 300 caracteres.");
        }
        u.setFotoUrl(limpia);
        usuarios.save(u);
    }

    // ---------- utilidades ----------

    private Usuario existente(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new ReglaNegocioException("Usuario no encontrado."));
    }

    private static String limpiar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
