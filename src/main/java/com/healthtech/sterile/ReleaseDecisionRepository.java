package com.healthtech.sterile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ReleaseDecisionRepository extends JpaRepository<ReleaseDecision,Long>{
 List<ReleaseDecision> findByInstrumentIdOrderByDecidedAtDesc(String instrumentId);
}
