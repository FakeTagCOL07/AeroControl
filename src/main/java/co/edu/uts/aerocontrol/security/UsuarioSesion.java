package co.edu.uts.aerocontrol.security;

import java.io.Serializable;

import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;

public class UsuarioSesion implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final String ATRIBUTO = "usuarioLogueado";

    private final Long id;
    private final String nombre;
    private final String email;
    private final Rol rol;

    public UsuarioSesion(Usuario u) {
        this.id = u.getId();
        this.nombre = u.getNombre();
        this.email = u.getEmail();
        this.rol = u.getRol();
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public Rol getRol() { return rol; }
}