package com.example.menu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.TimeZone;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MenuApplication {

    public static void main(String[] args) {
        // Normalize JVM timezone to UTC so PostgreSQL never rejects legacy OS timezone aliases
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(MenuApplication.class, args);
    }
}
