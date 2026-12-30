package com.example.helpdesk;
import jakarta.persistence.*;
@Entity @Table(name = "users")
public class User {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
  @Column(unique = true, nullable = false) String username;
  String password, role;
  protected User() {}
  User(String u, String p, String r) { username = u; password = p; role = r; }
}
