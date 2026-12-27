package io.contexa.example.identitymfa;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.example.identitymfa.controller.ApiController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityMfaContractTest {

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
    void customMfaTemplatesAndProtectedEndpointsExist() throws Exception {
        assertThat(new ClassPathResource("templates/custom/custom-login.html").exists()).isTrue();
        assertThat(new ClassPathResource("templates/custom/mfa-ott-request.html").exists()).isTrue();
        assertThat(new ClassPathResource("templates/custom/mfa-ott-verify.html").exists()).isTrue();
        assertThat(new ClassPathResource("templates/custom/mfa-passkey.html").exists()).isTrue();
        String dashboard = new ClassPathResource("templates/dashboard.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(dashboard).contains("/js/contexa-mfa-sdk.js");
        assertThat(dashboard).contains("/api/protected/report");
        assertThat(dashboard).contains("/api/protected/transfer");

        Protectable asyncEp = ApiController.class.getMethod("protectedReport").getAnnotation(Protectable.class);
        Protectable syncEp = ApiController.class.getMethod("protectedTransfer").getAnnotation(Protectable.class);
        assertThat(asyncEp).isNotNull();
        assertThat(asyncEp.sync()).isFalse();
        assertThat(syncEp).isNotNull();
        assertThat(syncEp.sync()).isTrue();
    }

    @Test
    void securityConfigRequiresSingleSecondaryFactorSoNewUsersWithoutPasskeyCanSignInWithOtt() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/contexa/example/identitymfa/config/SecurityConfig.java"));
        assertThat(source).contains(".requiredFactors(1)");
    }
}
