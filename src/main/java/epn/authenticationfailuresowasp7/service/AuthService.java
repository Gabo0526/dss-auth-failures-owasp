package epn.authenticationfailuresowasp7.service;

import epn.authenticationfailuresowasp7.dto.LoginRequest;
import org.springframework.http.ResponseEntity;

public interface AuthService {

    ResponseEntity<String> login(LoginRequest request, String clientIp);
}