package com.hussein.exam.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import java.util.Map;
@Configuration public class SqliteDialectConfig implements HibernatePropertiesCustomizer{
 public void customize(Map<String,Object> properties){properties.put("hibernate.dialect","org.hibernate.community.dialect.SQLiteDialect");}
}