package io.contexa.contexaexampledocuments;

import io.contexa.contexacommon.annotation.EnableAISecurity;
import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.contexacommon.security.bridge.SecurityMode;
import io.contexa.contexaexampledocuments.agent.ProtectedDrawingHistory;
import io.contexa.contexaexampledocuments.document.Document;
import io.contexa.contexaexampledocuments.document.ProtectedDocuments;
import io.contexa.contexaexampledocuments.document.RequestFacts;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentsContractTest {

    private static final Document DESIGN = new Document(31, "HX-310", "DESIGN", "HX-310 관판 도면",
            "HX-310 tube sheet drawing", "design drawing", "Thermal Design Team", "INTERNAL");
    private static final Document HR = new Document(57, "HX-310", "HR", "HX-310 팀원 인사 평가 결과 (인사팀 한정)",
            "HX-310 team performance review results (HR only)", "HR document", "HR Division", "CONFIDENTIAL");

    @Test
    void applicationKeepsItsOwnSignIn() {
        assertThat(DocumentsApplication.class.getAnnotation(EnableAISecurity.class).mode()).isEqualTo(SecurityMode.SANDBOX);
    }

    @Test
    void applicationYmlNamesTheContexaModelAndTheOllamaProfileAGeneralOne() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${CONTEXA_DEDICATED_LLM_URL:http://127.0.0.1:18100}/v1", "priority: openai",
                "model: contexa-l1", "model: bge-m3", "open-in-view: false",
                "mode: ENFORCE", "fail-on-email-error: false", "escalate-high-risk-async-to-sync: false");
        String ollama = new ClassPathResource("application-ollama.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(ollama).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}", "priority: ollama",
                "model: ${OLLAMA_CHAT_MODEL:qwen3:8b}", "context-length: 8192", "provider-call-timeout-ms: 120000", "llm-ms: 120000",
                "timeout-ms: 120000", "wait: 120s");
    }

    @Test
    void downloadsAreDecidedBesideOrBeforeTheMethod() throws Exception {
        assertDecision(ProtectedDocuments.class.getMethod("read", Document.class).getAnnotation(Protectable.class), false, "READ");
        assertDecision(ProtectedDocuments.class.getMethod("readAfterDecision", Document.class)
                .getAnnotation(Protectable.class), true, "READ");
        assertDecision(ProtectedDocuments.class.getMethod("archive", String.class, String.class)
                .getAnnotation(Protectable.class), false, "EXPORT");
        assertDecision(ProtectedDocuments.class.getMethod("archiveAfterDecision", String.class, String.class)
                .getAnnotation(Protectable.class), true, "EXPORT");
    }

    @Test
    void confidentialFilesAreDecidedEachTime() throws Exception {
        Protectable read = ProtectedDocuments.class.getMethod("readConfidential", Document.class).getAnnotation(Protectable.class);
        assertDecision(read, false, "READ");
        assertThat(read.exportSensitive()).isTrue();
        assertThat(HR.confidential()).isTrue();
        assertThat(DESIGN.confidential()).isFalse();
    }

    @Test
    void exportOfAnAgentIsDecidedBeforeTheMethod() throws Exception {
        Protectable export = ProtectedDrawingHistory.class.getMethod("export", String.class, int.class)
                .getAnnotation(Protectable.class);
        assertThat(export.sync()).isTrue();
        assertThat(export.actions()).containsExactly("EXPORT");
    }

    @Test
    void requestStatesTheFactsOfTheDocumentTable() {
        MockHttpServletRequest design = new MockHttpServletRequest();
        RequestFacts.document(design, DESIGN);
        assertThat(design.getAttribute("ctxa.context.resourceScope")).isEqualTo("projectKey=HX-310");
        assertThat(design.getAttribute("ctxa.context.resourceCategory")).isEqualTo("PROJECT_DOCUMENTS");
        assertThat(design.getAttribute("ctxa.context.isSensitiveResource")).isEqualTo(false);
        assertThat(design.getAttribute("ctxa.context.requestItems")).isEqualTo(1);

        MockHttpServletRequest hr = new MockHttpServletRequest();
        RequestFacts.document(hr, HR);
        assertThat(hr.getAttribute("ctxa.context.resourceScope")).isEqualTo("department=HR-DIVISION");
        assertThat(hr.getAttribute("ctxa.context.resourceCategory")).isEqualTo("HR_DOCUMENTS");
        assertThat(hr.getAttribute("ctxa.context.isSensitiveResource")).isEqualTo(true);
        assertThat(hr.getAttribute("ctxa.context.resourceBusinessLabel").toString()).contains("(HR only)", "HR Division");
    }

    @Test
    void screensReadTheDecisionFromTheServer() throws Exception {
        String js = new ClassPathResource("static/js/app.js").getContentAsString(StandardCharsets.UTF_8);
        assertThat(js).contains("/example-tools/state", "/contexa/admin/blacklist", "/contexa/step-up",
                "/contexa/agent-confirmations/");
        String html = new ClassPathResource("templates/app.html").getContentAsString(StandardCharsets.UTF_8);
        for (String action : List.of("ALLOW", "CHALLENGE", "BLOCK")) {
            assertThat(html).doesNotContain(action);
        }
    }

    private static void assertDecision(Protectable protectable, boolean before, String action) {
        assertThat(protectable.sync()).isEqualTo(before);
        assertThat(protectable.actions()).containsExactly(action);
    }
}
