package co.edu.uts.aerocontrol.repository;

import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import co.edu.uts.aerocontrol.model.*;
import co.edu.uts.aerocontrol.model.enums.*;

public interface AsignacionTripulacionRepository extends JpaRepository<AsignacionTripulacion, Long> {

    List<AsignacionTripulacion> findByVueloId(Long vueloId);

    List<AsignacionTripulacion> findByTripulanteId(Long tripulanteId);
}
