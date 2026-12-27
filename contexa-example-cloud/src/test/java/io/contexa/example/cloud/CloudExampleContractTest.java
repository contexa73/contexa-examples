package io.contexa.example.cloud;

import io.contexa.contexacommon.annotation.EnableAISecurity;
import io.contexa.contexacommon.annotation.Protectable;
import io.contexa.contexacommon.enums.AuthType;
import io.contexa.contexacommon.properties.AuthContextProperties;
import io.contexa.contexacommon.security.bridge.SecurityMode;
import io.contexa.contexaiam.security.xacml.pep.CustomDynamicAuthorizationManager;
import io.contexa.contexaidentity.security.core.adapter.state.oauth2.OAuth2RequestScope;
import io.contexa.contexaidentity.security.core.adapter.state.oauth2.OAuth2StateConfigurer;
import io.contexa.contexaidentity.security.core.config.AuthenticationFlowConfig;
import io.contexa.contexaidentity.security.core.config.PlatformConfig;
import io.contexa.contexaidentity.security.core.dsl.IdentityDslRegistry;
import io.contexa.contexaidentity.security.service.AuthUrlProvider;
import io.contexa.contexaidentity.security.service.ott.ContexaOneTimeTokens;
import io.contexa.contexaidentity.security.service.ott.EmailOneTimeTokenService;
import io.contexa.example.cloud.config.CloudHybridSecurityConfig;
import io.contexa.example.cloud.config.CloudOAuth2MfaSecurityConfig;
import io.contexa.example.cloud.config.CloudSessionSecurityConfig;
import io.contexa.example.cloud.controller.CloudApiController;
import io.contexa.example.cloud.controller.CloudDashboardController;
import io.contexa.example.cloud.filter.NodeHeaderFilter;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.web.bind.annotation.GetMapping;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CloudExampleContractTest {

    @Test
    void applicationEnablesFullAiSecurityMode() {
        EnableAISecurity annotation = CloudExampleApplication.class.getAnnotation(EnableAISecurity.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.mode()).isEqualTo(SecurityMode.FULL);
    }

    @Test
    void applicationYmlDefinesDistributedModeTrustedProxiesContexaModelAndEnforce() throws Exception {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(yml).contains("port: 8080");
        assertThat(yml).contains("forward-headers-strategy: framework");
        assertThat(yml).contains("mode: distributed");
        assertThat(yml).contains("mode: ENFORCE");
        assertThat(yml).contains("127.0.0.1/32");
        assertThat(yml).contains("172.16.0.0/12");
        assertThat(yml).contains("192.168.0.0/16");
        assertThat(yml).contains("10.0.0.0/8");
        assertThat(yml).contains("base-url: ${CONTEXA_DEDICATED_LLM_URL:http://127.0.0.1:18100}/v1", "priority: openai",
                "model: contexa-l1", "model: bge-m3");
        String ollama = new ClassPathResource("application-ollama.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(ollama).contains("base-url: ${OLLAMA_BASE_URL:http://localhost:11434}", "priority: ollama",
                "model: ${OLLAMA_CHAT_MODEL:qwen3:8b}", "context-length: 8192", "provider-call-timeout-ms: 120000", "llm-ms: 120000",
                "timeout-ms: 120000", "wait: 120s");
        assertThat(yml).contains("access-token-validity: ${ACCESS_TOKEN_VALIDITY_MS:3600000}");
        assertThat(yml).contains("cookie-secure: ${COOKIE_SECURE:false}");
        assertThat(yml).contains("cookie-same-site: Lax");
        assertThat(yml).contains("issuer-uri: ${OAUTH2_ISSUER_URI:http://localhost:8090}");
        assertThat(yml).contains("rp-id: ${PASSKEY_RP_ID:localhost}");
        assertThat(yml).contains("allowed-origins: ${PASSKEY_ALLOWED_ORIGINS:http://localhost:8090}");
        assertThat(new ClassPathResource("example-jwk.p12").exists()).isTrue();
    }

    @Test
    void profileYamlFilesConfigureAnthropicAndThreeAuthModesWithoutLegacyModelsOrSecrets() throws Exception {
        String anthropic = new ClassPathResource("application-anthropic.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(anthropic).contains("chat: anthropic");
        assertThat(anthropic).contains("embedding: openai");
        assertThat(anthropic).contains("claude-haiku-5-5");
        assertThat(anthropic).contains("claude-sonnet-5-5");
        assertThat(anthropic).contains("text-embedding-3-small");
        assertThat(anthropic).contains("base-url: ${ANTHROPIC_BASE_URL:https://api.anthropic.com}");
        assertThat(anthropic).contains("base-url: ${OPENAI_BASE_URL:https://api.openai.com/v1}");
        assertThat(anthropic).contains("anthropic-proxy:");
        assertThat(anthropic).doesNotContain("gpt-4o-mini");
        assertThat(anthropic).doesNotContain("sk-ant-");
        assertThat(anthropic).doesNotContain("sk-proj-");

        String oauth2Mfa = new ClassPathResource("application-cloud-oauth2-mfa.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(oauth2Mfa).contains("state-type: OAUTH2");
        assertThat(oauth2Mfa).contains("token-transport-type: COOKIE");
        assertThat(oauth2Mfa).contains("oauth2-server-mode: COMBINED");

        String session = new ClassPathResource("application-cloud-session.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(session).contains("state-type: SESSION");

        String hybrid = new ClassPathResource("application-cloud-hybrid.yml").getContentAsString(StandardCharsets.UTF_8);
        assertThat(hybrid).contains("state-type: OAUTH2");
        assertThat(hybrid).contains("token-transport-type: HEADER");
        assertThat(hybrid).contains("oauth2-server-mode: COMBINED");
    }

    @Test
    void oauth2MfaSecurityConfigBuildsSingleMfaFlowWithOttAndPasskey() throws Exception {
        CloudOAuth2MfaSecurityConfig config =
                new CloudOAuth2MfaSecurityConfig(mock(CustomDynamicAuthorizationManager.class));

        PlatformConfig platformConfig = config.platformDslConfig(newRegistry());

        assertThat(platformConfig.getFlows()).hasSize(1);
        AuthenticationFlowConfig flow = platformConfig.getFlows().get(0);
        assertThat(flow.getRegisteredFactorOptions()).containsOnlyKeys(AuthType.MFA_OTT, AuthType.MFA_PASSKEY);
    }

    @Test
    void sessionSecurityConfigBuildsSingleMfaFlowWithOttAndPasskey() throws Exception {
        CloudSessionSecurityConfig config =
                new CloudSessionSecurityConfig(mock(CustomDynamicAuthorizationManager.class));

        PlatformConfig platformConfig = config.platformDslConfig(newRegistry());

        assertThat(platformConfig.getFlows()).hasSize(1);
        AuthenticationFlowConfig flow = platformConfig.getFlows().get(0);
        assertThat(flow.getRegisteredFactorOptions()).containsOnlyKeys(AuthType.MFA_OTT, AuthType.MFA_PASSKEY);
    }

    @Test
    void hybridSecurityConfigBuildsOrderedTokenScopedRestFlowAndMfaSessionFlow() throws Exception {
        CloudHybridSecurityConfig config =
                new CloudHybridSecurityConfig(mock(CustomDynamicAuthorizationManager.class));

        PlatformConfig platformConfig = config.platformDslConfig(newRegistry());

        List<AuthenticationFlowConfig> flows = platformConfig.getFlows();
        assertThat(flows).hasSize(2);
        assertThat(flows.get(0).getOrder()).isEqualTo(50);
        assertThat(flows.get(1).getOrder()).isEqualTo(100);

        Customizer<OAuth2StateConfigurer> oauth2Customizer =
                flows.get(0).stateCustomizer(OAuth2StateConfigurer.class);
        OAuth2StateConfigurer stateConfigurer = new OAuth2StateConfigurer();
        oauth2Customizer.customize(stateConfigurer);
        assertThat(stateConfigurer.getRequestScope()).isEqualTo(OAuth2RequestScope.TOKEN_REQUESTS);
        assertThat(flows.get(1).getRegisteredFactorOptions()).containsOnlyKeys(AuthType.MFA_OTT);
    }

    @Test
    void protectableEndpointsDashboardTemplateAndNodeHeaderFilterMatchContract() throws Exception {
        Protectable reports = CloudApiController.class.getMethod("reports").getAnnotation(Protectable.class);
        Protectable transfers = CloudApiController.class.getMethod("transfers", Map.class).getAnnotation(Protectable.class);
        assertThat(reports).isNotNull();
        assertThat(reports.sync()).isFalse();
        assertThat(transfers).isNotNull();
        assertThat(transfers.sync()).isTrue();

        assertThat(CloudDashboardController.class.getMethod("home").getAnnotation(GetMapping.class).value())
                .contains("/");
        assertThat(new CloudDashboardController(new MockEnvironment(), "app-1").home())
                .isEqualTo("redirect:/dashboard");

        NodeHeaderFilter filter = new NodeHeaderFilter("app-2");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest(), response, new MockFilterChain());
        assertThat(response.getHeader(NodeHeaderFilter.HEADER_NAME)).isEqualTo("app-2");

        String dashboard = new ClassPathResource("templates/dashboard.html").getContentAsString(StandardCharsets.UTF_8);
        assertThat(dashboard).contains("/js/contexa-mfa-sdk.js");
        assertThat(dashboard).contains("name=\"_csrf\"");
        assertThat(dashboard).contains("/api/whoami");
        assertThat(dashboard).contains("/api/reports");
        assertThat(dashboard).contains("/api/transfers");
        assertThat(dashboard).contains("/webauthn/register");
        assertThat(dashboard).contains("/contexa/admin");
        assertThat(dashboard).contains("/logout");

        String compose = Files.readString(Path.of("docker-compose.yml"), StandardCharsets.UTF_8);
        assertThat(compose).contains("mem_limit: 1g");
        assertThat(compose).contains("mem_limit: 512m");
        assertThat(compose).contains("mem_limit: 1536m");
        assertThat(compose).contains("mem_limit: 256m");
        assertThat(compose.split("mem_limit:").length - 1).isEqualTo(7);
    }

    private IdentityDslRegistry<HttpSecurity> newRegistry() {
        ApplicationContext context = mock(ApplicationContext.class);
        AuthContextProperties authProps = new AuthContextProperties();
        authProps.getUrls().getFactors().getPasskey().setAllowedOrigins("http://localhost:8090");
        when(context.getClassLoader()).thenReturn(getClass().getClassLoader());
        when(context.getBean(AuthUrlProvider.class)).thenReturn(new AuthUrlProvider(authProps));
        when(context.getBean(AuthContextProperties.class)).thenReturn(authProps);
        when(context.getBean("contexaObjectMapper", ObjectMapper.class)).thenReturn(new ObjectMapper());
        ContexaOneTimeTokens tokens = mock(ContexaOneTimeTokens.class);
        when(tokens.service()).thenReturn(mock(EmailOneTimeTokenService.class));
        when(context.getBean(ContexaOneTimeTokens.BEAN_NAME, ContexaOneTimeTokens.class)).thenReturn(tokens);
        when(context.getEnvironment()).thenReturn(new MockEnvironment());
        return new IdentityDslRegistry<>(context);
    }
}
