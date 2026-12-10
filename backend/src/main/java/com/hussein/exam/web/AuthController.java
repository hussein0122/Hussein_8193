package com.hussein.exam.web;
import org.springframework.http.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;import org.springframework.web.bind.annotation.*;import java.time.*;import java.util.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final JdbcTemplate db; private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 public AuthController(JdbcTemplate db){this.db=db;}
 record Login(String email,String password){} record Register(String name,String email,String password,String role){}
 @PostMapping("/register") public ResponseEntity<?> register(@RequestBody Register r){
  if(r.name()==null||r.name().isBlank()||r.email()==null||!r.email().contains("@")||r.password()==null||r.password().length()<8)return ResponseEntity.badRequest().body(Map.of("error","تحقق من الاسم والبريد وكلمة المرور."));
  String role=Set.of("STUDENT","TEACHER").contains(r.role())?r.role():"STUDENT";String id=UUID.randomUUID().toString();
  try{db.update("INSERT INTO users(id,email,password_hash,full_name,role,approved) VALUES(?,?,?,?,?,?)",id,r.email().toLowerCase(),encoder.encode(r.password()),r.name(),role,role.equals("STUDENT")?1:0);return ResponseEntity.ok(Map.of("message","تم إنشاء الحساب"));}catch(Exception e){return ResponseEntity.status(409).body(Map.of("error","البريد مستخدم بالفعل"));}
 }
 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Login r){
  var rows=db.queryForList("SELECT * FROM users WHERE email=?",r.email().toLowerCase());
  if(rows.isEmpty()||!encoder.matches(r.password(),(String)rows.get(0).get("password_hash")))return ResponseEntity.status(401).body(Map.of("error","بيانات الدخول غير صحيحة"));
  var u=rows.get(0);if(((Number)u.get("approved")).intValue()==0)return ResponseEntity.status(403).body(Map.of("error","الحساب ينتظر اعتماد الإدارة"));
  String token=UUID.randomUUID().toString();db.update("INSERT INTO sessions(token,user_id,expires_at) VALUES(?,?,?)",token,u.get("id"),LocalDateTime.now().plusDays(14).toString());
  return ResponseEntity.ok(Map.of("token",token,"id",u.get("id"),"name",u.get("full_name"),"email",u.get("email"),"role",u.get("role")));
 }
}
