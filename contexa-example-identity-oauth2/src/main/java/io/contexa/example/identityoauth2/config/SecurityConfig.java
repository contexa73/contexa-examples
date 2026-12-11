package io.contexa.example.identityoauth2.config;

import io.contexa.contexaiam.security.xacml.pep.CustomDynamicAuthorizationManager;
import io.contexa.contexaidentity.security.core.config.PlatformConfig;
import io.contexa.contexaidentity.security.core.dsl.IdentityDslRegistry;
import io.contexa.contexaidentity.security.core.dsl.common.SafeHttpCustomizer;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

/**
 * OAuth2 JWT stateless authentication example.
 *
 * Uses .form().oauth2() instead of .form().session().
 * After form login, the authenticated_user grant type issues a JWT.
 * Subsequent API calls use Bearer token authentication.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomDynamicAuthorizationManager customDynamicAuthorizationManager;

    @Bean
    public PlatformConfig platformDslConfig(IdentityDslRegistry<HttpSecurity> registry) throws Exception {

        SafeHttpCustomizer<HttpSecurity> globalHttpCustomizer = http -> {
            http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authReq -> authReq
                            .requestMatchers("/css/**", "/js/**", "/api/auth/**", "/api/health", "/api/token-test/refresh", "/test/**").permitAll()
                            .requestMatchers("/oauth2/**", "/.well-known/**").permitAll()
                            .anyRequest().access(customDynamicAuthorizationManager)
                    );
        };

        return registry
                .global(globalHttpCustomizer)
                .form(form -> form
                        .defaultSuccessUrl("/test/token"))
                .oauth2(Customizer.withDefaults())
                .build();
    }
}
