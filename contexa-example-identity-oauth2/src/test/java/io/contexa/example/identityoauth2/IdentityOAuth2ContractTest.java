package io.contexa.example.identityoauth2;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.example.identityoauth2.controller.SecurityTestController;
import io.contexa.example.identityoauth2.controller.TokenTestController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityOAuth2ContractTest {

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
    void allTokenTestJsEndpointsExistInControllers() throws Exception {
        String js = new ClassPathResource("static/js/token-test.js").getContentAsString(StandardCharsets.UTF_8);
        assertThat(js).contains("/api/token-test/refresh");
        assertThat(js).contains("/api/token-test/validate");
        assertThat(js).contains("/api/token-test/userinfo");
        assertThat(js).contains("/api/security-test/normal/");
        assertThat(js).contains("/api/security-test/sensitive/");
        assertThat(js).contains("/api/security-test/critical/");

        assertThat(TokenTestController.class.isAnnotationPresent(
                org.springframework.boot.autoconfigure.condition.ConditionalOnBean.class)).isFalse();
        assertThat(TokenTestController.class.getAnnotation(RequestMapping.class).value()).contains("/api/token-test");
        assertThat(TokenTestController.class.getMethod("refresh", java.util.Map.class)
                .getAnnotation(PostMapping.class).value()).contains("/refresh");
        assertThat(TokenTestController.class.getMethod("validate", String.class)
                .getAnnotation(GetMapping.class).value()).contains("/validate");
        assertThat(TokenTestController.class.getMethod("userinfo", String.class)
                .getAnnotation(GetMapping.class).value()).contains("/userinfo");

        assertThat(SecurityTestController.class.getAnnotation(RequestMapping.class).value()).contains("/api/security-test");
        assertThat(SecurityTestController.class.getMethod("normalResource", String.class)
                .getAnnotation(Protectable.class)).isNotNull();
        assertThat(SecurityTestController.class.getMethod("sensitiveResource", String.class)
                .getAnnotation(Protectable.class)).isNotNull();
        Protectable critical = SecurityTestController.class.getMethod("criticalResource", String.class)
                .getAnnotation(Protectable.class);
        assertThat(critical).isNotNull();
        assertThat(critical.sync()).isTrue();

        String securityConfig = java.nio.file.Files.readString(
                java.nio.file.Path.of("src/main/java/io/contexa/example/identityoauth2/config/SecurityConfig.java"));
        assertThat(securityConfig).contains("\"/api/token-test/refresh\"");
        assertThat(securityConfig).contains("\"/api/health\"");
        String html = new ClassPathResource("templates/test/token-test.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("/contexa/admin");
        assertThat(html).contains("/js/contexa-mfa-sdk.js");
    }
}
