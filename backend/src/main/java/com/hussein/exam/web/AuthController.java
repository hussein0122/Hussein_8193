package com.hussein.exam.web;

import com.hussein.exam.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService auth;
  public AuthController(AuthService auth) { this.auth = auth; }

  public record RegisterRequest(@NotBlank @Size(min=2,max=100) String fullName,
      @NotBlank @Email String email, @NotBlank @Size(min=8,max=100) String password) {}
  public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
  public record UserResponse(String id, String fullName, String email, String role) {}
  public record AuthResponse(String token, UserResponse user) {}

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
    try { return auth.register(request.fullName(), request.email(), request.password()); }
    catch (IllegalStateException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage()); }
  }
  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest request) {
    try { return auth.login(request.email(), request.password()); }
    catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "البريد الإلكتروني أو كلمة المرور غير صحيحة."); }
  }
}