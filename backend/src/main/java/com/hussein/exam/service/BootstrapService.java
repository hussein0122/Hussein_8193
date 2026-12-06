package com.hussein.exam.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
@Component
public class BootstrapService implements ApplicationRunner {
  private final AuthService auth;
  @Value("${ADMIN_EMAIL:}") private String email;
  @Value("${ADMIN_PASSWORD:}") private String password;
  public BootstrapService(AuthService auth){this.auth=auth;}
  @Override public void run(ApplicationArguments args){auth.ensureAdmin(email,password);}
}