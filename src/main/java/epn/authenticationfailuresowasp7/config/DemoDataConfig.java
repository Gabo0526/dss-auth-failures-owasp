package epn.authenticationfailuresowasp7.config;

import epn.authenticationfailuresowasp7.model.User;
import epn.authenticationfailuresowasp7.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoDataConfig {

    @Bean
    CommandLineRunner seedDemoUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Datos fijos para que el ataque y la corrección sean fáciles de demostrar.
            createUserIfMissing(userRepository, passwordEncoder, "alice", "Password123!");
            createUserIfMissing(userRepository, passwordEncoder, "bob", "SpringBoot123!");
            createUserIfMissing(userRepository, passwordEncoder, "admin", "Admin123!");
        };
    }

    private void createUserIfMissing(UserRepository userRepository,
                                     PasswordEncoder passwordEncoder,
                                     String username,
                                     String rawPassword) {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setEnabled(true);
        userRepository.save(user);
    }
}