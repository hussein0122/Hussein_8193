package com.hussein.minassa;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

public final class ApiClient {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final String baseUrl = System.getProperty("minassa.api", System.getenv().getOrDefault("MINASSA_API_URL", "http://localhost:8080"));
  private String token;

  public record User(String id, String fullName, String email, String role) {}
  public record AuthResult(String token, User user) {}

  public AuthResult login(String email, String password) throws Exception {
    return send("/api/auth/login", Map.of("email", email, "password", password), AuthResult.class);
  }
  public AuthResult register(String fullName, String email, String password) throws Exception {
    return send("/api/auth/register", Map.of("fullName", fullName, "email", email, "password", password), AuthResult.class);
  }
  public void setToken(String token) { this.token = token; }

  private <T> T send(String path, Object body, Class<T> type) throws Exception {
    String payload = JSON.writeValueAsString(body);
    HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
      .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
      .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
    HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      try {
        String message = JSON.readTree(response.body()).path("message").asText("تعذر الاتصال بالخادم.");
        throw new IllegalStateException(message);
      } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
        throw new IllegalStateException("الخادم غير متاح أو أعاد استجابة غير مفهومة.");
      }
    }
    return JSON.readValue(response.body(), type);
  }
}