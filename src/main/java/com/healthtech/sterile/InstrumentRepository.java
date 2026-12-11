package com.healthtech.sterile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InstrumentRepository extends JpaRepository<Instrument,String>{
 Optional<Instrument> findByQrCode(String qrCode);
 List<Instrument> findAllByOrderByCreatedAtDesc();
}
