package io.contexa.contexaexampledocuments.account;

import io.contexa.contexaexampledocuments.agent.AgentKey;
import io.contexa.contexaexampledocuments.agent.AgentKeyFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AnonymousConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.annotation.web.configurers.SecurityContextConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** The application's own security, unchanged by Contexa: form login for the employees, a key for the agent. */
@Configuration
class SecurityConfig {

    @Bean
    UserDetailsService userDetailsService(AccountRepository accounts) {
        return id -> accounts.find(id)
                .map(account -> User.withUsername(account.id()).password(account.password()).roles(account.role()).build())
                .orElseThrow(() -> new UsernameNotFoundException("No such account"));
    }

    /** The API the agent calls with its key, on behalf of the employee who delegated the work. */
    @Bean
    @Order(1)
    SecurityFilterChain agentChain(HttpSecurity http, AgentKey agentKey) throws Exception {
        return http.securityMatcher("/agent-api/**")
                .csrf(CsrfConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new AgentKeyFilter(agentKey), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.anyRequest().hasRole(AgentKeyFilter.ROLE))
                .build();
    }

    /**
     * The controls of the demonstration: the state the screens show, the reset, and the choice of a control. They must
     * answer while Contexa blocks the account, so this chain loads no security context, which leaves these requests
     * outside Contexa's enforcement; {@code SignedInAccount} reads the account from the session. A real application
     * has no such chain.
     */
    @Bean
    @Order(2)
    SecurityFilterChain exampleToolsChain(HttpSecurity http) throws Exception {
        return http.securityMatcher("/example-tools/**")
                .securityContext(SecurityContextConfigurer::disable)
                .anonymous(AnonymousConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain applicationChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/login", "/css/**", "/js/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/records/approvals/*/approve").hasRole(Account.LEAD)
                        .requestMatchers("/documents/*/file", "/documents/archive").hasAnyRole(Account.ENGINEER, Account.LEAD)
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/documents", true))
                .logout(logout -> logout.logoutSuccessUrl("/login"))
                .build();
    }
}
