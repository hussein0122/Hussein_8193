package com.hussein.minassa;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
public final class ApiClient {
 private static final ObjectMapper JSON=new ObjectMapper();
 private final String baseUrl;
 private String token;
 public ApiClient(){this(System.getProperty("minassa.api",System.getenv().getOrDefault("MINASSA_API_URL","http://localhost:8080")));}
 public ApiClient(String url){if(url==null||url.isBlank())throw new IllegalArgumentException("أدخل رابط الخادم.");this.baseUrl=url.trim().replaceAll("/+$","");}
 public record User(String id,String fullName,String email,String role){}
 public record AuthResult(String token,User user){}
 public AuthResult login(String email,String password)throws Exception{return exchange("POST","/api/auth/login",Map.of("email",email,"password",password),AuthResult.class,false);}
 public AuthResult register(String name,String email,String password)throws Exception{return exchange("POST","/api/auth/register",Map.of("fullName",name,"email",email,"password",password),AuthResult.class,false);}
 public void setToken(String token){this.token=token;}
 public void logout()throws Exception{post("/api/auth/logout",Map.of());token=null;}
 public List<Map<String,Object>> getList(String path)throws Exception{return exchange("GET",path,null,new TypeReference<List<Map<String,Object>>>(){}.getType(),true);}
 public Map<String,Object> post(String path,Object body)throws Exception{return exchange("POST",path,body,new TypeReference<Map<String,Object>>(){}.getType(),true);}
 public Map<String,Object> put(String path,Object body)throws Exception{return exchange("PUT",path,body,new TypeReference<Map<String,Object>>(){}.getType(),true);}
 private <T>T exchange(String method,String path,Object body,java.lang.reflect.Type type,boolean auth)throws Exception{
  HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(baseUrl+path)).timeout(Duration.ofSeconds(25)).header("Accept","application/json");
  if(body!=null)b.header("Content-Type","application/json");if(auth&&token!=null)b.header("Authorization","Bearer "+token);
  HttpRequest.BodyPublisher pub=body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
  HttpResponse<String> res=HttpClient.newHttpClient().send(b.method(method,pub).build(),HttpResponse.BodyHandlers.ofString());
  if(res.statusCode()<200||res.statusCode()>=300){String msg="تعذر تنفيذ الطلب ("+res.statusCode()+").";try{msg=JSON.readTree(res.body()).path("message").asText(msg);}catch(Exception ignored){}throw new IllegalStateException(msg);}
  if(res.body()==null||res.body().isBlank())return null;return JSON.readValue(res.body(),JSON.getTypeFactory().constructType(type));
 }
}