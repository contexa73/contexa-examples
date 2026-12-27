package io.contexa.contexaexampledocuments.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** The pages. Every screen is the same page; its script shows the one the address names. */
@Controller
class PageController {

    @GetMapping("/")
    String home() {
        return "redirect:/documents";
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping({"/documents", "/timing", "/compare", "/records", "/agent"})
    String screen() {
        return "app";
    }
}
