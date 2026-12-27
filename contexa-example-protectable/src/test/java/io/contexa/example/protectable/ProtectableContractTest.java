package io.contexa.example.protectable;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.example.protectable.domain.Order;
import io.contexa.example.protectable.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ProtectableContractTest {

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
    void testPageCreateOrderPayloadMatchesOrderEntityFields() throws Exception {
        Set<String> orderFields = Arrays.stream(Order.class.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
        assertThat(orderFields).contains("customerId", "productName", "amount");

        String js = new ClassPathResource("static/js/protectable-test.js").getContentAsString(StandardCharsets.UTF_8);
        assertThat(js).contains("customerId: customerId");
        assertThat(js).contains("productName: productName");
        assertThat(js).contains("amount: amount");
        assertThat(js).doesNotContain("quantity: quantity");

        String html = new ClassPathResource("templates/test/protectable-test.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("id=\"input-create-customer\"");
        assertThat(html).contains("id=\"input-product\"");
        assertThat(html).contains("id=\"input-amount\"");
        assertThat(html).contains("/js/contexa-mfa-sdk.js");
        assertThat(html).contains("/contexa/admin");
    }

    @Test
    void orderServiceDeclaresAllFourProtectablePatterns() throws Exception {
        Protectable p1 = OrderService.class.getMethod("findAll").getAnnotation(Protectable.class);
        Protectable p2 = OrderService.class.getMethod("findByCustomer", Long.class).getAnnotation(Protectable.class);
        Protectable p3 = OrderService.class.getMethod("createOrder", Order.class).getAnnotation(Protectable.class);
        Protectable p4 = OrderService.class.getMethod("deleteOrder", Long.class, Long.class).getAnnotation(Protectable.class);

        assertThat(p1).isNotNull();
        assertThat(p1.sync()).isFalse();
        assertThat(p2).isNotNull();
        assertThat(p2.ownerField()).isEqualTo("customerId");
        assertThat(p2.sync()).isFalse();
        assertThat(p3).isNotNull();
        assertThat(p3.sync()).isTrue();
        assertThat(p4).isNotNull();
        assertThat(p4.ownerField()).isEqualTo("customerId");
        assertThat(p4.sync()).isTrue();
    }
}
