package com.portfolio.contracts.shared.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
@Validated
public class AuthController {

    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final Map<String, DemoUser> users;

    public AuthController(JwtService jwtService,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.security.demo.admin-password:admin123}") String adminPassword,
                          @Value("${app.security.demo.operator-password:operator123}") String operatorPassword,
                          @Value("${app.security.demo.consultant-password:consultant123}") String consultantPassword) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        Map<String, DemoUser> map = new HashMap<String, DemoUser>();
        map.put("admin", new DemoUser(UUID.fromString("00000000-0000-0000-0000-000000000001"), "admin", passwordEncoder.encode(adminPassword), Role.ADMIN));
        map.put("operator", new DemoUser(UUID.fromString("00000000-0000-0000-0000-000000000002"), "operator", passwordEncoder.encode(operatorPassword), Role.OPERATOR));
        map.put("consultant", new DemoUser(UUID.fromString("00000000-0000-0000-0000-000000000003"), "consultant", passwordEncoder.encode(consultantPassword), Role.CONSULTANT));
        this.users = Collections.unmodifiableMap(map);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        DemoUser user = users.get(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.passwordHash)) {
            return ResponseEntity.status(401).build();
        }
        String token = jwtService.generateToken(new AuthenticatedUser(user.id, user.username, user.role));
        return ResponseEntity.ok(new LoginResponse(token, "Bearer", user.role.name()));
    }

    public static class LoginRequest {
        @NotBlank
        private String username;
        @NotBlank
        private String password;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class LoginResponse {
        private final String accessToken;
        private final String tokenType;
        private final String role;

        public LoginResponse(String accessToken, String tokenType, String role) {
            this.accessToken = accessToken;
            this.tokenType = tokenType;
            this.role = role;
        }

        public String getAccessToken() { return accessToken; }
        public String getTokenType() { return tokenType; }
        public String getRole() { return role; }
    }

    private static class DemoUser {
        final UUID id;
        final String username;
        final String passwordHash;
        final Role role;

        DemoUser(UUID id, String username, String passwordHash, Role role) {
            this.id = id;
            this.username = username;
            this.passwordHash = passwordHash;
            this.role = role;
        }
    }
}
