package epn.authenticationfailuresowasp7.service;

import epn.authenticationfailuresowasp7.dto.LoginRequest;
import epn.authenticationfailuresowasp7.model.User;
import epn.authenticationfailuresowasp7.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@Profile("vulnerable")
public class VulnerableAuthService implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public VulnerableAuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public ResponseEntity<String> login(LoginRequest request, String clientIp) {
        // VULNERABILIDAD: no existe límite de intentos, bloqueo temporal ni rate limiting.
        // Un atacante puede repetir peticiones indefinidamente hasta adivinar la contraseña.
        var user = userRepository.findByUsername(request.username());

        if (user.isEmpty()) {
            // VULNERABILIDAD: este mensaje revela que el usuario no existe y permite enumeración de cuentas.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Usuario no existe");
        }

        User existingUser = user.get();
        if (!passwordEncoder.matches(request.password(), existingUser.getPassword())) {
            // VULNERABILIDAD: este mensaje confirma que el usuario sí existe, pero la contraseña es incorrecta.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Contraseña incorrecta");
        }

        return ResponseEntity.ok("Inicio de sesión exitoso");
    }
}