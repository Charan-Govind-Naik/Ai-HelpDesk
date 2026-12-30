package com.example.helpdesk;
import jakarta.persistence.*;
@Entity
public class Ticket {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String owner, title, category, priority, status = "OPEN";
  @Column(length = 1000) public String description;
  @Column(length = 2000) public String draft, reply;
}
