package io.contexa.contexaexampleidentitymfamulti.controller;

import io.contexa.contexacommon.annotation.Protectable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ApiController {

    @GetMapping("/api/profile")
    public Map<String, Object> profile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<String> authorities = auth != null ? auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList() : List.of("ROLE_ANONYMOUS");
        String username = auth != null ? auth.getName() : "anonymousUser";
        return Map.of(
                "username", username,
                "authorities", authorities,
                "authMethod", "Multi MFA"
        );
    }

    /**
     * Lives under the Admin MFA flow's urlPrefix (/admin/**) so the Admin SecurityFilterChain
     * loads the authenticated session and enforces both ROLE_ADMIN and @Protectable.
     */
    @Protectable
    @GetMapping("/admin/api/audit")
    public Map<String, Object> adminAudit() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return Map.of(
                "resource", "admin-audit",
                "user", auth != null ? auth.getName() : "anonymous"
        );
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
