package io.contexa.example.quickstart;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.example.quickstart.controller.HelloController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class QuickstartContractTest {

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
    void loginPageAdvertisesActualSeedPassword() throws Exception {
        String html = new ClassPathResource("templates/login.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).doesNotContain("user / password");
        assertThat(html).contains("1111");
    }

    @Test
    void helloEndpointsMatchReadmeContract() throws Exception {
        HelloController controller = new HelloController();
        assertThat(HelloController.class.getMethod("hello").getAnnotation(Protectable.class)).isNotNull();
        Map<String, String> hello = controller.hello();
        assertThat(hello).containsEntry("message", "Hello from Contexa!");
        assertThat(controller.helloName("Contexa")).containsEntry("message", "Hello, Contexa!");
        assertThat(controller.health()).containsEntry("status", "UP");
    }

    @Test
    void testPageLoadsContexaSdkAndAdminConsoleLink() throws Exception {
        String html = new ClassPathResource("templates/test/quickstart-test.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("/js/contexa-mfa-sdk.js");
        assertThat(html).contains("/contexa/admin");
    }
}
