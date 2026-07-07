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
@Profile("secure")
public class SecureAuthService implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final String dummyPasswordHash;

    public SecureAuthService(UserRepository userRepository,
                             PasswordEncoder passwordEncoder,
                             LoginAttemptService loginAttemptService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password");
    }

    @Override
    public ResponseEntity<String> login(LoginRequest request, String clientIp) {
        // Corrección: rate limiting simple por IP para frenar fuerza bruta automatizada.
        if (loginAttemptService.isRateLimited(clientIp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Demasiados intentos. Intenta más tarde.");
        }

        loginAttemptService.recordRequest(clientIp);

        if (loginAttemptService.isLocked(request.username(), clientIp)) {
            return ResponseEntity.status(HttpStatus.LOCKED)
                    .body("Cuenta temporalmente bloqueada por múltiples intentos fallidos");
        }

        var user = userRepository.findByUsername(request.username());

        // Corrección contra timing attacks: si el usuario no existe, se ejecuta igualmente una comparación BCrypt.
        boolean passwordMatches = user.map(existingUser -> passwordEncoder.matches(request.password(), existingUser.getPassword()))
                .orElseGet(() -> passwordEncoder.matches(request.password(), dummyPasswordHash));

        if (user.isEmpty() || !passwordMatches) {
            // Corrección: mensaje genérico para no revelar si el usuario existe o no.
            loginAttemptService.recordFailedAttempt(request.username(), clientIp);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Credenciales inválidas");
        }

        User authenticatedUser = user.get();
        if (!authenticatedUser.isEnabled()) {
            loginAttemptService.recordFailedAttempt(request.username(), clientIp);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Credenciales inválidas");
        }

        // Corrección: al autenticarse correctamente, se reinicia el contador de fallos.
        loginAttemptService.recordSuccessfulLogin(request.username(), clientIp);
        return ResponseEntity.ok("Inicio de sesión exitoso");
    }
}