package com.healthtech.sterile;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="release_decisions")
public class ReleaseDecision {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String instrumentId;
 public String checkerUsername;
 public String decision;
 @Column(length=2000) public String reason;
 public Instant decidedAt=Instant.now();
 public ReleaseDecision(){}
}
