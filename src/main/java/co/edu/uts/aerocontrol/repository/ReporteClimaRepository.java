package co.edu.uts.aerocontrol.repository;

import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import co.edu.uts.aerocontrol.model.*;
import co.edu.uts.aerocontrol.model.enums.*;

public interface ReporteClimaRepository extends JpaRepository<ReporteClima, Long> {

    List<ReporteClima> findByAeropuertoIdOrderByFechaReporteDesc(Long aeropuertoId);

    /** Reportes de un vuelo, del mas reciente al mas antiguo. */
    List<ReporteClima> findByVueloIdOrderByFechaReporteDescIdDesc(Long vueloId);

    /** Ultimo reporte de un aeropuerto para un vuelo concreto. */
    Optional<ReporteClima> findFirstByVueloIdAndAeropuertoIdOrderByFechaReporteDescIdDesc(Long vueloId, Long aeropuertoId);

    /** Ultimo reporte de un aeropuerto (con o sin vuelo asociado). */
    Optional<ReporteClima> findFirstByAeropuertoIdOrderByFechaReporteDescIdDesc(Long aeropuertoId);
}
