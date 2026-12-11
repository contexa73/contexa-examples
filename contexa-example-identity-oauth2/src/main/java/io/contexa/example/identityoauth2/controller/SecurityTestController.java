package io.contexa.example.identityoauth2.controller;

import io.contexa.contexacommon.annotation.Protectable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Protected resource endpoints called by /test/token with an OAuth2 Bearer access token.
 */
@RestController
@RequestMapping("/api/security-test")
public class SecurityTestController {

    @Protectable
    @GetMapping("/normal/{resourceId}")
    public Map<String, Object> normalResource(@PathVariable String resourceId) {
        return payload("NORMAL", resourceId);
    }

    @Protectable
    @GetMapping("/sensitive/{resourceId}")
    public Map<String, Object> sensitiveResource(@PathVariable String resourceId) {
        return payload("SENSITIVE", resourceId);
    }

    @Protectable(sync = true)
    @GetMapping("/critical/{resourceId}")
    public Map<String, Object> criticalResource(@PathVariable String resourceId) {
        return payload("CRITICAL", resourceId);
    }

    private Map<String, Object> payload(String tier, String resourceId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "anonymousUser";
        return Map.of(
                "tier", tier,
                "resourceId", resourceId,
                "username", username,
                "authMethod", "OAuth2/JWT",
                "timestamp", Instant.now().toString()
        );
    }
}
