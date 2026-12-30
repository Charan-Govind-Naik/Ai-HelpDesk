package com.example.helpdesk;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TicketRepo extends JpaRepository<Ticket, Long> {
  List<Ticket> findAllByOrderByIdDesc();
  List<Ticket> findByOwnerOrderByIdDesc(String owner);
}
