package com.healthtech.sterile;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="instruments")
public class Instrument {
 @Id public String id;
 @Column(unique=true,nullable=false) public String qrCode;
 public String displayName;
 public String itemType; // TRAY or INSTRUMENT
 public String parentTrayQr;
 public String currentStatus="NOT_STARTED";
 public String releaseStatus="NOT_SUBMITTED";
 public boolean urgent=false;
 public Instant createdAt=Instant.now();
 public Instrument(){}
}
