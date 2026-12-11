package io.contexa.example.identitydsl;

import io.contexa.example.identitydsl.controller.DashboardController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityDslContractTest {

    @Test
    void applicationYmlDefinesLocalOllamaContextTimeoutsAndBaseUrl() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}");
        assertThat(yml).contains("context-length: 8192");
        assertThat(yml).contains("provider-call-timeout-ms: 120000");
        assertThat(yml).contains("llm-ms: 120000");
        assertThat(yml).contains("timeout-ms: 120000");
        assertThat(yml).contains("mode: SHADOW");
        assertThat(yml).contains("wait: 120s");
    }

    @Test
    void dashboardDescribesFormAndRestFlowsWithoutMfaCopyError() throws Exception {
        String html = new ClassPathResource("templates/dashboard.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).doesNotContain("Passkey (secondary)");
        assertThat(html).contains("/api/login");
        assertThat(html).contains("/login");
    }

    @Test
    void rootMappingAndSecurityConfigMatchDashboardAndPublicHealth() throws Exception {
        DashboardController controller = new DashboardController();
        assertThat(DashboardController.class.getMethod("home").getAnnotation(GetMapping.class).value()).contains("/");
        assertThat(controller.home()).isEqualTo("redirect:/dashboard");

        String securityConfig = Files.readString(Path.of("src/main/java/io/contexa/example/identitydsl/config/SecurityConfig.java"));
        assertThat(securityConfig).contains(".defaultSuccessUrl(\"/dashboard\")");
        assertThat(securityConfig).contains("\"/api/health\"");
    }
}
