package sorokin.java.course.config;

import org.hibernate.SessionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.env.Environment;
import sorokin.java.course.account.Account;
import sorokin.java.course.user.User;
@Configuration
@PropertySource("classpath:hibernate.properties")
public class HibernateConfiguration {
    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }
    @Bean
    SessionFactory sessionFactory(Environment env) {
        org.hibernate.cfg.Configuration cfg = new org.hibernate.cfg.Configuration();
        cfg.addAnnotatedClass(User.class);
        cfg.addAnnotatedClass(Account.class);
        cfg.setProperty("jakarta.persistence.jdbc.driver", env.getProperty("db.driver"));
        cfg.setProperty("jakarta.persistence.jdbc.url", env.getProperty("db.url"));
        cfg.setProperty("jakarta.persistence.jdbc.user", env.getProperty("db.username"));
        cfg.setProperty("jakarta.persistence.jdbc.password", env.getProperty("db.password"));
        cfg.setProperty("hibernate.show_sql", env.getProperty("show-sqlMode"));
        cfg.setProperty("hibernate.hbm2ddl.auto", env.getProperty("ddlMode"));
        return cfg.buildSessionFactory();
    }
}
