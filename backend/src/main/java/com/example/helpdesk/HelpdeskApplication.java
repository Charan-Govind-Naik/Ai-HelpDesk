package com.example.helpdesk;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class HelpdeskApplication {
  public static void main(String[] args) { SpringApplication.run(HelpdeskApplication.class, args); }
  @Bean CommandLineRunner seed(UserRepo users, PasswordEncoder encoder,
      @org.springframework.beans.factory.annotation.Value("${admin.password}") String admin,
      @org.springframework.beans.factory.annotation.Value("${agent.password}") String agent) {
    return args -> {
      save(users, encoder, "admin", admin, "ADMIN");
      save(users, encoder, "agent", agent, "AGENT");
    };
  }
  // Creates the account, or replaces an old demo password
  private void save(UserRepo users, PasswordEncoder encoder, String name, String password, String role) {
    if (password.length() < 8) throw new IllegalStateException(name + " password needs 8+ characters");
    User u = users.findByUsername(name).orElseGet(() -> new User(name, "", role));
    u.password = encoder.encode(password);
    users.save(u);
  }
}
