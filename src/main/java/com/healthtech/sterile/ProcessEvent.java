package com.healthtech.sterile;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="process_events")
public class ProcessEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String instrumentId;
 public String stage;
 public String outcome;
 public String employeeUsername;
 public Instant scannedAt=Instant.now();
 public String cycleId;
 @Column(length=3000) public String cycleDetails;
 @Column(length=3000) public String verificationResults;
 public String evidenceNote;
 public ProcessEvent(){}
}
