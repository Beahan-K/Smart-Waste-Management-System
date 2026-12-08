package com.smartwaste.config;

import com.smartwaste.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Locale;

/** On startup, creates the first administrator account if none exists yet (from .env / environment settings). */
@Component
@Order(1)
public class DataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AdminRepository admins;
    private final PasswordEncoder encoder;
    private final String name;
    private final String email;
    private final String password;

    public DataInitializer(AdminRepository admins, PasswordEncoder encoder,
                           @Value("${app.admin.name}") String name,
                           @Value("${app.admin.email}") String email,
                           @Value("${app.admin.password}") String password) {
        this.admins = admins;
        this.encoder = encoder;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("SmartWaste AI started. Database connection OK.");
        if (admins.count() == 0) {
            admins.insert(name, email.trim().toLowerCase(Locale.ROOT), encoder.encode(password), "ADMIN",
                    LocalDateTime.now());
            log.warn("First administrator account created ({}). Change the default password from your .env file "
                    + "before using this system for real.", email);
        }
    }
}
