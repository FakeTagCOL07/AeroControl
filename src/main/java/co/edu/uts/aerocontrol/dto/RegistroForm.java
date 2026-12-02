package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.enums.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Registro público de cuenta: queda pendiente hasta que un administrador la apruebe. */
public class RegistroForm {

    @NotBlank(message = "Ingresa tu nombre completo.")
    @Size(max = 120, message = "Máximo 120 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa tu documento.")
    @Pattern(regexp = "^[0-9A-Za-z]{5,20}$", message = "El documento debe tener entre 5 y 20 letras o números.")
    private String documento;

    @NotBlank(message = "Ingresa tu correo.")
    @Email(message = "El correo no es válido.")
    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String email;

    @NotBlank(message = "Ingresa tu teléfono.")
    @Pattern(regexp = "^[0-9+ ()-]{7,20}$", message = "El teléfono no es válido.")
    private String telefono;

    @NotBlank(message = "Ingresa una contraseña.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,60}$",
             message = "Mínimo 8 caracteres, con al menos una letra y un número.")
    private String password;

    @NotBlank(message = "Confirma la contraseña.")
    private String confirmacion;

    @NotNull(message = "Selecciona el perfil que solicitas.")
    private Rol rol;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
}
