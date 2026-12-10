package com.yallahnsafro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starting point of the whole application.
 *
 * Run it with:  mvn spring-boot:run
 * Then open:    http://localhost:8000
 *
 * Spring Boot then:
 *  - starts a web server (Tomcat) on port 8000,
 *  - serves the website files from src/main/resources/static,
 *  - finds our controllers (classes marked @RestController) and connects their URLs.
 */
@SpringBootApplication
public class YallahNsafroApplication {

    public static void main(String[] args) {
        SpringApplication.run(YallahNsafroApplication.class, args);
    }
}
