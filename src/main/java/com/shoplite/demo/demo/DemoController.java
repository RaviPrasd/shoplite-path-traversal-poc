package com.shoplite.demo.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/** Presenter controls. Reading flags is open; changing them requires X-Demo-Token. */
@RestController
@RequestMapping("/demo")
public class DemoController {

    public record FlagUpdate(Boolean legacyAccountIdImport) {
    }

    private final DemoFlags flags;
    private final DemoDataService data;
    private final String adminToken;

    public DemoController(DemoFlags flags, DemoDataService data, @Value("${demo.admin-token:}") String adminToken) {
        this.flags = flags;
        this.data = data;
        this.adminToken = adminToken;
    }

    @GetMapping("/flags")
    public Map<String, Object> getFlags() {
        Map<String, Object> body = flags.snapshot();
        body.put("adminConfigured", !adminToken.isBlank());
        return body;
    }

    @PutMapping("/flags")
    public ResponseEntity<Map<String, Object>> updateFlags(
            @RequestHeader(value = "X-Demo-Token", required = false) String token,
            @RequestBody FlagUpdate update) {
        ResponseEntity<Map<String, Object>> denied = checkToken(token);
        if (denied != null) {
            return denied;
        }
        if (update.legacyAccountIdImport() != null) {
            flags.setLegacyAccountIdImport(update.legacyAccountIdImport());
        }
        return ResponseEntity.ok(flags.snapshot());
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> reset(
            @RequestHeader(value = "X-Demo-Token", required = false) String token) {
        ResponseEntity<Map<String, Object>> denied = checkToken(token);
        if (denied != null) {
            return denied;
        }
        data.reset();
        return ResponseEntity.ok(flags.snapshot());
    }

    private ResponseEntity<Map<String, Object>> checkToken(String token) {
        if (adminToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "DEMO_ADMIN_TOKEN is not configured"));
        }
        if (token == null || !MessageDigest.isEqual(
                token.getBytes(StandardCharsets.UTF_8), adminToken.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "invalid demo token"));
        }
        return null;
    }
}
