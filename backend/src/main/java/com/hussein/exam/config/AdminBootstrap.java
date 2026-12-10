package com.hussein.exam.config;
import org.springframework.boot.CommandLineRunner;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;import org.springframework.stereotype.Component;import java.util.UUID;
@Component public class AdminBootstrap implements CommandLineRunner{
 private final JdbcTemplate db;public AdminBootstrap(JdbcTemplate db){this.db=db;}
 public void run(String...args){String email=System.getenv("ADMIN_EMAIL"),password=System.getenv("ADMIN_PASSWORD");if(email==null||password==null||password.length()<12)return;Integer count=db.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMIN'",Integer.class);if(count!=null&&count==0)db.update("INSERT INTO users(id,email,password_hash,full_name,role,approved) VALUES(?,?,?,?,?,1)",UUID.randomUUID().toString(),email.toLowerCase(),new BCryptPasswordEncoder().encode(password),"مدير المنصة","ADMIN");}
}