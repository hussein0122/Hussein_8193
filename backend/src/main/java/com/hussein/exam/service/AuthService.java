package com.hussein.exam.service;

import com.hussein.exam.web.AuthController.AuthResponse;
import com.hussein.exam.web.AuthController.UserResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class AuthService {
  private final JdbcTemplate db;
  private final PasswordEncoder encoder;
  public AuthService(JdbcTemplate db, PasswordEncoder encoder) { this.db=db; this.encoder=encoder; }

  public AuthResponse register(String fullName, String email, String password) {
    String normalized=email.trim().toLowerCase();
    if (db.queryForObject("SELECT COUNT(*) FROM users WHERE email=?", Integer.class, normalized)>0)
      throw new IllegalStateException("هذا البريد مسجل بالفعل.");
    String id=UUID.randomUUID().toString();
    db.update("INSERT INTO users(id,full_name,email,password_hash,role) VALUES(?,?,?,?, 'STUDENT')",
      id,fullName.trim(),normalized,encoder.encode(password));
    return createSession(id);
  }
  public AuthResponse login(String email, String password) {
    var rows=db.query("SELECT id,full_name,email,password_hash,role FROM users WHERE email=?",
      (rs,n)->new Object[]{rs.getString("id"),rs.getString("full_name"),rs.getString("email"),rs.getString("password_hash"),rs.getString("role")},
      email.trim().toLowerCase());
    if(rows.isEmpty() || !encoder.matches(password,(String)rows.get(0)[3])) throw new IllegalArgumentException("Invalid credentials");
    return createSession((String)rows.get(0)[0]);
  }
  private AuthResponse createSession(String id) {
    var u=db.queryForObject("SELECT id,full_name,email,role FROM users WHERE id=?",
      (rs,n)->new UserResponse(rs.getString("id"),rs.getString("full_name"),rs.getString("email"),rs.getString("role")),id);
    String token=UUID.randomUUID().toString()+UUID.randomUUID();
    db.update("INSERT INTO sessions(token,user_id,expires_at) VALUES(?,?,?)",token,id,System.currentTimeMillis()/1000+60L*60*24*14);
    return new AuthResponse(token,u);
  }
}