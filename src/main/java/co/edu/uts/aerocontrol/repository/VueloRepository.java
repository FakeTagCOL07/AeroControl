package co.edu.uts.aerocontrol.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;

public interface VueloRepository extends JpaRepository<Vuelo, Long> {

    List<Vuelo> findByEstado(EstadoVuelo estado);

    List<Vuelo> findByEstadoInOrderBySalidaUtcAsc(Collection<EstadoVuelo> estados);

    List<Vuelo> findAllByOrderBySalidaUtcDesc();

    long countByEstado(EstadoVuelo estado);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
}