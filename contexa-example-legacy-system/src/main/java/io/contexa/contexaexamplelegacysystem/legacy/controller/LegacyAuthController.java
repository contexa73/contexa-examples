package io.contexa.contexaexamplelegacysystem.legacy.controller;

import io.contexa.contexaexamplelegacysystem.legacy.filter.LegacyAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Legacy login/logout pages. No Spring Security involved.
 */
@Controller
public class LegacyAuthController {

    @GetMapping("/")
    public String home(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LegacyAuthFilter.SESSION_USER_KEY) != null) {
            return "redirect:/legacy/dashboard";
        }else{
            return "redirect:/legacy/login";
        }
    }

    @GetMapping("/legacy/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if ("invalid".equals(error)) {
            model.addAttribute("error", "Invalid username or password");
        }
        if ("true".equals(logout)) {
            model.addAttribute("message", "Logged out successfully");
        }
        return "legacy-login";
    }
}
