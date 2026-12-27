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
    void applicationYmlNamesTheContexaModelAndTheOllamaProfileAGeneralOne() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${CONTEXA_DEDICATED_LLM_URL:http://127.0.0.1:18100}/v1", "priority: openai",
                "model: contexa-l1", "model: bge-m3");
        String ollama = new ClassPathResource("application-ollama.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(ollama).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}", "priority: ollama",
                "model: ${OLLAMA_CHAT_MODEL:qwen3:8b}", "context-length: 8192", "provider-call-timeout-ms: 120000", "llm-ms: 120000",
                "timeout-ms: 120000", "wait: 120s");
        assertThat(yml).contains("mode: SHADOW");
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
