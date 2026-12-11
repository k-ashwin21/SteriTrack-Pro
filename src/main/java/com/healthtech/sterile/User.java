package com.healthtech.sterile;
import jakarta.persistence.*;
@Entity @Table(name="app_users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(unique=true,nullable=false) public String username;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String role;
 public String fullName;
 public User() {}
 public User(String u,String p,String r,String n){username=u;passwordHash=p;role=r;fullName=n;}
}
