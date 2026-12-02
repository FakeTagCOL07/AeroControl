package co.edu.uts.aerocontrol.repository;

import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import co.edu.uts.aerocontrol.model.*;
import co.edu.uts.aerocontrol.model.enums.*;

public interface HoraVueloRepository extends JpaRepository<HoraVuelo, Long> {

    @Query("select coalesce(sum(h.horas), 0) from HoraVuelo h where h.tripulante.id = :id and h.fecha >= :desde")
    double totalHorasDesde(@Param("id") Long id, @Param("desde") LocalDate desde);

    List<HoraVuelo> findByTripulanteIdOrderByFechaDescIdDesc(Long tripulanteId);
}
