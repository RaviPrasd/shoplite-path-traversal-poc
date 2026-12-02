package com.shoplite.demo.auth;

import com.shoplite.demo.demo.DemoFlags;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
public class RegistrationController {

    public record RegisterRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9_]{3,20}$") String username,
            @NotBlank @Size(min = 8, max = 64) String password,
            @Size(max = 64) String legacyAccountId) {
    }

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final DemoFlags flags;

    public RegistrationController(JdbcTemplate jdbc, PasswordEncoder encoder, DemoFlags flags) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.flags = flags;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, request.username());
        if (existing != null && existing > 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "username taken"));
        }

        // Default: the account identifier is generated server-side and never taken from the client.
        String accountId = UUID.randomUUID().toString();

        // Legacy migration path: customers imported from the old platform keep their original
        // account number. Controlled by a runtime flag (see DemoFlags).
        if (flags.isLegacyAccountIdImport()
                && request.legacyAccountId() != null
                && !request.legacyAccountId().isBlank()) {
            accountId = request.legacyAccountId();
        }

        jdbc.update("INSERT INTO users (username, password, enabled, account_id) VALUES (?, ?, TRUE, ?)",
                request.username(), encoder.encode(request.password()), accountId);
        jdbc.update("INSERT INTO authorities (username, authority) VALUES (?, 'ROLE_USER')",
                request.username());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("username", request.username(), "accountId", accountId));
    }
}
