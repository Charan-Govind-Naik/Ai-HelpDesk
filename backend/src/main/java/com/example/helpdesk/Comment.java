package com.example.helpdesk;
import jakarta.persistence.*;
@Entity
public class Comment {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long ticketId;
  public String author;
  @Column(length = 500) public String text;
}
