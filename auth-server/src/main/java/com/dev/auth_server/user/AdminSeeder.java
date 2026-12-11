package com.dev.auth_server.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminPassword;

    public AdminSeeder(UserRepository users,
                       PasswordEncoder encoder,
                       @Value("${ADMIN_PASSWORD}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByRolesContaining("ADMIN")) {
            log.info("Admin already exists, skipping seed");
            return;
        }
        users.save(new User("jason@gmail.com", encoder.encode(adminPassword), "ADMIN"));
        log.info("Seeded admin user jason@gmail.com");
    }
}