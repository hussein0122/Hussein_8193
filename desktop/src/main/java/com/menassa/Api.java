package com.menassa;
import com.fasterxml.jackson.databind.*;import java.net.*;import java.net.http.*;import java.time.*;import java.util.*;
public class Api{
 static final ObjectMapper JSON=new ObjectMapper();static String base=System.getProperty("menassa.api","http://localhost:8080"),token;
 static JsonNode call(String method,String path,Object body)throws Exception{var b=HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(15)).header("Content-Type","application/json");if(token!=null)b.header("Authorization","Bearer "+token);b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));var r=HttpClient.newHttpClient().send(b.build(),HttpResponse.BodyHandlers.ofString());JsonNode n=JSON.readTree(r.body().isBlank()?"{}":r.body());if(r.statusCode()>=400)throw new RuntimeException(n.path("error").asText("تعذر الاتصال بالخادم"));return n;}
 static JsonNode login(String e,String p)throws Exception{JsonNode n=call("POST","/api/auth/login",Map.of("email",e,"password",p));token=n.path("token").asText();return n;}
 static JsonNode get(String p)throws Exception{return call("GET",p,null);}static JsonNode post(String p,Object o)throws Exception{return call("POST",p,o);}
}