package io.contexa.contexaexamplelegacysystem.customer;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The customers of the company; LegacyAuthFilter lets signed-in users only through. */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    @GetMapping
    public List<Map<String, Object>> getCustomers() {
        return List.of(
                Map.of("id", "C001", "name", "Acme Corp", "revenue", "12,500,000 KRW",
                        "contact", "kim@acme.com", "tier", "Enterprise"),
                Map.of("id", "C002", "name", "GlobalTech", "revenue", "8,200,000 KRW",
                        "contact", "park@globaltech.com", "tier", "Premium"),
                Map.of("id", "C003", "name", "DataFlow Inc", "revenue", "5,100,000 KRW",
                        "contact", "lee@dataflow.com", "tier", "Standard"));
    }

    @GetMapping("/export")
    public Map<String, Object> exportCustomers() {
        return Map.of("totalRecords", 3, "sensitiveFields", List.of("revenue", "contact"));
    }
}
