package io.contexa.example.identitymfa;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.example.identitymfa.controller.ApiController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityMfaContractTest {

    @Test
    void applicationYmlDefinesLocalOllamaContextTimeoutsAndEnforceMode() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}");
        assertThat(yml).contains("context-length: 8192");
        assertThat(yml).contains("provider-call-timeout-ms: 120000");
        assertThat(yml).contains("llm-ms: 120000");
        assertThat(yml).contains("timeout-ms: 120000");
        assertThat(yml).contains("mode: ENFORCE");
        assertThat(yml).contains("wait: 120s");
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
