package io.contexa.example.identitymfa.controller;

import io.contexa.contexacommon.annotation.Protectable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    @GetMapping("/profile")
    public Map<String, Object> profile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        return Map.of(
                "username", auth.getName(),
                "authorities", authorities,
                "authMethod", "MFA"
        );
    }

    /**
     * Async @Protectable endpoint: returns immediately while AI evaluates in the background.
     * In ENFORCE mode, any CHALLENGE/BLOCK decision is enforced on subsequent requests
     * and redirects to this app's custom MFA step-up flow.
     */
    @Protectable
    @GetMapping("/protected/report")
    public Map<String, Object> protectedReport() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return Map.of(
                "resource", "protected-report",
                "mode", "async",
                "user", auth != null ? auth.getName() : "anonymous",
                "status", "ok"
        );
    }

    /**
     * Sync @Protectable endpoint: blocks until the AI decision completes before executing.
     * In ENFORCE mode, a CHALLENGE decision triggers immediate custom MFA step-up verification.
     */
    @Protectable(sync = true)
    @PostMapping("/protected/transfer")
    public Map<String, Object> protectedTransfer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return Map.of(
                "resource", "protected-transfer",
                "mode", "sync",
                "user", auth != null ? auth.getName() : "anonymous",
                "transferred", true
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
