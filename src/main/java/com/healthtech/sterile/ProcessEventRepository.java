package com.healthtech.sterile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ProcessEventRepository extends JpaRepository<ProcessEvent,Long>{
 List<ProcessEvent> findByInstrumentIdOrderByScannedAtAsc(String instrumentId);
}
