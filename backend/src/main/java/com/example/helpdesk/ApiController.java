package com.example.helpdesk;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.List;

@RestController @RequestMapping("/api")
public class ApiController {
  record Signup(String username, String password) {}
  record NewTicket(String title, String description) {}
  record Reply(String reply) {}
  record NewComment(String text) {}
  record Fails(int count, java.time.Instant last) {}
  private final java.util.Map<String, Fails> fails = new java.util.concurrent.ConcurrentHashMap<>();
  @org.springframework.beans.factory.annotation.Autowired org.springframework.security.oauth2.jwt.JwtEncoder jwt;
  @org.springframework.beans.factory.annotation.Autowired CommentRepo comments;
  private final UserRepo users; private final TicketRepo tickets; private final AiService ai; private final PasswordEncoder encoder;
  ApiController(UserRepo u, TicketRepo t, AiService a, PasswordEncoder p) { users = u; tickets = t; ai = a; encoder = p; }

  @PostMapping("/register")
  ResponseEntity<Void> register(@RequestBody Signup r) {
    if (r.username() == null || !r.username().matches("[A-Za-z0-9@._-]{3,50}")
        || r.password() == null || !r.password().matches("[!-~]{6,50}"))
      return ResponseEntity.badRequest().build();
    users.save(new User(r.username(), encoder.encode(r.password()), "USER"));
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }
  @PostMapping("/login") String login(@RequestBody Signup r) {
    String name = String.valueOf(r.username()).toLowerCase();
    Fails f = fails.get(name);
    if (f != null && f.last().isBefore(java.time.Instant.now().minusSeconds(300))) { fails.remove(name); f = null; }
    if (f != null && f.count() >= 5) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
    var user = users.findByUsername(r.username())
        .filter(u -> r.password() != null && encoder.matches(r.password(), u.password))
        .orElseThrow(() -> {
          fails.merge(name, new Fails(1, java.time.Instant.now()), (old, n) -> new Fails(old.count() + 1, n.last()));
          return new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        });
    fails.remove(name);
    var now = java.time.Instant.now();
    var claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
        .subject(user.username).claim("role", user.role).issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
    var header = org.springframework.security.oauth2.jwt.JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
    return jwt.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
  @GetMapping("/me") String me(Principal p) { return users.findByUsername(p.getName()).orElseThrow().role; }

  @GetMapping("/tickets") List<Ticket> list(Principal p) {
    if (!me(p).equals("USER")) return tickets.findAllByOrderByIdDesc();
    var mine = tickets.findByOwnerOrderByIdDesc(p.getName());
    mine.forEach(t -> t.draft = null); // drafts are for agents only (not saved)
    return mine;
  }
  @PostMapping("/tickets") void create(@RequestBody NewTicket r, Principal p) {
    if (r.title() == null || r.title().isBlank() || r.title().length() > 100
        || r.description() == null || r.description().isBlank() || r.description().length() > 1000)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    Ticket t = new Ticket();
    t.owner = p.getName(); t.title = r.title(); t.description = r.description();
    t.category = "OTHER"; t.priority = "MEDIUM";
    Long id = tickets.save(t).id;
    // The AI runs in the background, so the user does not wait for it
    java.util.concurrent.CompletableFuture.runAsync(() -> {
      var result = ai.analyse(r.title(), r.description());
      tickets.findById(id).filter(x -> x.status.equals("OPEN")).ifPresent(x -> {
        x.category = result.category(); x.priority = result.priority(); x.draft = result.draft();
        tickets.save(x);
      });
    });
  }
  @PutMapping("/tickets/{id}") void resolve(@PathVariable Long id, @RequestBody Reply r) {
    if (r.reply() == null || r.reply().isBlank() || r.reply().length() > 2000)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    Ticket t = tickets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    t.reply = r.reply(); t.status = "RESOLVED";
    tickets.save(t);
  }
  @GetMapping("/tickets/{id}/comments") List<Comment> thread(@PathVariable Long id, Principal p) {
    check(id, p);
    return comments.findByTicketIdOrderById(id);
  }
  @PostMapping("/tickets/{id}/comments") void comment(@PathVariable Long id, @RequestBody NewComment r, Principal p) {
    check(id, p);
    if (r.text() == null || r.text().isBlank() || r.text().length() > 500)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    Comment c = new Comment();
    c.ticketId = id; c.author = p.getName(); c.text = r.text();
    comments.save(c);
  }
  // A user may only open their own ticket
  private void check(Long id, Principal p) {
    boolean user = me(p).equals("USER");
    tickets.findById(id).filter(t -> !user || t.owner.equals(p.getName()))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }
  @PostMapping("/agents") void addAgent(@RequestBody Signup r) {
    if (r.username() == null || !r.username().matches("[A-Za-z0-9]{3,20}")
        || r.password() == null || !r.password().matches("[!-~]{6,50}"))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    users.save(new User(r.username(), encoder.encode(r.password()), "AGENT"));
  }
  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<Void> conflict() { return ResponseEntity.status(HttpStatus.CONFLICT).build(); }
}
