package org.example.config;

import org.example.models.User;
import org.example.models.UserRole;
import org.example.repositories.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevUserInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DevUserInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Environment environment) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {

        createUserIfAbsent("user", "DEV_USER_PASSWORD", UserRole.USER);

        createUserIfAbsent("supervisor", "DEV_SUPERVISOR_PASSWORD", UserRole.SUPERVISOR);

        createUserIfAbsent("admin", "DEV_ADMIN_PASSWORD", UserRole.ADMIN);
    }

    private void createUserIfAbsent(
            String username,
            String passwordVariable,
            UserRole role) {

        if (userRepository.existsByUsername(username)) {
            return;
        }

        String password = environment.getProperty(passwordVariable);

        if (password == null || password.isBlank()) {
            return;
        }

        String passwordHash = passwordEncoder.encode(password);

        User user = new User(username, passwordHash, role);

        userRepository.save(user);
    }
}