package io.contexa.contexaexamplelegacysystem;

import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.contexaexamplelegacysystem.legacy.controller.LegacyAuthController;
import io.contexa.contexaexamplelegacysystem.legacy.filter.LegacyAuthFilter;
import io.contexa.contexaexamplelegacysystem.protected_api.controller.ProtectedCustomerController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class LegacySystemContractTest {

    @Test
    void applicationYmlNamesTheContexaModelAndDisablesOsiv() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("base-url: ${CONTEXA_DEDICATED_LLM_URL:http://127.0.0.1:18100}/v1", "priority: openai",
                "model: contexa-l1", "model: bge-m3");
        String ollama = new ClassPathResource("application-ollama.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(ollama).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}", "priority: ollama",
                "model: ${OLLAMA_CHAT_MODEL:qwen3:8b}", "context-length: 8192", "provider-call-timeout-ms: 120000", "llm-ms: 120000",
                "timeout-ms: 120000", "wait: 120s");
        assertThat(yml).contains("open-in-view: false");
        assertThat(yml).contains("mode: SHADOW");
    }

    @Test
    void rootRedirectsSignedInUsersToDashboardInsteadOfAdminOnlyPage() {
        LegacyAuthController controller = new LegacyAuthController();
        MockHttpServletRequest unauthenticated = new MockHttpServletRequest();
        assertThat(controller.home(unauthenticated)).isEqualTo("redirect:/legacy/login");

        MockHttpServletRequest authenticated = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LegacyAuthFilter.SESSION_USER_KEY, "signed-in-user");
        authenticated.setSession(session);
        assertThat(controller.home(authenticated)).isEqualTo("redirect:/legacy/dashboard");
    }

    @Test
    void customerEndpointsDeclareAsyncAndSyncProtectable() throws Exception {
        Protectable listProtectable = ProtectedCustomerController.class.getMethod("getCustomers")
                .getAnnotation(Protectable.class);
        Protectable exportProtectable = ProtectedCustomerController.class.getMethod("exportCustomers")
                .getAnnotation(Protectable.class);

        assertThat(listProtectable).isNotNull();
        assertThat(listProtectable.sync()).isFalse();
        assertThat(exportProtectable).isNotNull();
        assertThat(exportProtectable.sync()).isTrue();
    }

    @Test
    void legacyAuthFilterRejectsUnauthenticatedApiRequestsWith401() throws Exception {
        var filter = new LegacyAuthFilter(
                new io.contexa.contexaexamplelegacysystem.legacy.service.LegacyUserService());
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/customers");
        req.setServletPath("/api/customers");
        var res = new org.springframework.mock.web.MockHttpServletResponse();
        var chain = new org.springframework.mock.web.MockFilterChain();
        filter.doFilter(req, res, chain);
        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(res.getContentAsString()).contains("Authentication required");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void legacyAuthFilterDoesNotInterceptContexaAdminMfaConfigEndpoint() throws Exception {
        var filter = new LegacyAuthFilter(
                new io.contexa.contexaexamplelegacysystem.legacy.service.LegacyUserService());
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/contexa/api/mfa/config");
        req.setServletPath("/contexa/api/mfa/config");
        var res = new org.springframework.mock.web.MockHttpServletResponse();
        var chain = new org.springframework.mock.web.MockFilterChain();
        filter.doFilter(req, res, chain);
        assertThat(res.getStatus()).isNotEqualTo(401);
        assertThat(chain.getRequest()).isSameAs(req);
    }

    @Test
    void legacyAuthFilterRememberMeReauthenticatesWithoutSession() throws Exception {
        var userService = new io.contexa.contexaexamplelegacysystem.legacy.service.LegacyUserService();
        var filter = new LegacyAuthFilter(userService);

        MockHttpServletRequest loginReq = new MockHttpServletRequest("POST", "/legacy/login");
        loginReq.setServletPath("/legacy/login");
        loginReq.setParameter("username", "park_dev");
        loginReq.setParameter("password", "dev123");
        loginReq.setParameter("rememberMe", "on");
        var loginRes = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(loginReq, loginRes, new org.springframework.mock.web.MockFilterChain());

        jakarta.servlet.http.Cookie rememberMe = loginRes.getCookie(LegacyAuthFilter.REMEMBER_ME_COOKIE);
        assertThat(rememberMe).isNotNull();
        assertThat(rememberMe.getValue()).isNotBlank();

        MockHttpServletRequest nextReq = new MockHttpServletRequest("GET", "/legacy/dashboard");
        nextReq.setServletPath("/legacy/dashboard");
        nextReq.setCookies(rememberMe);
        var nextRes = new org.springframework.mock.web.MockHttpServletResponse();
        var nextChain = new org.springframework.mock.web.MockFilterChain();
        filter.doFilter(nextReq, nextRes, nextChain);

        assertThat(nextChain.getRequest()).isSameAs(nextReq);
        assertThat(nextReq.getSession(false)).isNotNull();
        assertThat(nextReq.getSession(false).getAttribute(LegacyAuthFilter.SESSION_USER_KEY)).isNotNull();
    }

    @Test
    void dashboardDoesNotHardcodeAllowForHttp200AndLoadsContexaSdk() throws Exception {
        String html = new ClassPathResource("templates/legacy-dashboard.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("/contexa/admin");
        assertThat(html).contains("/js/contexa-mfa-sdk.js");
        assertThat(html).doesNotContain("<span class=\"status-ok\">ALLOW</span>");
    }

    @Test
    void legacyExampleDoesNotShipFakeChatModelFixture() {
        assertThat(new ClassPathResource("application-fake-chat.yml").exists()).isFalse();
        assertThat(org.springframework.util.ClassUtils.isPresent(
                "io.contexa.contexaexamplelegacysystem.legacy.config.LocalScenarioChatModelConfig",
                getClass().getClassLoader())).isFalse();
    }
}
