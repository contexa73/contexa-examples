package io.contexa.example.cloud.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CloudDashboardController {

    private final Environment environment;
    private final String nodeId;

    public CloudDashboardController(
            Environment environment,
            @Value("${contexa.example.node-id:${NODE_ID:local}}") String nodeId) {
        this.environment = environment;
        this.nodeId = nodeId;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpServletRequest request, Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String[] profiles = environment.getActiveProfiles();
        String activeProfile = profiles.length > 0 ? String.join(", ", profiles) : "default";
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || forwardedFor.isBlank()) {
            forwardedFor = request.getRemoteAddr();
        }

        model.addAttribute("nodeId", nodeId);
        model.addAttribute("username", auth != null ? auth.getName() : "anonymous");
        model.addAttribute("profile", activeProfile);
        model.addAttribute("forwardedFor", forwardedFor);

        Object csrfAttr = request.getAttribute(CsrfToken.class.getName());
        if (csrfAttr instanceof CsrfToken csrfToken) {
            model.addAttribute("csrfToken", csrfToken.getToken());
            model.addAttribute("csrfHeaderName", csrfToken.getHeaderName());
            model.addAttribute("csrfParameterName", csrfToken.getParameterName());
        }
        return "dashboard";
    }
}
