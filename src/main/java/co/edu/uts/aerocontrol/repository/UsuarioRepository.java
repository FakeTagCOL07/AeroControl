package co.edu.uts.aerocontrol.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    List<Usuario> findByRol(Rol rol);

    long countByActivoTrue();

    boolean existsByEmail(String email);

    boolean existsByDocumento(String documento);

    Optional<Usuario> findByDocumento(String documento);

    Optional<Usuario> findByTokenRecuperacion(String hash);

    List<Usuario> findByPendienteTrueOrderByFechaCreacionAsc();

    long countByPendienteTrue();

    long countByRol(Rol rol);
}
