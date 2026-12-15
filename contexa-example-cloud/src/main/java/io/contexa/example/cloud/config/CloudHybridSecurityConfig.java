package io.contexa.example.cloud.config;

import io.contexa.contexaiam.security.xacml.pep.CustomDynamicAuthorizationManager;
import io.contexa.contexaidentity.security.core.adapter.state.oauth2.OAuth2RequestScope;
import io.contexa.contexaidentity.security.core.config.PlatformConfig;
import io.contexa.contexaidentity.security.core.dsl.IdentityDslRegistry;
import io.contexa.contexaidentity.security.core.dsl.common.SafeHttpCustomizer;
import io.contexa.example.cloud.filter.NodeHeaderFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Hybrid cloud security DSL configuration ({@code cloud-hybrid} profile):
 * <ul>
 *     <li>Order 50: REST flow ({@code /api/login}) backed by OAuth2 {@code HEADER} transport with
 *         {@link OAuth2RequestScope#TOKEN_REQUESTS}, so it handles Bearer token requests, authorization
 *         server endpoints, and {@code /api/login} without shadowing browser requests.</li>
 *     <li>Order 100: MFA (form password + OTT) flow backed by HTTP sessions for interactive pages
 *         and session-authenticated browser API calls.</li>
 * </ul>
 *
 * <p>No {@code securityMatcher} is applied in {@code global(...)}, so each chain keeps its own matcher
 * and {@code anyRequest()} applies strictly within that chain's authorization rules.
 */
@Configuration
@EnableWebSecurity
@Profile("cloud-hybrid")
@RequiredArgsConstructor
public class CloudHybridSecurityConfig {

    private final CustomDynamicAuthorizationManager customDynamicAuthorizationManager;

    @Value("${contexa.auth.urls.factors.passkey.allowed-origins:http://localhost:8090}")
    private String allowedOrigins = "http://localhost:8090";

    @Bean
    public PlatformConfig platformDslConfig(IdentityDslRegistry<HttpSecurity> registry) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.sameSite("Lax"));
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        SafeHttpCustomizer<HttpSecurity> globalHttpCustomizer = http -> http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfHandler))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                        .contentTypeOptions(Customizer.withDefaults())
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
                .authorizeHttpRequests(authReq -> authReq
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/", "/error", "/api/health", "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/oauth2/**", "/.well-known/**", "/api/auth/**").permitAll()
                        .anyRequest().access(customDynamicAuthorizationManager));

        return registry
                .global(globalHttpCustomizer)
                .rest(rest -> rest
                        .order(50)
                        .loginProcessingUrl("/api/login")
                        .rawHttp(http -> http.securityMatcher("/api/**")))
                .oauth2(oauth2 -> oauth2.requestScope(OAuth2RequestScope.TOKEN_REQUESTS))
                .mfa(mfa -> mfa
                        .order(100)
                        .primaryAuthentication(auth -> auth
                                .formLogin(form -> form.defaultSuccessUrl("/dashboard")))
                        .ott(Customizer.withDefaults())
                        .requiredFactors(1))
                .session(Customizer.withDefaults())
                .build();
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "X-XSRF-TOKEN", "X-CSRF-TOKEN", "X-Requested-With"));
        config.setExposedHeaders(List.of(NodeHeaderFilter.HEADER_NAME));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
