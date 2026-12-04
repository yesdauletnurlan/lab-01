package org.example.handler;

import org.example.config.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authManager, TokenService tokenService) {
        this.authManager = authManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );
            String token = tokenService.generateToken(auth);
            return ResponseEntity.ok(new LoginResponse(token, "Bearer", 900));
        } catch (BadCredentialsException e) {
            // Обрабатывается через CustomSecurityExceptionHandler? Нет — это не фильтр.
            // Бросаем в @RestControllerAdvice (добавим ниже).
            throw new UnauthenticatedException("bad username or password");
        }
    }
}