package com.hussein.exam.service;

import com.hussein.exam.web.AuthController.AuthResponse;
import com.hussein.exam.web.AuthController.UserResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AuthService {
  private final JdbcTemplate db; private final PasswordEncoder encoder;
  public AuthService(JdbcTemplate db, PasswordEncoder encoder) { this.db=db; this.encoder=encoder; }
  public AuthResponse register(String fullName,String email,String password) {
    String normalized=email.trim().toLowerCase(Locale.ROOT);
    if(db.queryForObject("SELECT COUNT(*) FROM users WHERE email=?",Integer.class,normalized)>0) throw new IllegalStateException("هذا البريد مسجل بالفعل.");
    String id=UUID.randomUUID().toString();
    db.update("INSERT INTO users(id,full_name,email,password_hash,role) VALUES(?,?,?,?, 'STUDENT')",id,fullName.trim(),normalized,encoder.encode(password));
    return createSession(id);
  }
  public AuthResponse login(String email,String password) {
    var rows=db.query("SELECT id,password_hash FROM users WHERE email=?",(rs,n)->new String[]{rs.getString(1),rs.getString(2)},email.trim().toLowerCase(Locale.ROOT));
    if(rows.isEmpty() || !encoder.matches(password,rows.get(0)[1])) throw new IllegalArgumentException("Invalid credentials");
    return createSession(rows.get(0)[0]);
  }
  public UserResponse requireUser(String token) {
    if(token==null || token.isBlank()) throw new SecurityException("يجب تسجيل الدخول أولاً.");
    long now=System.currentTimeMillis()/1000;
    var rows=db.query("SELECT u.id,u.full_name,u.email,u.role FROM sessions s JOIN users u ON u.id=s.user_id WHERE s.token=? AND s.expires_at>?",
      (rs,n)->new UserResponse(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4)),token,now);
    if(rows.isEmpty()) throw new SecurityException("انتهت جلسة الدخول. سجل الدخول مرة أخرى.");
    return rows.get(0);
  }
  public void logout(String token){ if(token!=null) db.update("DELETE FROM sessions WHERE token=?",token); }
  public AuthResponse createSession(String id) {
    var u=db.queryForObject("SELECT id,full_name,email,role FROM users WHERE id=?",
      (rs,n)->new UserResponse(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4)),id);
    String token=UUID.randomUUID().toString()+UUID.randomUUID().toString();
    db.update("INSERT INTO sessions(token,user_id,expires_at) VALUES(?,?,?)",token,id,System.currentTimeMillis()/1000+60L*60*24*14);
    return new AuthResponse(token,u);
  }
  public void ensureAdmin(String email,String password) {
    if(email==null || email.isBlank() || password==null || password.length()<12) return;
    Integer count=db.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMIN'",Integer.class);
    if(count==0) db.update("INSERT INTO users(id,full_name,email,password_hash,role) VALUES(?,?,?,?, 'ADMIN')",UUID.randomUUID().toString(),"مدير المنصة",email.trim().toLowerCase(Locale.ROOT),encoder.encode(password));
  }
}