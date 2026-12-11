package io.contexa.contexaexampleidentitymfamulti;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.contexaexampleidentitymfamulti.controller.ApiController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityMfaMultiContractTest {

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
