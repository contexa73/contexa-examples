package io.contexa.contexaexampleidentitymfamulti;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.contexaexampleidentitymfamulti.controller.ApiController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityMfaMultiContractTest {

    @Test
    void applicationYmlNamesTheContexaModelAndTheOllamaProfileAGeneralOne() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${CONTEXA_DEDICATED_LLM_URL:http://127.0.0.1:18100}/v1", "priority: openai",
                "model: contexa-l1", "model: bge-m3");
        String ollama = new ClassPathResource("application-ollama.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(ollama).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}", "priority: ollama",
                "model: ${OLLAMA_CHAT_MODEL:qwen3:8b}", "context-length: 8192", "provider-call-timeout-ms: 120000", "llm-ms: 120000",
                "timeout-ms: 120000", "wait: 120s");
        assertThat(yml).contains("mode: ENFORCE");
    }

    @Test
    void homePageLinksBothAdminAndUserMfaFlows() throws Exception {
        String html = new ClassPathResource("templates/home.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("/admin/mfa/login");
        assertThat(html).contains("/user/mfa/login");
    }

    @Test
    void adminFlowRequiresSingleSecondaryFactorAndProtectsAdminResources() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/contexa/contexaexampleidentitymfamulti/config/SecurityConfig.java"));
        assertThat(source).contains(".requiredFactors(1)");
        assertThat(source).contains(".requestMatchers(\"/admin/dashboard\", \"/admin/api/**\").hasRole(\"ADMIN\")");
        assertThat(ApiController.class.getMethod("adminAudit").getAnnotation(Protectable.class)).isNotNull();
    }
}
