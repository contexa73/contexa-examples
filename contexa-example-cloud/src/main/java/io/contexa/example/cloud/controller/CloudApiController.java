package io.contexa.example.cloud.controller;

import io.contexa.contexacommon.annotation.Protectable;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CloudApiController {

    private final Environment environment;
    private final String nodeId;

    public CloudApiController(
            Environment environment,
            @Value("${contexa.example.node-id:${NODE_ID:local}}") String nodeId) {
        this.environment = environment;
        this.nodeId = nodeId;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("node", nodeId);
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    @GetMapping("/whoami")
    public Map<String, Object> whoami(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<String> authorities = auth != null
                ? auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList()
                : List.of();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("authenticated", auth != null && auth.isAuthenticated());
        body.put("username", currentUsername());
        body.put("authorities", authorities);
        body.put("node", nodeId);
        body.put("remoteAddr", request.getRemoteAddr());
        body.put("forwardedFor", request.getHeader("X-Forwarded-For"));
        body.put("profiles", Arrays.asList(environment.getActiveProfiles()));
        return body;
    }

    /**
     * Asynchronous {@link Protectable} read endpoint. Contexa evaluates the request with the real LLM
     * and shares the resulting decision across nodes through Redis/Kafka in distributed mode.
     */
    @Protectable
    @GetMapping("/reports")
    public Map<String, Object> reports() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("resource", "reports");
        body.put("mode", "async");
        body.put("node", nodeId);
        body.put("user", currentUsername());
        body.put("items", List.of(
                Map.of("id", "RPT-101", "title", "Quarterly Access Summary"),
                Map.of("id", "RPT-102", "title", "Cluster Audit Overview")
        ));
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    /**
     * Synchronous {@link Protectable} write endpoint. Waits for the real Contexa AI verdict before
     * returning so CHALLENGE/BLOCK/ESCALATE takes effect before execution.
     */
    @Protectable(sync = true)
    @PostMapping("/transfers")
    public Map<String, Object> transfers(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> input = payload != null ? payload : Collections.emptyMap();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("resource", "transfers");
        body.put("mode", "sync");
        body.put("node", nodeId);
        body.put("user", currentUsername());
        body.put("status", "executed");
        body.put("amount", input.getOrDefault("amount", 100));
        body.put("currency", input.getOrDefault("currency", "USD"));
        body.put("recipient", input.getOrDefault("recipient", "treasury-internal"));
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    @PostMapping("/echo")
    public Map<String, Object> echo(
            @RequestBody(required = false) Map<String, Object> payload,
            HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("node", nodeId);
        body.put("user", currentUsername());
        body.put("forwardedFor", request.getHeader("X-Forwarded-For"));
        body.put("received", payload != null ? payload : Collections.emptyMap());
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "anonymous";
    }
}
