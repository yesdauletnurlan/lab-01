package org.example.handler;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeController {

    @GetMapping("/api/me")
    public ResponseEntity<MeResponse> getMe(Authentication authentication) {
        return ResponseEntity.ok(new MeResponse(
                authentication.getName(),
                authentication.getAuthorities().stream()
                        .map(a -> a.getAuthority())
                        .toList()
        ));
    }

    public record MeResponse(String username, List<String> authorities) {}
}