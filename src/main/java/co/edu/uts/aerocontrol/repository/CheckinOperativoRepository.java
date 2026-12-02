package co.edu.uts.aerocontrol.repository;

import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import co.edu.uts.aerocontrol.model.*;
import co.edu.uts.aerocontrol.model.enums.*;

public interface CheckinOperativoRepository extends JpaRepository<CheckinOperativo, Long> {

    Optional<CheckinOperativo> findByVueloId(Long vueloId);
}
