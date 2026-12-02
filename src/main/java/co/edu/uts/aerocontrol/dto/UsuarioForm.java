package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.enums.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UsuarioForm {

    @NotBlank(message = "Ingresa el nombre completo.")
    @Size(max = 120, message = "Máximo 120 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa el correo.")
    @Email(message = "El correo no es válido.")
    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String email;

    @NotBlank(message = "Ingresa una contraseña.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,60}$",
             message = "Mínimo 8 caracteres, con al menos una letra y un número.")
    private String password;

    @NotNull(message = "Selecciona un rol.")
    private Rol rol;

    @Pattern(regexp = "^$|^[0-9A-Za-z]{5,20}$", message = "El documento debe tener entre 5 y 20 letras o números.")
    private String documento;

    @Pattern(regexp = "^$|^[0-9+ ()-]{7,20}$", message = "El teléfono no es válido.")
    private String telefono;

    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
}