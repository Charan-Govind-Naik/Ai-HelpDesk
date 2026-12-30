package com.example.helpdesk;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class ApiTest {
  @Autowired MockMvc mvc;
  @Autowired TicketRepo tickets;

  private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder r, String body) {
    return r.contentType("application/json").content(body);
  }
  private String token(String name) throws Exception {
    String body = "{\"username\":\"" + name + "\",\"password\":\"secret1\"}";
    mvc.perform(json(post("/api/register"), body)).andExpect(status().isCreated());
    return "Bearer " + mvc.perform(json(post("/api/login"), body)).andReturn().getResponse().getContentAsString();
  }
  @Test void needsLogin() throws Exception {
    mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
  }
  @Test void ticketsArePrivateAndOnlyAgentsResolve() throws Exception {
    String a = token("alice"), b = token("bobby");
    // AI is unreachable here, so this also checks the fallback
    mvc.perform(json(post("/api/tickets"), "{\"title\":\"Wifi\",\"description\":\"No signal\"}").header("Authorization", a))
        .andExpect(status().isOk());
    Long id = tickets.findByOwnerOrderByIdDesc("alice").get(0).id;
    mvc.perform(get("/api/tickets/" + id + "/comments").header("Authorization", b)).andExpect(status().isNotFound());
    mvc.perform(json(put("/api/tickets/" + id), "{\"reply\":\"done\"}").header("Authorization", a))
        .andExpect(status().isForbidden());
  }
}
