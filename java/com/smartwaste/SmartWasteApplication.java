package com.smartwaste;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point. Run this class (or `mvn spring-boot:run`) to start the website on http://localhost:8080 */
@SpringBootApplication
public class SmartWasteApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmartWasteApplication.class, args);
    }
}
