package com.example.helpdesk;
import com.fasterxml.jackson.databind.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

// Calls a free AI model running on your own computer through Ollama
@Service
public class AiService {
  record Result(String category, String priority, String draft) {}
  private final ObjectMapper json = new ObjectMapper();
  @Value("${ai.model}") String model;
  @Value("${ai.url}") String url;

  Result analyse(String title, String description) {
    String prompt = "You are an IT help desk assistant. Reply only as JSON with keys category "
        + "(HARDWARE, SOFTWARE, NETWORK, ACCOUNT or OTHER), priority (LOW, MEDIUM or HIGH) and "
        + "draft (a short helpful reply to the user).\nTitle: " + title + "\nProblem: " + description;
    try {
      String body = json.writeValueAsString(Map.of("model", model, "prompt", prompt, "stream", false, "format", "json", "keep_alive", "30m"));
      HttpRequest request = HttpRequest.newBuilder(URI.create(url + "/api/generate"))
          .timeout(Duration.ofSeconds(60)).POST(HttpRequest.BodyPublishers.ofString(body)).build();
      HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
      JsonNode out = json.readTree(json.readTree(response.body()).path("response").asText());
      String draft = out.path("draft").asText();
      if (draft.isBlank()) return fallback();
      // Never trust AI output: only accept known values
      return new Result(
          allowed(out.path("category").asText(), "OTHER", "HARDWARE", "SOFTWARE", "NETWORK", "ACCOUNT"),
          allowed(out.path("priority").asText(), "MEDIUM", "LOW", "HIGH"),
          draft.substring(0, Math.min(draft.length(), 2000)));
    } catch (Exception e) {
      System.out.println("AI error: " + e);
      return fallback(); // tickets still work if the AI is off
    }
  }
  private String allowed(String value, String other, String... options) {
    return List.of(options).contains(value) ? value : other;
  }
  private Result fallback() { return new Result("OTHER", "MEDIUM", ""); }
}
